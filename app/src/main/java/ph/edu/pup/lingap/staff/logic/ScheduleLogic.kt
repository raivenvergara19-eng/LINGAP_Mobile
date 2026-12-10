package ph.edu.pup.lingap.staff.logic

import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R
import ph.edu.pup.lingap.staff.model.Appointment
import ph.edu.pup.lingap.staff.model.AppointmentStatus

/** PROCESS step for the Overview and Schedule screens. */
object ScheduleLogic {

    fun sortedByTime(list: List<Appointment>): List<Appointment> =
        list.sortedWith(compareBy({ it.hour24 }, { it.minute }))

    fun firstAppointment(list: List<Appointment>): Appointment? = sortedByTime(list).firstOrNull()

    fun countPending(list: List<Appointment>): Int =
        list.count { it.status == AppointmentStatus.PENDING }

    /** Greeting string for the given hour of the day (0-23). */
    @StringRes
    fun greetingFor(hourOfDay: Int): Int = when {
        hourOfDay < 12 -> R.string.greeting_morning
        hourOfDay < 18 -> R.string.greeting_afternoon
        else -> R.string.greeting_evening
    }
}
