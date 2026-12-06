package ph.edu.pup.lingap.staff.logic

import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R
import ph.edu.pup.lingap.staff.model.Counselor
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.GuidanceRequest
import ph.edu.pup.lingap.staff.model.RequestStatus

/** Round-robin counselor suggestion (PROCESS step of the Assign feature). */
object RotationLogic {

    const val URGENT_LEVEL = 4

    /**
     * Next counselor after [lastIndex] in [order] who is available.
     * Urgency 4-5 override the turn order: the first available counselor is picked.
     */
    fun propose(
        order: List<Counselor>,
        lastIndex: Int,
        urgency: Int,
        statusOf: (Counselor) -> CounselorStatus
    ): Counselor? {
        val n = order.size
        if (n == 0) return null
        val start = if (urgency >= URGENT_LEVEL) 0 else lastIndex + 1
        for (i in 0 until n) {
            val c = order[(start + i) % n]
            if (statusOf(c) == CounselorStatus.AVAILABLE) return c
        }
        return null
    }

    /** Urgent assignments do not use up a counselor's turn. */
    fun usesTurn(urgency: Int): Boolean = urgency < URGENT_LEVEL
}

/** Validation for creating a request or a referral. */
object RequestLogic {
    @StringRes
    fun validateRequest(type: String, consent: Boolean): Int? = when {
        type.isEmpty() -> R.string.err_choose_type
        !consent -> R.string.err_consent
        else -> null
    }

    @StringRes
    fun validateReferral(reason: String): Int? =
        if (reason.trim().length < 5) R.string.err_reason else null

    fun urgencyLabelRes(level: Int): Int = when (level) {
        1 -> R.string.urg_1
        2 -> R.string.urg_2
        3 -> R.string.urg_3
        4 -> R.string.urg_4
        else -> R.string.urg_5
    }
}

/** Counting used on the Chief Counselor's report screen. */
object ReportLogic {
    fun countByStatus(list: List<GuidanceRequest>, status: RequestStatus): Int =
        list.count { it.status == status }

    fun urgentCount(list: List<GuidanceRequest>): Int =
        list.count { it.urgency >= RotationLogic.URGENT_LEVEL }

    fun countByType(list: List<GuidanceRequest>): List<Pair<String, Int>> =
        list.groupBy { it.type }.map { it.key to it.value.size }.sortedByDescending { it.second }
}

/** Validation for the System Admin forms. */
object AdminLogic {

    @StringRes
    fun validatePassword(pw: String): Int? = when {
        pw.length < 8 -> R.string.err_pw_rule
        pw.none { it.isUpperCase() } -> R.string.err_pw_rule
        pw.none { it.isLowerCase() } -> R.string.err_pw_rule
        pw.none { it.isDigit() } -> R.string.err_pw_rule
        else -> null
    }

    @StringRes
    fun validateNewAccount(name: String, email: String, pw: String, emailTaken: Boolean): Int? = when {
        name.trim().length < 3 -> R.string.err_acc_name
        !email.lowercase().endsWith("@pup.edu.ph") || email.length < 14 -> R.string.err_email_domain
        emailTaken -> R.string.err_acc_taken
        else -> validatePassword(pw)
    }

    @StringRes
    fun validateStudent(id: String, name: String, section: String, idTaken: Boolean): Int? = when {
        id.length < 5 -> R.string.err_student_id
        idTaken -> R.string.err_student_taken
        name.trim().length < 3 -> R.string.err_acc_name
        section.isBlank() -> R.string.err_section
        else -> null
    }

    /** Returns the error string resource, or null when the settings are valid. */
    @StringRes
    fun validateSettings(timeout: Int?, maxAttempts: Int?): Int? = when {
        timeout == null || timeout !in 1..120 -> R.string.err_timeout
        maxAttempts == null || maxAttempts !in 3..10 -> R.string.err_max_attempts
        else -> null
    }
}
