package ph.edu.pup.lingap.staff.data

import ph.edu.pup.lingap.staff.model.Announcement
import ph.edu.pup.lingap.staff.model.Appointment
import ph.edu.pup.lingap.staff.model.AppointmentStatus
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.RequestStatus

/**
 * Counselor-side view of the in-memory data. It holds no sample records: appointments come
 * from the requests that the Front Desk assigned to the signed-in counselor, and
 * announcements are the ones published in the app.
 */
object MockRepository {

    /** The signed-in counselor's availability. Stored per counselor account. */
    var currentStatus: CounselorStatus
        get() = RoleRepository.statusFor(Session.account?.id)
        set(value) = RoleRepository.setStatus(Session.account?.id, value)

    fun counselorInitials(): String {
        val name = Session.account?.name.orEmpty()
        return name.split(" ").filter { it.isNotBlank() && it.first().isLetter() && !it.endsWith(".") }
            .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "C" }
    }

    /** Requests assigned to the signed-in counselor, shown as appointments. */
    val appointments: List<Appointment>
        get() {
            val me = Session.account?.id ?: return emptyList()
            return RoleRepository.requests
                .filter {
                    it.counselor?.id == me &&
                        (it.status == RequestStatus.SCHEDULED || it.status == RequestStatus.FOR_APPROVAL)
                }
                .map {
                    Appointment(
                        it.id.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0,
                        it.slotHour, it.slotMinute, it.timeLabel,
                        it.student.name, it.student.id, it.type, it.modality,
                        if (it.status == RequestStatus.SCHEDULED) AppointmentStatus.CONFIRMED else AppointmentStatus.PENDING,
                        it.dateLabel
                    )
                }
        }

    // ---- Announcements (newest first) ----
    private var nextAnnouncementId = 1

    val announcements: MutableList<Announcement> = mutableListOf()

    val notifications: List<String>
        get() = appointments.map {
            "${it.studentName}: ${it.concern} (${if (it.status == AppointmentStatus.CONFIRMED) "confirmed" else "awaiting approval"})."
        }

    /** Adds a new announcement at the top of the list and returns it. */
    fun addAnnouncement(title: String, message: String, audience: String): Announcement {
        val announcement = Announcement(
            nextAnnouncementId++, title, message, audience, "today", true
        )
        announcements.add(0, announcement)
        return announcement
    }
}
