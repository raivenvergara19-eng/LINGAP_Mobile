package ph.edu.pup.lingap.staff

import android.widget.LinearLayout
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.RequestLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.RequestStatus
import ph.edu.pup.lingap.staff.model.Role

/** Student: request a guidance appointment, track requests, read announcements, view profile. */
class StudentActivity : ShellActivity() {

    override val role = Role.STUDENT

    override fun buildTabs() = listOf(
        Tab(R.string.nav_overview, R.drawable.ic_home, R.string.title_student_overview) { renderOverview(it) },
        Tab(R.string.nav_my_requests, R.drawable.ic_list, R.string.title_my_requests) { renderRequests(it) },
        Tab(R.string.nav_updates, R.drawable.ic_bell, R.string.title_updates) { renderUpdates(it, false) },
        Tab(R.string.nav_profile, R.drawable.ic_user, R.string.title_profile) { renderProfile(it) }
    )

    private fun mine() = RoleRepository.currentStudent()?.let { RoleRepository.requestsOf(it) } ?: emptyList()

    /** True (and shows a note) when no student record is linked to this account. */
    private fun noRecord(p: LinearLayout): Boolean {
        if (RoleRepository.currentStudent() != null) return false
        addNote(p, getString(R.string.no_student_record))
        return true
    }

    private fun renderOverview(p: LinearLayout) {
        if (noRecord(p)) return
        val list = mine()
        val s = RoleRepository.currentStudent() ?: return
        addNote(p, getString(R.string.student_sub_fmt, s.id, s.grade, s.strand))
        addStats(
            p, listOf(
                Triple(R.drawable.ic_list, list.count { it.status != RequestStatus.DONE }.toString(), R.string.stat_active),
                Triple(R.drawable.ic_calendar, list.count { it.status == RequestStatus.SCHEDULED }.toString(), R.string.stat_scheduled),
                Triple(R.drawable.ic_shield, list.count { it.status == RequestStatus.DONE }.toString(), R.string.stat_done)
            )
        )
        addButton(p, R.string.request_appointment) { showRequestForm() }
        addSection(p, R.string.section_upcoming_appt)
        val next = list.firstOrNull { it.status == RequestStatus.SCHEDULED }
        if (next == null) {
            addNote(p, getString(R.string.no_upcoming))
        } else {
            addRow(
                p, next.schedule.orEmpty(),
                getString(R.string.upcoming_sub_fmt, next.modality, next.counselor?.name.orEmpty()),
                getString(next.status.labelRes), Badge.OK
            ) { showMessage(requestTitle(next), requestLines(next)) }
        }
    }

    private fun renderRequests(p: LinearLayout) {
        if (noRecord(p)) return
        addButton(p, R.string.request_appointment) { showRequestForm() }
        val list = mine()
        if (list.isEmpty()) addNote(p, getString(R.string.empty_requests))
        list.forEach { r ->
            addRow(p, r.type, getString(R.string.my_request_sub_fmt, r.id, r.modality), getString(r.status.labelRes), r.status.badge) {
                showMessage(requestTitle(r), requestLines(r))
            }
        }
    }

    // INPUT: type, modality, urgency, consent. PROCESS: RequestLogic.validateRequest. OUTPUT: new request.
    private fun showRequestForm() {
        val me = RoleRepository.currentStudent() ?: return
        val urg = RoleRepository.urgencyLevels
        showForm(
            R.string.request_title,
            listOf(
                Field("type", R.string.f_type, Field.Kind.CHOICE, listOf("") + RoleRepository.referralTypes),
                Field("modality", R.string.f_modality, Field.Kind.CHOICE, RoleRepository.modalities),
                Field("urgency", R.string.f_urgency_self, Field.Kind.CHOICE, urg, prefill = "2"),
                Field("consent", R.string.f_consent_self, Field.Kind.CHECK)
            ),
            R.string.submit,
            R.string.request_intro
        ) { f ->
            val type = RoleRepository.referralTypes.getOrNull(f.index("type") - 1).orEmpty()
            val problem = RequestLogic.validateRequest(type, f.checked("consent"))
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.createRequest(
                    me, type, "Student request",
                    RoleRepository.modalities[f.index("modality")], urg[f.index("urgency")].toInt()
                )
                toast(R.string.toast_request_sent)
                refresh()
                null
            }
        }
    }

    private fun renderProfile(p: LinearLayout) {
        if (noRecord(p)) return
        val s = RoleRepository.currentStudent() ?: return
        addInfo(p, R.string.pf_name, s.name)
        addInfo(p, R.string.pf_id, s.id)
        addInfo(p, R.string.pf_grade, getString(R.string.grade_fmt, s.grade))
        addInfo(p, R.string.pf_strand, s.strand)
        addInfo(p, R.string.pf_section, s.section)
        addInfo(p, R.string.pf_email, s.email)
        addInfo(p, R.string.pf_contact, s.contact)
        addNote(p, getString(R.string.retention_note))
    }
}
