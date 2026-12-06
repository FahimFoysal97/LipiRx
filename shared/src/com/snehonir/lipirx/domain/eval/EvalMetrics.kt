package com.snehonir.lipirx.domain.eval

import kotlinx.serialization.Serializable

/**
 * Metric execution results for a single multi-agent evaluation benchmark test case.
 *
 * @property testCaseId Unique test case identifier.
 * @property passed True if evaluation accuracy threshold was met without turn overflow.
 * @property extractionAccuracy Fraction accuracy (0.0 to 1.0) of extracted medicines against expected targets.
 * @property totalTurns Execution turn count taken by supervisor engine.
 * @property executionTimeMs Wall-clock duration in milliseconds.
 * @property jsonParseErrorsCount Number of JSON serialization errors encountered.
 * @property failureReason Rationale text if evaluation failed.
 */
@Serializable
data class EvalMetrics(
    val testCaseId: String,
    val passed: Boolean,
    val extractionAccuracy: Float,
    val totalTurns: Int,
    val executionTimeMs: Long,
    val jsonParseErrorsCount: Int = 0,
    val failureReason: String? = null
)

/**
 * Aggregated summary report produced by running the multi-agent evaluation benchmark suite.
 *
 * @property totalTests Total test cases executed.
 * @property passedCount Count of passed test cases.
 * @property avgAccuracyPercentage Mean extraction accuracy percentage.
 * @property avgLatencyMs Mean wall-clock latency in milliseconds.
 * @property results Individual [EvalMetrics] list per test case.
 */
@Serializable
data class EvalSummaryReport(
    val totalTests: Int,
    val passedCount: Int,
    val avgAccuracyPercentage: Float,
    val avgLatencyMs: Long,
    val results: List<EvalMetrics>
)
