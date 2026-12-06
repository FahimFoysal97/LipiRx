package com.snehonir.lipirx.domain.model

/**
 * Standard clinical approval reasons explaining Pharmacist Approval Gate suspensions.
 */
object ClinicalApprovalReasons {
    /** Default pharmacist approval requirement message. */
    const val DEFAULT_PHARMACIST_APPROVAL = "Pharmacist sign-off required for flagged items."

    /** Message explaining flagged items verification. */
    const val FLAGGED_ITEMS_VERIFICATION = "Flagged low confidence or dosage review items requiring human sign-off."

    /**
     * Constructs a failure message when the Safety Audit Agent fails to execute.
     *
     * @param failureDisplayName Display name of the exception or failure reason.
     * @return Formatted clinical rationale message.
     */
    fun auditAgentFailed(failureDisplayName: String): String {
        return "Safety Audit Agent failed ($failureDisplayName). Mandatory pharmacist sign-off required."
    }
}
