package com.snehonir.lipirx.presentation.results.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.snehonir.lipirx.domain.agent.AgentStatus
import com.snehonir.lipirx.domain.agent.FeedEntry
import com.snehonir.lipirx.domain.agent.PipelinePhase
import com.snehonir.lipirx.domain.agent.PipelineProgress
import com.snehonir.lipirx.domain.agent.RxAgentType
import com.snehonir.lipirx.resources.Res
import com.snehonir.lipirx.resources.label_turn
import com.snehonir.lipirx.resources.manager_title
import com.snehonir.lipirx.resources.phase_finalizing
import com.snehonir.lipirx.resources.phase_planning
import com.snehonir.lipirx.resources.phase_running
import com.snehonir.lipirx.resources.phase_waiting_pharmacist
import com.snehonir.lipirx.resources.strip_generics
import com.snehonir.lipirx.resources.strip_match
import com.snehonir.lipirx.resources.strip_read
import com.snehonir.lipirx.resources.strip_safety
import com.snehonir.lipirx.resources.summary_counts
import com.snehonir.lipirx.resources.summary_flagged
import com.snehonir.lipirx.resources.summary_ok
import com.snehonir.lipirx.resources.cd_collapse
import com.snehonir.lipirx.resources.cd_expand
import com.snehonir.lipirx.resources.content_desc_prescription
import com.snehonir.lipirx.resources.label_checks_count
import com.snehonir.lipirx.resources.label_running_together
import com.snehonir.lipirx.resources.tap_to_zoom
import com.snehonir.lipirx.resources.title_analyzing
import com.snehonir.lipirx.resources.title_check_many
import com.snehonir.lipirx.resources.title_check_one
import com.snehonir.lipirx.resources.title_ready_to_sign
import com.snehonir.lipirx.resources.title_signed_off
import com.snehonir.lipirx.resources.label_clear
import com.snehonir.lipirx.resources.ticker_failed
import com.snehonir.lipirx.resources.ticker_finalizing
import com.snehonir.lipirx.resources.ticker_finished
import com.snehonir.lipirx.resources.ticker_flagged
import com.snehonir.lipirx.resources.ticker_rerun
import com.snehonir.lipirx.resources.ticker_started
import com.snehonir.lipirx.resources.ticker_waiting
import com.snehonir.lipirx.ui.theme.Lipi
import com.snehonir.lipirx.ui.theme.icons.AgentIcon
import com.snehonir.lipirx.ui.theme.icons.SupervisorAgentVectorIcon
import org.jetbrains.compose.resources.stringResource

private val StripIcon = 34.dp

/**
 * Pinned-at-top progress card for the merged screen.
 *
 * Collapsed: thumbnail, status, percent, one bar and the 4-agent strip. Tap the header row to open
 * the supervisor card, the step list and the details log. After the run finishes the thumbnail
 * opens the zoom preview ([onZoom]); while it is running the thumbnail is not tappable.
 *
 * Once the run is over the title and counts come from the real list, not from the pipeline
 * snapshot: [medicineCount] medicines, [openCount] of them still to check, [signedOff] when the
 * pharmacist has finished. Edits and sign-off therefore update the header at once.
 */
@Composable
fun AnalysisHeader(
    progress: PipelineProgress,
    imageByteArray: ByteArray?,
    isRunning: Boolean,
    isSuspended: Boolean,
    onZoom: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    medicineCount: Int = progress.medicines.size,
    openCount: Int = progress.flaggedMedicineNames.size,
    signedOff: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val fraction by animateFloatAsState(
        targetValue = if (isRunning) progress.overallPercent / 100f else 1f,
        animationSpec = tween(400),
        label = "overall",
    )
    val title = when {
        isRunning -> stringResource(Res.string.title_analyzing)
        signedOff -> stringResource(Res.string.title_signed_off)
        openCount == 1 -> stringResource(Res.string.title_check_one)
        openCount > 1 -> stringResource(Res.string.title_check_many, openCount)
        else -> stringResource(Res.string.title_ready_to_sign)
    }
    // Nothing ran in this session (a rescan was canceled, or the list came from elsewhere).
    val hasRun = isRunning || progress.turn > 0
    val total = PipelineProgress.WORKERS.size
    val done = if (isRunning) progress.completedChecks else total
    val canZoom = !isRunning && imageByteArray != null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Lipi.Surface,
        border = BorderStroke(1.dp, Lipi.CardBorder),
    ) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (imageByteArray != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp, 60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Lipi.ImageWell)
                            .clickable(enabled = canZoom, role = Role.Button, onClick = onZoom),
                    ) {
                        AsyncImage(
                            model = imageByteArray,
                            contentDescription = stringResource(Res.string.content_desc_prescription),
                            modifier = Modifier.size(48.dp, 60.dp),
                            contentScale = ContentScale.Crop,
                        )
                        if (canZoom) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = stringResource(Res.string.tap_to_zoom),
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                    .padding(2.dp)
                                    .size(14.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Lipi.Ink)
                        Text(
                            text = if (isRunning) {
                                stringResource(Res.string.label_checks_count, done, total)
                            } else {
                                val generics = progress.worker(RxAgentType.GENERIC_SUBSTITUTE).substituteCount
                                when {
                                    openCount > 0 -> stringResource(Res.string.summary_flagged,
                                        medicineCount, generics, openCount)
                                    isSuspended -> stringResource(Res.string.summary_counts,
                                        medicineCount, generics)
                                    else -> stringResource(Res.string.summary_ok,
                                        medicineCount, generics)
                                }
                            },
                            fontSize = 12.sp,
                            color = Lipi.Muted,
                        )
                    }
                    if (isRunning) {
                        Text(
                            "${progress.overallPercent}%",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Lipi.Primary,
                        )
                    } else {
                        ResultPill(openCount)
                    }
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "chev")
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(if (expanded) Res.string.cd_collapse else Res.string.cd_expand),
                        tint = Lipi.Muted,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(rotation),
                    )
                }
            }

            if (isRunning) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Lipi.Primary,
                    trackColor = Lipi.ImageWell,
                    strokeCap = StrokeCap.Round,
                )
            }

            // Always visible, also after the run: who decided what, and which agents did the work.
            if (hasRun) {
                Box(Modifier.padding(top = 12.dp)) { SupervisorLine(progress, showFeed = isRunning, reduceMotion = reduceMotion) }
                Box(Modifier.padding(top = 12.dp)) { PipelineStrip(progress = progress, reduceMotion = reduceMotion) }
            }

            AnimatedVisibility(visible = expanded && hasRun) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SupervisorCard(progress, reduceMotion = reduceMotion)
                    StepperCard(progress, reduceMotion = reduceMotion)
                    DetailsDrawer(progress.feed.takeLast(8))
                }
            }
        }
    }
}

/**
 * Displays a single-line status summary for the Supervisor Manager Agent.
 *
 * @param progress Current multi-agent pipeline execution state and progress snapshot.
 * @param showFeed Whether to render the live activity feed ticker below reasoning text.
 * @param reduceMotion Whether UI animations are reduced according to system accessibility preferences.
 */
@Composable
private fun SupervisorLine(progress: PipelineProgress, showFeed: Boolean, reduceMotion: Boolean) {
    val runningNames = progress.running.map { stringResource(rowLabelRes(it)) }
    val phaseText = when (progress.phase) {
        PipelinePhase.PLANNING -> stringResource(Res.string.phase_planning)
        PipelinePhase.RUNNING -> stringResource(Res.string.phase_running, runningNames.joinToString(", "))
        PipelinePhase.FINALIZING -> stringResource(Res.string.phase_finalizing)
        PipelinePhase.WAITING_FOR_PHARMACIST -> stringResource(Res.string.phase_waiting_pharmacist)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Lipi.Background, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(Lipi.Primary, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SupervisorAgentVectorIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.manager_title),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Lipi.Ink,
                )
                if (progress.turn > 0) {
                    Surface(shape = RoundedCornerShape(50), color = Lipi.ImageWell) {
                        Text(
                            stringResource(Res.string.label_turn, progress.turn),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Lipi.Muted,
                        )
                    }
                }
            }
            Text(
                text = progress.reasoning.ifBlank { phaseText },
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Lipi.Muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (showFeed) {
                LiveFeedLine(progress.feed.lastOrNull(), reduceMotion)
            }
        }
    }
}

/**
 * The newest thing an agent did, so the user sees results land one at a time. It slides up whenever
 * a new entry arrives. It only says what the pipeline really reported (started, finished, flagged).
 */
@Composable
private fun LiveFeedLine(entry: FeedEntry?, reduceMotion: Boolean) {
    if (entry == null || entry is FeedEntry.Preparing) return
    AnimatedContent(
        targetState = entry,
        transitionSpec = {
            if (reduceMotion) fadeIn(tween(150)) togetherWith fadeOut(tween(150))
            else (slideInVertically(tween(250)) { it / 2 } + fadeIn(tween(250))) togetherWith
                    (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(150)))
        },
        label = "liveFeed",
    ) { e ->
        val agent: RxAgentType? = when (e) {
            is FeedEntry.Started -> e.agent
            is FeedEntry.Finished -> e.agent
            else -> null
        }
        val text = when (e) {
            is FeedEntry.Started -> stringResource(
                if (e.rerun) Res.string.ticker_rerun else Res.string.ticker_started,
                stringResource(rowLabelRes(e.agent)),
            )

            is FeedEntry.Finished -> when {
                !e.success -> stringResource(Res.string.ticker_failed, stringResource(rowLabelRes(e.agent)))
                e.flaggedNames.isNotEmpty() -> stringResource(
                    Res.string.ticker_flagged,
                    stringResource(rowLabelRes(e.agent)),
                    e.flaggedNames.size,
                )

                else -> stringResource(Res.string.ticker_finished, stringResource(rowLabelRes(e.agent)), e.itemCount)
            }

            FeedEntry.Finalizing -> stringResource(Res.string.ticker_finalizing)
            FeedEntry.WaitingForPharmacist -> stringResource(Res.string.ticker_waiting)
            FeedEntry.Preparing -> ""
        }
        Row(
            modifier = Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (agent != null) {
                AgentIcon(
                    agent = agent,
                    status = if (e is FeedEntry.Started) AgentStatus.RUNNING else AgentStatus.DONE,
                    size = 14.dp,
                    showDoneBadge = false,
                    reduceMotion = reduceMotion,
                )
            }
            Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Lipi.Primary)
        }
    }
}

/**
 * Renders the status pill badge displaying unverified item count or clear sign-off indicator.
 *
 * @param openCount Number of medicine items currently requiring active pharmacist review.
 */
@Composable
private fun ResultPill(openCount: Int) {
    val open = openCount > 0
    Row(
        modifier = Modifier
            .background(
                if (open) Lipi.AmberContainer else Lipi.PrimaryContainer,
                RoundedCornerShape(50),
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = if (open) Icons.Default.Warning else Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = if (open) Lipi.OnAmber else Lipi.OnPrimaryContainer,
        )
        Text(
            text = if (open) "$openCount" else stringResource(Res.string.label_clear),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (open) Lipi.OnAmber else Lipi.OnPrimaryContainer,
        )
    }
}

/**
 * Renders the 4-agent execution pipeline workflow strip.
 *
 * Displays Transcription and Entity Parser sequentially, while Generic Substitutes and
 * Safety Auditor worker agents are grouped inside a dashed bracket during parallel execution.
 *
 * @param progress Current multi-agent pipeline progress snapshot.
 * @param reduceMotion Whether UI animations are reduced according to accessibility settings.
 */
@Composable
private fun PipelineStrip(progress: PipelineProgress, reduceMotion: Boolean) {
    val t = progress.worker(RxAgentType.TRANSCRIPTION)
    val e = progress.worker(RxAgentType.ENTITY_PARSER)
    val g = progress.worker(RxAgentType.GENERIC_SUBSTITUTE)
    val s = progress.worker(RxAgentType.SAFETY_AUDITOR)
    val done = Lipi.Primary.copy(alpha = 0.55f)
    val idle = Lipi.CardBorder
    val bracketColor = if (progress.isParallel) Lipi.Primary.copy(alpha = 0.6f) else if (e.completedOk) done else idle

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        StripNode(RxAgentType.TRANSCRIPTION, t.status, reduceMotion, Modifier.width(56.dp).padding(top = 4.dp))
        Connector(color = if (t.completedOk) done else idle, modifier = Modifier.weight(1f))
        StripNode(RxAgentType.ENTITY_PARSER, e.status, reduceMotion, Modifier.width(56.dp).padding(top = 4.dp))
        Connector(color = if (e.completedOk) done else idle, modifier = Modifier.weight(1f))
        // Fork target: both parallel agents live inside the same bracket.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier
                    .drawBehind {
                        drawRoundRect(
                            color = bracketColor,
                            cornerRadius = CornerRadius(14.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = if (progress.isParallel) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null,
                            ),
                        )
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                StripNode(RxAgentType.GENERIC_SUBSTITUTE, g.status, reduceMotion, Modifier.width(56.dp))
                // Short link between the two siblings so they read as one group.
                Box(
                    modifier = Modifier
                        .padding(top = StripIcon / 2 + 4.dp)
                        .width(8.dp)
                        .height(2.dp)
                        .background(bracketColor, RoundedCornerShape(50))
                )
                StripNode(RxAgentType.SAFETY_AUDITOR, s.status, reduceMotion, Modifier.width(56.dp))
            }
            AnimatedVisibility(visible = progress.isParallel) {
                Text(
                    stringResource(Res.string.label_running_together),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Lipi.Primary,
                )
            }
        }
    }
}

/**
 * Renders an individual worker agent node icon and localized label within the pipeline strip.
 *
 * @param agent Target worker agent type.
 * @param status Current execution state of the worker agent.
 * @param reduceMotion Whether motion animations should be minimized.
 * @param modifier Composable layout modifier.
 */
@Composable
private fun StripNode(
    agent: RxAgentType,
    status: AgentStatus,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Top padding matches the bracket padding so every icon sits on one baseline.
        AgentIcon(agent = agent, status = status, size = StripIcon, reduceMotion = reduceMotion)
        Text(
            text = stringResource(stripLabelRes(agent)),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (status == AgentStatus.RUNNING) FontWeight.Bold else FontWeight.Medium,
            color = if (status == AgentStatus.WAITING) Lipi.Muted.copy(alpha = 0.6f) else Lipi.Ink,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun stripLabelRes(agent: RxAgentType) = when (agent) {
    RxAgentType.TRANSCRIPTION -> Res.string.strip_read
    RxAgentType.ENTITY_PARSER -> Res.string.strip_match
    RxAgentType.GENERIC_SUBSTITUTE -> Res.string.strip_generics
    else -> Res.string.strip_safety
}

/** Horizontal line with a tiny arrow head, vertically centred on the icon row. */
@Composable
private fun Connector(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(StripIcon + 8.dp)
            .padding(horizontal = 2.dp)
            .drawBehind {
                val y = center.y
                val w = 2.dp.toPx()
                val head = 4.dp.toPx()
                drawLine(color, Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)
                drawLine(color, Offset(size.width - head, y - head), Offset(size.width, y), w, StrokeCap.Round)
                drawLine(color, Offset(size.width - head, y + head), Offset(size.width, y), w, StrokeCap.Round)
            }
    )
}

/**
 * Maps the shared pipeline state onto one card. Every agent works on the whole list, so all cards
 * share the same phases. While an agent re-runs (rework) the card keeps its old values and only
 * shows a "re-reading" badge, so data never blinks out.
 */
internal fun PipelineProgress.toCardProgress(isRunning: Boolean): MedicineCardProgress {
    val safety = worker(RxAgentType.SAFETY_AUDITOR)
    val safetyChecked = safety.status != AgentStatus.FAILED
    if (!isRunning) return MedicineCardProgress(safetyChecked = safetyChecked)

    fun phase(agent: RxAgentType): FieldPhase {
        val w = worker(agent)
        return when {
            w.runs > 1 -> FieldPhase.READY
            w.status == AgentStatus.WAITING -> FieldPhase.PENDING
            w.status == AgentStatus.RUNNING -> FieldPhase.RUNNING
            else -> FieldPhase.READY
        }
    }
    val entity = worker(RxAgentType.ENTITY_PARSER)
    return MedicineCardProgress(
        dose = phase(RxAgentType.ENTITY_PARSER),
        generic = phase(RxAgentType.GENERIC_SUBSTITUTE),
        safety = phase(RxAgentType.SAFETY_AUDITOR),
        rereadingDose = entity.runs > 1 && entity.status == AgentStatus.RUNNING,
        safetyChecked = safetyChecked,
    )
}
