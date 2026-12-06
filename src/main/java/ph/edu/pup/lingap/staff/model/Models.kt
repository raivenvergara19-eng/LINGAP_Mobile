package ph.edu.pup.lingap.staff.model

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R

/** Status chip of an appointment (label, chip background and text colour). */
enum class AppointmentStatus(
    @StringRes val labelRes: Int,
    @DrawableRes val chipRes: Int,
    @ColorRes val textColorRes: Int
) {
    CONFIRMED(R.string.status_confirmed, R.drawable.bg_chip_confirmed, R.color.ok_text),
    PENDING(R.string.status_pending, R.drawable.bg_chip_pending, R.color.pending_text)
}

/** Real-time counselor status shown to the front desk and the Chief Counselor. */
enum class CounselorStatus(@StringRes val labelRes: Int) {
    AVAILABLE(R.string.counselor_available),
    IN_SESSION(R.string.counselor_in_session),
    ON_OFFICIAL_BUSINESS(R.string.counselor_official_business),
    ON_LEAVE(R.string.counselor_on_leave)
}

/** One student session on the counselor's schedule (mock data). */
data class Appointment(
    val id: Int,
    val hour24: Int,
    val minute: Int,
    val timeLabel: String,
    val studentName: String,
    val studentNumber: String,
    val concern: String,
    val modality: String,
    val status: AppointmentStatus,
    val dateLabel: String = ""
)

/** An announcement published by the counselor. */
data class Announcement(
    val id: Int,
    val title: String,
    val message: String,
    val audience: String,
    val publishedLabel: String,
    val isToday: Boolean
)
