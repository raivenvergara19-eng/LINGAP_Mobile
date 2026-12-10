package ph.edu.pup.lingap.staff

import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.RequestLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.GuidanceRequest
import ph.edu.pup.lingap.staff.model.Referral
import ph.edu.pup.lingap.staff.model.RequestStatus
import ph.edu.pup.lingap.staff.model.Role

/**
 * Front Desk: log walk-in / SINTA requests, assign a counselor (rotation suggestion),
 * log adviser referrals and see counselor availability.
 */
class FrontDeskActivity : ShellActivity() {

    override val role = Role.FRONT_DESK

    override fun buildTabs() = listOf(
        Tab(R.string.nav_overview, R.drawable.ic_home, R.string.title_fd_overview) { renderOverview(it) },
        Tab(R.string.nav_requests, R.drawable.ic_list, R.string.title_requests) { renderRequests(it) },
        Tab(R.string.nav_referrals, R.drawable.ic_document, R.string.title_referrals) { renderReferrals(it) },
        Tab(R.string.nav_counselors, R.drawable.ic_user, R.string.title_counselors) { renderCounselors(it) }
    )

    private fun renderOverview(p: android.widget.LinearLayout) {
        val all = RoleRepository.requests
        val waiting = all.filter { it.status == RequestStatus.NEW }
        addStats(
            p, listOf(
                Triple(R.drawable.ic_list, waiting.size.toString(), R.string.stat_waiting),
                Triple(R.drawable.ic_shield, all.count { it.status == RequestStatus.FOR_APPROVAL }.toString(), R.string.stat_approval),
                Triple(R.drawable.ic_calendar, all.count { it.status == RequestStatus.SCHEDULED }.toString(), R.string.stat_scheduled)
            )
        )
        addSection(p, R.string.section_needs_counselor)
        if (waiting.isEmpty()) addNote(p, getString(R.string.empty_waiting))
        waiting.forEach { r -> addRequestRow(p, r) }
    }

    private fun renderRequests(p: android.widget.LinearLayout) {
        addButton(p, R.string.log_request) { showLogRequest() }
        if (RoleRepository.requests.isEmpty()) addNote(p, getString(R.string.empty_requests))
        RoleRepository.requests.forEach { r -> addRequestRow(p, r) }
    }

    private fun addRequestRow(p: android.widget.LinearLayout, r: GuidanceRequest) {
        val badge = if (r.status == RequestStatus.NEW && r.urgency >= 4) Badge.URGENT else r.status.badge
        addRow(p, requestTitle(r), requestSubtitle(r), getString(r.status.labelRes), badge) { openRequest(r) }
    }

    private fun openRequest(r: GuidanceRequest) {
        if (r.status == RequestStatus.NEW) {
            showActions(requestTitle(r), requestLines(r), R.string.assign_counselor, { showAssign(r) })
        } else {
            showMessage(requestTitle(r), requestLines(r))
        }
    }

    // Feature: log a walk-in / SINTA request.  INPUT: student, type, source, modality, urgency, consent
    private fun showLogRequest() {
        if (RoleRepository.students.isEmpty()) {
            toast(R.string.err_no_students)
            return
        }
        val names = RoleRepository.students.map { it.name }
        val urg = RoleRepository.urgencyLevels
        showForm(
            R.string.log_request_title,
            listOf(
                Field("student", R.string.f_student, Field.Kind.CHOICE, names),
                Field("type", R.string.f_type, Field.Kind.CHOICE, listOf("") + RoleRepository.referralTypes),
                Field("source", R.string.f_source, Field.Kind.CHOICE, listOf("Walk-in", "SINTA")),
                Field("modality", R.string.f_modality, Field.Kind.CHOICE, RoleRepository.modalities),
                Field("urgency", R.string.f_urgency, Field.Kind.CHOICE, urg, prefill = "2"),
                Field("consent", R.string.f_consent, Field.Kind.CHECK)
            ),
            R.string.save,
            R.string.log_request_intro
        ) { f ->
            val type = RoleRepository.referralTypes.getOrNull(f.index("type") - 1).orEmpty()
            // PROCESS
            val problem = RequestLogic.validateRequest(type, f.checked("consent"))
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.createRequest(
                    RoleRepository.students[f.index("student")], type,
                    listOf("Walk-in", "SINTA")[f.index("source")],
                    RoleRepository.modalities[f.index("modality")],
                    urg[f.index("urgency")].toInt()
                )
                // OUTPUT
                toast(R.string.toast_request_logged)
                refresh()
                null
            }
        }
    }

    // Feature: assign a counselor. INPUT: chosen counselor; PROCESS: rotation suggestion + availability check
    private fun showAssign(r: GuidanceRequest) {
        val suggestion = RoleRepository.suggestCounselor(r)
        val counselors = RoleRepository.counselors
        if (counselors.isEmpty()) {
            toast(R.string.empty_counselors)
            return
        }
        val options = counselors.map { counselorOption(it) }
        showForm(
            R.string.assign_title,
            listOf(
                Field(
                    "counselor", R.string.f_counselor, Field.Kind.CHOICE, options,
                    prefill = suggestion?.let { counselorOption(it) }.orEmpty()
                )
            ),
            R.string.submit_for_approval,
            R.string.assign_intro
        ) { f ->
            val chosen = counselors[f.index("counselor")]
            if (RoleRepository.statusOf(chosen) != CounselorStatus.AVAILABLE) {
                getString(R.string.err_not_available)
            } else {
                RoleRepository.submitAssignment(r, chosen)
                toast(R.string.toast_submitted)
                refresh()
                null
            }
        }
    }

    private fun renderReferrals(p: android.widget.LinearLayout) {
        if (RoleRepository.referrals.isEmpty()) addNote(p, getString(R.string.empty_referrals))
        RoleRepository.referrals.forEach { ref ->
            addRow(
                p, ref.student.name, getString(R.string.referral_sub_fmt, ref.adviserName, ref.reason),
                getString(if (ref.logged) R.string.ref_logged else R.string.ref_pending),
                if (ref.logged) Badge.OK else Badge.WARN
            ) { openReferral(ref) }
        }
    }

    private fun openReferral(ref: Referral) {
        val lines = listOf(
            getString(R.string.dl_student, ref.student.name, ref.student.id),
            getString(R.string.dl_adviser, ref.adviserName),
            getString(R.string.dl_reason, ref.reason)
        )
        if (ref.logged) {
            showMessage(ref.student.name, lines)
        } else {
            showActions(ref.student.name, lines, R.string.log_as_request, {
                RoleRepository.logReferral(ref)
                toast(R.string.toast_request_logged)
                refresh()
            })
        }
    }

    private fun renderCounselors(p: android.widget.LinearLayout) {
        addNote(p, getString(R.string.counselors_note))
        if (RoleRepository.counselors.isEmpty()) addNote(p, getString(R.string.empty_counselors))
        RoleRepository.counselors.forEach { c ->
            val st = RoleRepository.statusOf(c)
            addRow(p, c.name, getString(R.string.counselor_row_sub), getString(st.labelRes), counselorBadge(st))
        }
    }
}
