package ph.edu.pup.lingap.staff

import android.content.Context
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.RequestLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.Counselor
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.GuidanceRequest

/** "Personal concern · In-person · Urgency 3" */
fun Context.requestSubtitle(r: GuidanceRequest): String =
    getString(R.string.request_sub_fmt, r.type, r.modality, r.urgency)

fun Context.requestTitle(r: GuidanceRequest): String =
    getString(R.string.request_title_fmt, r.id, r.student.name)

/** Detail lines used by the request dialogs. */
fun Context.requestLines(r: GuidanceRequest): List<String> = listOfNotNull(
    getString(R.string.dl_student, r.student.name, r.student.id),
    getString(R.string.dl_type, r.type),
    getString(R.string.dl_source, r.source),
    getString(R.string.dl_modality, r.modality),
    getString(R.string.dl_urgency, getString(RequestLogic.urgencyLabelRes(r.urgency))),
    getString(R.string.dl_status, getString(r.status.labelRes)),
    r.counselor?.let { getString(R.string.dl_counselor, it.name) },
    r.schedule?.let { getString(R.string.dl_schedule, it) },
    if (r.returnedNote) getString(R.string.dl_returned) else null
)

fun counselorBadge(status: CounselorStatus): Badge = when (status) {
    CounselorStatus.AVAILABLE -> Badge.OK
    CounselorStatus.IN_SESSION -> Badge.WARN
    else -> Badge.GREY
}

fun Context.counselorOption(c: Counselor): String =
    getString(R.string.counselor_option_fmt, c.name, getString(RoleRepository.statusOf(c).labelRes))
