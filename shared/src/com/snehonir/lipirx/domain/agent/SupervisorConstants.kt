package com.snehonir.lipirx.domain.agent

import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.reason_all_completed
import com.snehonir.lipirx.resources.reason_empty_workspace
import com.snehonir.lipirx.resources.reason_entities_normalized
import com.snehonir.lipirx.resources.reason_flagged_items
import com.snehonir.lipirx.resources.reason_forced_transcription
import com.snehonir.lipirx.resources.reason_human_approval
import com.snehonir.lipirx.resources.reason_parallel_enrichment
import com.snehonir.lipirx.resources.reason_pipeline_success
import com.snehonir.lipirx.resources.reason_substitutes_enriched
import com.snehonir.lipirx.resources.reason_transcription_done
import org.jetbrains.compose.resources.getString

/**
 * Constants, action tokens, and localized reasoning builders for supervisor agent state decisions.
 */
object SupervisorConstants {
    const val AGENT_NAME = "Rx Supervisor Manager Agent"
    const val MAX_PER_AGENT_ATTEMPTS = 3

    // Action Tokens
    const val TOKEN_FINISH = "FINISH"
    const val TOKEN_TRANSCRIPTION = "TRANSCRIPTION"
    const val TOKEN_PARSER = "PARSER"
    const val TOKEN_ENTITY = "ENTITY"
    const val TOKEN_GENERIC = "GENERIC"
    const val TOKEN_SUBSTITUTE = "SUBSTITUTE"
    const val TOKEN_SAFETY = "SAFETY"
    const val TOKEN_AUDITOR = "AUDITOR"

    // Default Reasoning Messages (Localized via Res.string with fallback for non-Compose/test runtimes)
    suspend fun getHumanApprovalReason(): String = safeGetString(Res.string.reason_human_approval, "Human pharmacist approval required.")
    suspend fun getForcedTranscriptionReason(): String = safeGetString(Res.string.reason_forced_transcription, "Prescription image loaded. Starting vision transcription.")
    suspend fun getAllCompletedReason(): String = safeGetString(Res.string.reason_all_completed, "Transcription, entity parsing, generic substitution, and safety audit all successfully completed.")
    suspend fun getEmptyWorkspaceReason(): String = safeGetString(Res.string.reason_empty_workspace, "Empty workspace. Starting transcription.")
    suspend fun getTranscriptionDoneReason(): String = safeGetString(Res.string.reason_transcription_done, "Transcription complete. Parsing medical entities.")
    suspend fun getEntitiesNormalizedReason(): String = safeGetString(Res.string.reason_entities_normalized, "Medical entities normalized. Searching Bangladeshi brand substitutes.")
    suspend fun getSubstitutesEnrichedReason(): String = safeGetString(Res.string.reason_substitutes_enriched, "Brand substitutes enriched. Performing clinical safety audit.")
    suspend fun getParallelEnrichmentReason(): String = safeGetString(Res.string.reason_parallel_enrichment, "Medical entities normalized. Searching Bangladeshi brand substitutes and auditing clinical safety in parallel.")
    suspend fun getFlaggedItemsReason(): String = safeGetString(Res.string.reason_flagged_items, "Prescription contains flagged items requiring human pharmacist approval.")
    suspend fun getPipelineSuccessReason(): String = safeGetString(Res.string.reason_pipeline_success, "Prescription processing completed with high confidence.")

    private suspend fun safeGetString(resource: org.jetbrains.compose.resources.StringResource, fallback: String): String {
        return try {
            getString(resource)
        } catch (_: Throwable) {
            fallback
        }
    }

    suspend fun reasonTaskAssigned(agentType: RxAgentType, isParallel: Boolean = false): String {
        if (isParallel) return getParallelEnrichmentReason()
        return when (agentType) {
            RxAgentType.SUPERVISOR -> getEmptyWorkspaceReason()
            RxAgentType.TRANSCRIPTION -> getForcedTranscriptionReason()
            RxAgentType.ENTITY_PARSER -> getTranscriptionDoneReason()
            RxAgentType.GENERIC_SUBSTITUTE -> getEntitiesNormalizedReason()
            RxAgentType.SAFETY_AUDITOR -> getSubstitutesEnrichedReason()
        }
    }

    // Default Feedback Prompts
    const val PROMPT_TRANSCRIBE_ACCURATE = "Transcribe all written medicines accurately."
    const val PROMPT_TRANSCRIBE_DEFAULT = "Transcribe prescription."
    const val PROMPT_CLEAN_STRENGTHS = "Clean prefixes and normalize strengths."
    const val PROMPT_PROVIDE_SUBSTITUTES = "Provide 3 to 5 Bangladeshi brand substitutes per item."
    const val PROMPT_PARALLEL_ENRICHMENT = "Provide Bangladeshi brand substitutes and audit clinical dosage safety in parallel."
    const val PROMPT_AUDIT_RISKS = "Audit safety risks and unreadable spellings."
}
