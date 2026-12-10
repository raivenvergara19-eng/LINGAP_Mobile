package ph.edu.pup.lingap.staff.data

import ph.edu.pup.lingap.staff.model.Announcement
import ph.edu.pup.lingap.staff.model.Appointment
import ph.edu.pup.lingap.staff.model.AppointmentStatus
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.RequestStatus

object MockRepository {

    var currentStatus: CounselorStatus
        get() = RoleRepository.statusFor(Session.account?.id)
        set(value) = RoleRepository.setStatus(Session.account?.id, value)

    fun counselorInitials(): String {
        val name = Session.account?.name.orEmpty()
        return name.split(" ").filter { it.isNotBlank() && it.first().isLetter() && !it.endsWith(".") }
            .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "C" }
    }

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

    private var nextAnnouncementId = 1

    val announcements: MutableList<Announcement> = mutableListOf()

    val notifications: List<String>
        get() = appointments.map {
            "${it.studentName}: ${it.concern} (${if (it.status == AppointmentStatus.CONFIRMED) "confirmed" else "awaiting approval"})."
        }

    fun addAnnouncement(title: String, message: String, audience: String): Announcement {
        val announcement = Announcement(
            nextAnnouncementId++, title, message, audience, "today", true
        )
        announcements.add(0, announcement)
        return announcement
    }
}
