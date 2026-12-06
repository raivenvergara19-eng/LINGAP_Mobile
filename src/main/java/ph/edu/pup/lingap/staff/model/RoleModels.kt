package ph.edu.pup.lingap.staff.model

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R

/** The six roles of the LINGAP system. */
enum class Role(@StringRes val labelRes: Int) {
    ADMIN(R.string.role_admin),
    FRONT_DESK(R.string.role_front_desk),
    CHIEF(R.string.role_chief),
    COUNSELOR(R.string.role_counselor),
    ADVISER(R.string.role_adviser),
    STUDENT(R.string.role_student)
}

/** Coloured chip used on list rows (background drawable + text colour). */
enum class Badge(@DrawableRes val bgRes: Int, @ColorRes val textRes: Int) {
    OK(R.drawable.bg_chip_confirmed, R.color.ok_text),
    WARN(R.drawable.bg_chip_pending, R.color.pending_text),
    INFO(R.drawable.bg_chip_info, R.color.info_text),
    URGENT(R.drawable.bg_chip_urgent, R.color.urgent_text),
    GREY(R.drawable.bg_chip_grey, R.color.chip_grey_text)
}

/** Life cycle of a guidance request. */
enum class RequestStatus(@StringRes val labelRes: Int, val badge: Badge) {
    NEW(R.string.rs_new, Badge.INFO),
    FOR_APPROVAL(R.string.rs_for_approval, Badge.WARN),
    SCHEDULED(R.string.rs_scheduled, Badge.OK),
    DONE(R.string.rs_done, Badge.GREY)
}

data class Student(
    val id: String,
    val name: String,
    val grade: Int,
    val strand: String,
    val section: String,
    val email: String,
    val contact: String
)

data class Counselor(val id: Int, val name: String)

/** A guidance request. Mutable because it moves through the workflow. */
class GuidanceRequest(
    val id: String,
    val student: Student,
    val type: String,
    val source: String,
    val modality: String,
    val urgency: Int,
    var status: RequestStatus,
    var counselor: Counselor?,
    var schedule: String?,
    var returnedNote: Boolean = false,
    var timeLabel: String = "—",
    var dateLabel: String = "",
    var slotHour: Int = 99,
    var slotMinute: Int = 0
)

class Referral(
    val id: String,
    val student: Student,
    val reason: String,
    val adviserName: String,
    var logged: Boolean
)

class StaffAccount(
    val id: Int,
    val name: String,
    val email: String,
    val role: Role,
    var password: String,
    var active: Boolean = true,
    var failedAttempts: Int = 0,
    var locked: Boolean = false,
    val studentId: String? = null,
    val section: String? = null
)

data class AuditEntry(val time: String, val by: String, val action: String, val detail: String)

class AppSettings(var timeoutMinutes: Int, var maxAttempts: Int, var maintenance: Boolean)

enum class SignInResult { OK, BAD_CREDENTIALS, LOCKED, DISABLED, MAINTENANCE }
