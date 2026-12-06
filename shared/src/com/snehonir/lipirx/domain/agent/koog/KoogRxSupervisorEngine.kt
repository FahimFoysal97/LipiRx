package com.snehonir.lipirx.domain.agent.koog

import com.snehonir.lipirx.common.AppConstants.MAX_SUPERVISOR_TURNS
import com.snehonir.lipirx.data.local.getPlatformEpochMillis
import com.snehonir.lipirx.domain.agent.AgentConfig
import com.snehonir.lipirx.domain.agent.AgentExecutionRecord
import com.snehonir.lipirx.domain.agent.OrchestrationResult
import com.snehonir.lipirx.domain.agent.PipelineFailureReason
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.domain.agent.RxSupervisorAgent
import com.snehonir.lipirx.domain.agent.ScanMedicine
import com.snehonir.lipirx.domain.agent.SelfHealingAgentExecutor
import com.snehonir.lipirx.domain.agent.SupervisorState
import com.snehonir.lipirx.domain.agent.TranscriptionInput
import com.snehonir.lipirx.domain.agent.koog.dto.ToolExecutionParams
import com.snehonir.lipirx.domain.agent.AgentFsmState
import com.snehonir.lipirx.domain.agent.PermissionGate
import com.snehonir.lipirx.domain.agent.PipelineEvent
import com.snehonir.lipirx.domain.agent.PolicyDecision
import com.snehonir.lipirx.domain.agent.TaskForkMailbox
import com.snehonir.lipirx.domain.agent.TaskForkMerger
import com.snehonir.lipirx.domain.model.AiProvider
import com.snehonir.lipirx.domain.model.ClinicalApprovalReasons
import com.snehonir.lipirx.domain.model.MedicineItem
import com.snehonir.lipirx.domain.model.OnDeviceStrategy
import com.snehonir.lipirx.domain.repository.PrescriptionRepository
import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.reason_finalizing
import com.snehonir.lipirx.resources.reason_planning_step
import com.snehonir.lipirx.resources.reason_suspended
import com.snehonir.lipirx.resources.status_evaluating_workspace
import com.snehonir.lipirx.resources.status_finalizing_audit
import io.github.aakira.napier.Napier
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.getString

/**
 * Orchestrates multi-agent prescription transcription, parsing, substitute discovery, and safety auditing.
 *
 * Coordinates turn-by-turn execution with [RxSupervisorAgent], enforces permission policies via [PermissionGate],
 * and merges parallel worker tool outputs via [TaskForkMerger].
 *
 * @property rxSupervisorAgent Master Manager/Supervisor agent evaluating state and deciding next steps.
 * @property rxAgentTools Specialized worker tools for OCR, parsing, generic substitutes, and safety audit.
 * @property repository Prescription repository for persisting AgentOps traces and AI provider configurations.
 * @property selfHealingExecutor Self-healing wrapper intercepting JSON serialization failures during tool execution.
 */
class KoogRxSupervisorEngine(
    private val rxSupervisorAgent: RxSupervisorAgent,
    private val rxAgentTools: RxAgentTools,
    private val repository: PrescriptionRepository,
    private val selfHealingExecutor: SelfHealingAgentExecutor = SelfHealingAgentExecutor()
) {
    /**
     * Runs the supervisor-driven orchestration loop until processing completes or suspends for pharmacist review.
     *
     * @param input Prescription image and provider execution credentials.
     * @param initialItems Pre-populated workspace medicine items, if re-running or extending a session.
     * @param agentConfigs Per-agent AI provider and model assignment matrix.
     * @param onProgress Callback invoked with agent progress updates and supervisor reasoning text.
     * @param onEvent Callback emitting real-time pipeline state events ([PipelineEvent]).
     * @return [Result] containing [OrchestrationResult] on success or an exception on unrecoverable failure.
     */
    suspend fun runOrchestration(
        input: TranscriptionInput,
        initialItems: List<MedicineItem> = emptyList(),
        agentConfigs: Map<RxAgentType, AgentConfig> = emptyMap(),
        onProgress: (agentType: RxAgentType, reasoning: String) -> Unit = { _, _ -> },
        onEvent: (PipelineEvent) -> Unit = {}
    ): Result<OrchestrationResult> {
        Napier.d("[$TAG] Starting JetBrains Koog Multi-Agent Supervisor Engine...", tag = TAG)
        onProgress(RxAgentType.SUPERVISOR, getString(Res.string.status_evaluating_workspace))

        val supervisorRuntime = resolveRuntimeConfig(
            agentType = RxAgentType.SUPERVISOR,
            agentConfigs = agentConfigs,
            fallbackApiKey = input.providedApiKey,
            fallbackCustomUrl = input.customUrl
        )

        var state = SupervisorState(input = input, items = initialItems)
        val maxTurns = MAX_SUPERVISOR_TURNS

        while (!state.isFinished && state.turnCount < maxTurns) {
            onEvent(PipelineEvent.Planning(getString(Res.string.reason_planning_step)))

            val supervisorStartTime = getPlatformEpochMillis()
            val allowParallel = input.provider != AiProvider.OnDevice && input.strategy != OnDeviceStrategy.ON_DEVICE_ONLY
            val decision = rxSupervisorAgent.decideNextStep(
                state = state,
                provider = supervisorRuntime.provider,
                selectedModel = supervisorRuntime.model,
                apiKey = supervisorRuntime.apiKey,
                customUrl = supervisorRuntime.customUrl,
                strategy = input.strategy,
                allowParallel = allowParallel
            )
            val supervisorTimeMs = getPlatformEpochMillis() - supervisorStartTime

            if (decision.isSuspendedForApproval) {
                Napier.d("[$TAG -> Suspended] Pipeline suspended for Pharmacist Gate: ${decision.approvalReason}", tag = TAG)
                repository.saveAgentTrace(
                    turnNumber = state.turnCount + 1,
                    agentType = RxAgentType.SUPERVISOR.id,
                    provider = supervisorRuntime.provider.id,
                    modelName = supervisorRuntime.model,
                    reasoning = decision.reasoning,
                    feedbackPrompt = "",
                    itemCount = state.items.size,
                    executionTimeMs = supervisorTimeMs,
                    isSuccess = true,
                    errorMessage = "",
                    flow = "KoogEngine -> SupervisorSuspendedTrace"
                )
                state = state.copy(
                    isSuspendedForApproval = true,
                    approvalReason = decision.approvalReason
                )
                break
            }

            if (decision.isFinished || (decision.nextAgent == null && decision.parallelAgents.isEmpty())) {
                when (val finishPolicy = PermissionGate.evaluateFinishCondition(state.items)) {
                    is PolicyDecision.RequirePharmacistApproval -> {
                        Napier.w("[$TAG -> Policy Gate] Finish condition requires pharmacist approval: ${finishPolicy.reason}", tag = TAG)
                        onEvent(PipelineEvent.Suspended(finishPolicy.reason))
                        repository.saveAgentTrace(
                            turnNumber = state.turnCount + 1,
                            agentType = RxAgentType.SUPERVISOR.id,
                            provider = supervisorRuntime.provider.id,
                            modelName = supervisorRuntime.model,
                            reasoning = decision.reasoning,
                            feedbackPrompt = finishPolicy.reason,
                            itemCount = state.items.size,
                            executionTimeMs = supervisorTimeMs,
                            isSuccess = true,
                            errorMessage = "",
                            flow = "KoogEngine -> SupervisorPolicyGateTrace"
                        )
                        state = state.copy(
                            isSuspendedForApproval = true,
                            approvalReason = finishPolicy.reason
                        )
                        break
                    }
                    is PolicyDecision.Deny -> {
                        Napier.w("[$TAG -> Policy Gate] Finish condition denied: ${finishPolicy.violationMessage}", tag = TAG)
                        onEvent(PipelineEvent.Suspended(finishPolicy.violationMessage))
                        repository.saveAgentTrace(
                            turnNumber = state.turnCount + 1,
                            agentType = RxAgentType.SUPERVISOR.id,
                            provider = supervisorRuntime.provider.id,
                            modelName = supervisorRuntime.model,
                            reasoning = decision.reasoning,
                            feedbackPrompt = finishPolicy.violationMessage,
                            itemCount = state.items.size,
                            executionTimeMs = supervisorTimeMs,
                            isSuccess = false,
                            errorMessage = finishPolicy.violationMessage,
                            flow = "KoogEngine -> SupervisorPolicyGateDenyTrace"
                        )
                        return Result.failure(IllegalStateException(finishPolicy.violationMessage))
                    }
                    is PolicyDecision.Allow -> {
                        Napier.d("[$TAG -> Complete] Supervisor finished execution at turn ${state.turnCount}", tag = TAG)
                        repository.saveAgentTrace(
                            turnNumber = state.turnCount + 1,
                            agentType = RxAgentType.SUPERVISOR.id,
                            provider = supervisorRuntime.provider.id,
                            modelName = supervisorRuntime.model,
                            reasoning = decision.reasoning,
                            feedbackPrompt = "",
                            itemCount = state.items.size,
                            executionTimeMs = supervisorTimeMs,
                            isSuccess = true,
                            errorMessage = "",
                            flow = "KoogEngine -> SupervisorFinishTrace"
                        )
                        break
                    }
                }
            }

            // Explicit multi-agent parallel execution (e.g. Generic Substitute Search + Safety Audit)
            if (decision.parallelAgents.size > 1) {
                val parallelWorkers = decision.parallelAgents

                // Evaluate PermissionGate for all parallel workers prior to execution
                val blockedWorkerPolicy = parallelWorkers.firstNotNullOfOrNull { workerAgent ->
                    val workerAttempts = state.history.count { it.agentType == workerAgent }
                    val policy = PermissionGate.evaluateToolExecution(
                        agentType = workerAgent,
                        items = state.items,
                        attemptCount = workerAttempts,
                        turnCount = state.turnCount
                    )
                    when (policy) {
                        is PolicyDecision.RequirePharmacistApproval -> policy
                        is PolicyDecision.Deny -> PolicyDecision.RequirePharmacistApproval(policy.violationMessage)
                        is PolicyDecision.Allow -> null
                    }
                }

                if (blockedWorkerPolicy != null) {
                    Napier.w("[$TAG -> Policy Gate] Parallel tool execution requires pharmacist approval: ${blockedWorkerPolicy.reason}", tag = TAG)
                    onEvent(PipelineEvent.Suspended(blockedWorkerPolicy.reason))
                    repository.saveAgentTrace(
                        turnNumber = state.turnCount + 1,
                        agentType = RxAgentType.SUPERVISOR.id,
                        provider = supervisorRuntime.provider.id,
                        modelName = supervisorRuntime.model,
                        reasoning = decision.reasoning,
                        feedbackPrompt = blockedWorkerPolicy.reason,
                        itemCount = state.items.size,
                        executionTimeMs = supervisorTimeMs,
                        isSuccess = true,
                        errorMessage = "",
                        flow = "KoogEngine -> ParallelToolPolicyGateTrace"
                    )
                    state = state.copy(
                        isSuspendedForApproval = true,
                        approvalReason = blockedWorkerPolicy.reason
                    )
                    break
                }

                Napier.d("[$TAG -> Parallel Dispatch Turn ${state.turnCount + 1}] Concurrently executing worker agents: ${parallelWorkers.map { it.id }}...", tag = TAG)
                onProgress(parallelWorkers.first(), decision.reasoning)
                onEvent(PipelineEvent.Dispatched(parallelWorkers, decision.reasoning))

                val supervisorRecord = AgentExecutionRecord(
                    agentType = RxAgentType.SUPERVISOR,
                    reasoning = decision.reasoning,
                    feedbackPrompt = decision.feedbackPrompt,
                    itemCount = state.items.size,
                    executionTimeMs = supervisorTimeMs
                )

                repository.saveAgentTrace(
                    turnNumber = state.turnCount + 1,
                    agentType = RxAgentType.SUPERVISOR.id,
                    provider = supervisorRuntime.provider.id,
                    modelName = supervisorRuntime.model,
                    reasoning = decision.reasoning,
                    feedbackPrompt = decision.feedbackPrompt,
                    itemCount = state.items.size,
                    executionTimeMs = supervisorTimeMs,
                    isSuccess = true,
                    errorMessage = "",
                    flow = "KoogEngine -> ParallelSupervisorTrace"
                )

                state = updateEpisodicMemoryIfNeeded(state)

                val parallelResults = coroutineScope {
                    parallelWorkers.map { agentType ->
                        async {
                            val workerStart = getPlatformEpochMillis()
                            val workerRuntime = resolveRuntimeConfig(
                                agentType = agentType,
                                agentConfigs = agentConfigs,
                                fallbackApiKey = input.providedApiKey,
                                fallbackCustomUrl = input.customUrl
                            )
                            val toolParams = ToolExecutionParams(
                                provider = workerRuntime.provider.id,
                                model = workerRuntime.model,
                                apiKey = workerRuntime.apiKey,
                                customUrl = workerRuntime.customUrl,
                                feedbackPrompt = decision.feedbackPrompt,
                                memoryContext = state.episodicMemory,
                                strategy = input.strategy.id,
                                fallbackProvider = workerRuntime.fallbackProvider.id,
                                fallbackModel = workerRuntime.fallbackModel
                            )
                            val res = executeToolForAgent(agentType, input, state.items, toolParams)
                            val workerTimeMs = getPlatformEpochMillis() - workerStart
                            ParallelWorkerResult(agentType, workerRuntime, res, workerTimeMs)
                        }
                    }.awaitAll()
                }

                val mailboxes = parallelResults.map { workerRes ->
                    TaskForkMailbox(
                        taskId = "turn_${state.turnCount + 1}_${workerRes.agentType.id}",
                        agentType = workerRes.agentType,
                        state = if (workerRes.result.isSuccess) AgentFsmState.MERGED else AgentFsmState.FAILED,
                        isolatedItemsSnapshot = state.items,
                        resultItems = workerRes.result.getOrDefault(emptyList()),
                        error = workerRes.result.exceptionOrNull()
                    )
                }

                val completedWorkerMap = mailboxes
                    .filter { it.isCompleted && it.resultItems.isNotEmpty() }
                    .associate { it.agentType to it.resultItems }
                val mergedItems = TaskForkMerger.mergeWorkerForks(state.items, completedWorkerMap)
                // Publish the merged items first so the UI never shows a finished agent with stale data.
                onEvent(PipelineEvent.ItemsUpdated(mergedItems))

                parallelResults.forEach { workerRes ->
                    repository.saveAgentTrace(
                        turnNumber = state.turnCount + 1,
                        agentType = workerRes.agentType.id,
                        provider = workerRes.runtime.provider.id,
                        modelName = workerRes.runtime.model,
                        reasoning = decision.reasoning,
                        feedbackPrompt = decision.feedbackPrompt,
                        itemCount = if (workerRes.result.isSuccess) workerRes.result.getOrThrow().size else state.items.size,
                        executionTimeMs = workerRes.executionTimeMs,
                        isSuccess = workerRes.result.isSuccess,
                        errorMessage = workerRes.result.exceptionOrNull()?.message ?: "",
                        flow = "KoogEngine -> ParallelToolTrace"
                    )
                    onEvent(finishedEvent(workerRes.agentType, workerRes.result))
                }
                val workerRecords = parallelResults.map { workerRes ->
                    AgentExecutionRecord(
                        agentType = workerRes.agentType,
                        reasoning = decision.reasoning,
                        feedbackPrompt = decision.feedbackPrompt,
                        itemCount = mergedItems.size,
                        executionTimeMs = workerRes.executionTimeMs,
                        failureReason = workerRes.result.exceptionOrNull()?.let { PipelineFailureReason.fromThrowable(it) }
                    )
                }

                // A safety audit only counts as done if it actually succeeded.
                val safetyResult = parallelResults.firstOrNull { it.agentType == RxAgentType.SAFETY_AUDITOR }?.result

                state = state.copy(
                    items = mergedItems,
                    safetyAudited = (safetyResult?.isSuccess == true) || state.safetyAudited,
                    history = state.history + supervisorRecord + workerRecords,
                    turnCount = state.turnCount + 1
                )

                // If parallel safety audit failed, loop continues so the Supervisor Manager can retry SAFETY_AUDITOR sequentially on the next turn.
                continue
            }

            val targetAgentType = decision.nextAgent ?: break
            val agentAttempts = state.history.count { it.agentType == targetAgentType }
            val toolPolicy = PermissionGate.evaluateToolExecution(
                agentType = targetAgentType,
                items = state.items,
                attemptCount = agentAttempts,
                turnCount = state.turnCount
            )

            if (toolPolicy is PolicyDecision.RequirePharmacistApproval) {
                Napier.w("[$TAG -> Policy Gate] Tool execution requires pharmacist approval: ${toolPolicy.reason}", tag = TAG)
                onEvent(PipelineEvent.Suspended(toolPolicy.reason))
                repository.saveAgentTrace(
                    turnNumber = state.turnCount + 1,
                    agentType = RxAgentType.SUPERVISOR.id,
                    provider = supervisorRuntime.provider.id,
                    modelName = supervisorRuntime.model,
                    reasoning = decision.reasoning,
                    feedbackPrompt = toolPolicy.reason,
                    itemCount = state.items.size,
                    executionTimeMs = supervisorTimeMs,
                    isSuccess = true,
                    errorMessage = "",
                    flow = "KoogEngine -> SupervisorToolPolicyGateTrace"
                )
                state = state.copy(
                    isSuspendedForApproval = true,
                    approvalReason = toolPolicy.reason
                )
                break
            }

            Napier.d("[$TAG -> Turn ${state.turnCount + 1}] Dispatching agent '${targetAgentType.id}' with reasoning: '${decision.reasoning}'", tag = TAG)
            onProgress(targetAgentType, decision.reasoning)
            onEvent(PipelineEvent.Dispatched(listOf(targetAgentType), decision.reasoning))

            val supervisorRecord = AgentExecutionRecord(
                agentType = RxAgentType.SUPERVISOR,
                reasoning = decision.reasoning,
                feedbackPrompt = decision.feedbackPrompt,
                itemCount = state.items.size,
                executionTimeMs = supervisorTimeMs
            )

            repository.saveAgentTrace(
                turnNumber = state.turnCount + 1,
                agentType = RxAgentType.SUPERVISOR.id,
                provider = supervisorRuntime.provider.id,
                modelName = supervisorRuntime.model,
                reasoning = decision.reasoning,
                feedbackPrompt = decision.feedbackPrompt,
                itemCount = state.items.size,
                executionTimeMs = supervisorTimeMs,
                isSuccess = true,
                errorMessage = "",
                flow = "KoogEngine -> SupervisorTrace"
            )

            val workerRuntime = resolveRuntimeConfig(
                agentType = targetAgentType,
                agentConfigs = agentConfigs,
                fallbackApiKey = input.providedApiKey,
                fallbackCustomUrl = input.customUrl
            )

            state = updateEpisodicMemoryIfNeeded(state)

            val toolParams = ToolExecutionParams(
                provider = workerRuntime.provider.id,
                model = workerRuntime.model,
                apiKey = workerRuntime.apiKey,
                customUrl = workerRuntime.customUrl,
                feedbackPrompt = decision.feedbackPrompt,
                memoryContext = state.episodicMemory,
                strategy = input.strategy.id,
                fallbackProvider = workerRuntime.fallbackProvider.id,
                fallbackModel = workerRuntime.fallbackModel
            )

            val agentStartTime = getPlatformEpochMillis()
            val newItemsResult = selfHealingExecutor.executeWithSelfHealing(targetAgentType.id) { repairPrompt ->
                val currentParams = if (repairPrompt.isNotBlank()) {
                    toolParams.copy(
                        feedbackPrompt = if (toolParams.feedbackPrompt.isNotBlank()) {
                            "${toolParams.feedbackPrompt}\n$repairPrompt"
                        } else {
                            repairPrompt
                        }
                    )
                } else {
                    toolParams
                }
                executeToolForAgent(targetAgentType, input, state.items, currentParams)
            }
            val agentTimeMs = getPlatformEpochMillis() - agentStartTime
            Napier.d("[$TAG -> ToolResult] Agent '${targetAgentType.id}' execution finished in ${agentTimeMs}ms. Success=${newItemsResult.isSuccess}, ExtractedItemsCount=${if (newItemsResult.isSuccess) newItemsResult.getOrThrow().size else 0}", tag = TAG)

            repository.saveAgentTrace(
                turnNumber = state.turnCount + 1,
                agentType = targetAgentType.id,
                provider = workerRuntime.provider.id,
                modelName = workerRuntime.model,
                reasoning = decision.reasoning,
                feedbackPrompt = decision.feedbackPrompt,
                itemCount = if (newItemsResult.isSuccess) newItemsResult.getOrThrow().size else state.items.size,
                executionTimeMs = agentTimeMs,
                isSuccess = newItemsResult.isSuccess,
                errorMessage = newItemsResult.exceptionOrNull()?.message ?: "",
                flow = "KoogEngine -> ToolTrace"
            )
            newItemsResult.getOrNull()?.let { onEvent(PipelineEvent.ItemsUpdated(it)) }
            onEvent(finishedEvent(targetAgentType, newItemsResult))

            if (newItemsResult.isFailure) {
                val ex = newItemsResult.exceptionOrNull() ?: IllegalStateException("Tool execution failed.")
                val failureReason = PipelineFailureReason.fromThrowable(ex)

                val failedRecord = AgentExecutionRecord(
                    agentType = targetAgentType,
                    reasoning = decision.reasoning,
                    feedbackPrompt = decision.feedbackPrompt,
                    itemCount = state.items.size,
                    executionTimeMs = agentTimeMs,
                    failureReason = failureReason
                )

                when (targetAgentType) {
                    RxAgentType.TRANSCRIPTION, RxAgentType.ENTITY_PARSER -> return Result.failure(ex)
                    RxAgentType.SAFETY_AUDITOR -> {
                        state = state.copy(
                            history = state.history + supervisorRecord + failedRecord,
                            safetyAudited = false,
                            isSuspendedForApproval = true,
                            approvalReason = ClinicalApprovalReasons.auditAgentFailed(failureReason.displayName),
                            turnCount = state.turnCount + 1
                        )
                        break
                    }
                    else -> {
                        state = state.copy(
                            history = state.history + supervisorRecord + failedRecord,
                            turnCount = state.turnCount + 1
                        )
                        continue
                    }
                }
            }

            val updatedItems = newItemsResult.getOrThrow()
            val workerRecord = AgentExecutionRecord(
                agentType = targetAgentType,
                reasoning = decision.reasoning,
                feedbackPrompt = decision.feedbackPrompt,
                itemCount = updatedItems.size,
                executionTimeMs = agentTimeMs
            )

            val updatedState = when (targetAgentType) {
                RxAgentType.SAFETY_AUDITOR -> state.copy(safetyAudited = true)
                RxAgentType.ENTITY_PARSER -> state.copy(entityParsed = true)
                else -> state
            }

            state = updatedState.copy(
                items = updatedItems,
                history = state.history + supervisorRecord + workerRecord,
                turnCount = state.turnCount + 1
            )
        }

        val hasReviewItems = state.items.any { it.needsReview || it.confidenceEnum.isLow }
        val finalSuspended = state.isSuspendedForApproval || hasReviewItems || !state.safetyAudited
        val finalApprovalReason = when {
            state.isSuspendedForApproval && state.approvalReason.isNotBlank() -> state.approvalReason
            !state.safetyAudited -> ClinicalApprovalReasons.auditAgentFailed("Safety audit was not completed within supervisor turn limit")
            hasReviewItems -> ClinicalApprovalReasons.FLAGGED_ITEMS_VERIFICATION
            else -> state.approvalReason
        }
        val finalState = state.copy(
            isSuspendedForApproval = finalSuspended,
            approvalReason = finalApprovalReason
        )

        onProgress(RxAgentType.SAFETY_AUDITOR, getString(Res.string.status_finalizing_audit))
        if (finalState.isSuspendedForApproval) {
            onEvent(PipelineEvent.Suspended(finalState.approvalReason.ifBlank { getString(Res.string.reason_suspended) }))
        } else {
            onEvent(PipelineEvent.Finalizing(getString(Res.string.reason_finalizing)))
        }

        return Result.success(
            OrchestrationResult(
                items = finalState.items,
                safetyAudited = finalState.safetyAudited,
                entityParsed = finalState.entityParsed,
                isSuspendedForApproval = finalState.isSuspendedForApproval,
                approvalReason = finalState.approvalReason,
                executionHistory = finalState.history
            )
        )
    }

    private fun finishedEvent(
        agent: RxAgentType,
        result: Result<List<MedicineItem>>
    ): PipelineEvent.WorkerFinished {
        val items = result.getOrNull().orEmpty()
        val flagged = if (agent == RxAgentType.SAFETY_AUDITOR) {
            items.asSequence().filter { it.needsReview }.map { it.medicineName }.filter { it.isNotBlank() }.toList()
        } else {
            emptyList()
        }

        val meds = when (agent) {
            RxAgentType.TRANSCRIPTION -> items.map { ScanMedicine(name = it.medicineName, strength = "") }
            RxAgentType.ENTITY_PARSER -> items.map { ScanMedicine(name = it.medicineName, strength = it.formattedStrength) }
            else -> emptyList()
        }

        val subCount = if (agent == RxAgentType.GENERIC_SUBSTITUTE) {
            items.count { it.genericName.isNotBlank() || it.similarBrands.isNotEmpty() }
        } else {
            0
        }

        return PipelineEvent.WorkerFinished(
            agent = agent,
            success = result.isSuccess,
            itemCount = items.size,
            flaggedNames = flagged,
            medicines = meds,
            substituteCount = subCount
        )
    }

    private suspend fun executeToolForAgent(
        targetAgentType: RxAgentType,
        input: TranscriptionInput,
        items: List<MedicineItem>,
        params: ToolExecutionParams
    ): Result<List<MedicineItem>> {
        return when (targetAgentType) {
            RxAgentType.TRANSCRIPTION -> rxAgentTools.visionOcrTool.execute(
                input.copy(
                    provider = AiProvider.fromId(params.provider),
                    selectedModel = params.model,
                    providedApiKey = params.apiKey,
                    customUrl = params.customUrl,
                    fallbackProvider = AiProvider.fromId(params.fallbackProvider),
                    fallbackModel = params.fallbackModel
                ),
                params
            )
            RxAgentType.ENTITY_PARSER -> rxAgentTools.entityParsingTool.execute(items, params)
            RxAgentType.GENERIC_SUBSTITUTE -> rxAgentTools.genericSubstituteTool.execute(items, params)
            RxAgentType.SAFETY_AUDITOR -> rxAgentTools.safetyAuditTool.execute(items, params)
            RxAgentType.SUPERVISOR -> Result.success(items)
        }
    }

    private suspend fun resolveRuntimeConfig(
        agentType: RxAgentType,
        agentConfigs: Map<RxAgentType, AgentConfig>,
        fallbackApiKey: String,
        fallbackCustomUrl: String
    ): RuntimeConfig {
        val config = agentConfigs[agentType] ?: repository.getAgentConfig(agentType)
        val provider = config.provider
        val savedProviderModel = repository.getLastSelectedModel(provider, flow = "KoogEngine -> getLastSelectedModel")
            .ifBlank { provider.defaultModel }
        val model = config.selectedModel.ifBlank { savedProviderModel }

        val activeStrategy = repository.getOnDeviceStrategy()
        val defaultFallbackProv = when (activeStrategy) {
            OnDeviceStrategy.CLOUD_ONLY -> if (provider != AiProvider.OnDevice) provider else AiProvider.Gemini
            OnDeviceStrategy.ON_DEVICE_ONLY -> AiProvider.OnDevice
            OnDeviceStrategy.HYBRID_FALLBACK -> AiProvider.OnDevice
            OnDeviceStrategy.ON_DEVICE_FIRST -> AiProvider.Gemini
        }
        val fallbackProvider = config.fallbackProvider ?: defaultFallbackProv
        val fallbackModel = config.fallbackModel.ifBlank {
            repository.getLastSelectedModel(fallbackProvider, flow = "KoogEngine -> getFallbackModel")
                .ifBlank { fallbackProvider.defaultModel }
        }

        val apiKey = repository.getApiKeyForProvider(provider.id).ifBlank { fallbackApiKey }
        val customUrl = when (provider) {
            AiProvider.Custom -> repository.getProviderConfig().customUrl.ifBlank { fallbackCustomUrl }
            else -> ""
        }

        return RuntimeConfig(provider, model, apiKey, customUrl, fallbackProvider, fallbackModel)
    }

    private fun updateEpisodicMemoryIfNeeded(state: SupervisorState): SupervisorState {
        if (state.history.isEmpty()) return state

        val memoryBuilder = StringBuilder()
        memoryBuilder.appendLine("PAST EXECUTIONS & MEMORY:")
        state.history.forEach { record ->
            memoryBuilder.appendLine("- Agent ${record.agentType.id}: Reason='${record.reasoning}', OutputItems=${record.itemCount}, Success=${record.failureReason == null}")
            if (record.failureReason != null) {
                memoryBuilder.appendLine("  * Error: ${record.failureReason.displayName}")
            }
        }
        return state.copy(episodicMemory = memoryBuilder.toString())
    }

    companion object {
        private const val TAG = "KoogRxSupervisorEngine"
    }

    private data class RuntimeConfig(
        val provider: AiProvider,
        val model: String,
        val apiKey: String,
        val customUrl: String,
        val fallbackProvider: AiProvider = AiProvider.OnDevice,
        val fallbackModel: String = ""
    )

    private data class ParallelWorkerResult(
        val agentType: RxAgentType,
        val runtime: RuntimeConfig,
        val result: Result<List<MedicineItem>>,
        val executionTimeMs: Long
    )
}