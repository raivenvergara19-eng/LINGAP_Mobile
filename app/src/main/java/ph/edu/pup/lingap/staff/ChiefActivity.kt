package ph.edu.pup.lingap.staff

import android.widget.LinearLayout
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.ReportLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.RequestStatus
import ph.edu.pup.lingap.staff.model.Role

/** Chief Counselor: approve / return assignments, manage the rotation order, view reports. */
class ChiefActivity : ShellActivity() {

    override val role = Role.CHIEF

    override fun buildTabs() = listOf(
        Tab(R.string.nav_approvals, R.drawable.ic_shield, R.string.title_approvals) { renderApprovals(it) },
        Tab(R.string.nav_rotation, R.drawable.ic_list, R.string.title_rotation) { renderRotation(it) },
        Tab(R.string.nav_reports, R.drawable.ic_document, R.string.title_reports) { renderReports(it) },
        Tab(R.string.nav_updates, R.drawable.ic_bell, R.string.title_updates) { renderUpdates(it, true) }
    )

    private fun renderApprovals(p: LinearLayout) {
        val pending = RoleRepository.requests.filter { it.status == RequestStatus.FOR_APPROVAL }
        addStats(
            p, listOf(
                Triple(R.drawable.ic_shield, pending.size.toString(), R.string.stat_approval),
                Triple(R.drawable.ic_calendar, RoleRepository.requests.count { it.status == RequestStatus.SCHEDULED }.toString(), R.string.stat_scheduled)
            )
        )
        addSection(p, R.string.section_pending_approvals)
        if (pending.isEmpty()) addNote(p, getString(R.string.empty_approvals))
        pending.forEach { r ->
            val to = r.counselor?.name.orEmpty()
            addRow(p, requestTitle(r), getString(R.string.approval_sub_fmt, to, requestSubtitle(r)), getString(r.status.labelRes), Badge.WARN) {
                showActions(
                    requestTitle(r), requestLines(r),
                    R.string.approve, {
                        RoleRepository.approveAssignment(r)
                        toast(R.string.toast_approved)
                        refresh()
                    },
                    R.string.return_to_desk, {
                        RoleRepository.returnAssignment(r)
                        toast(R.string.toast_returned)
                        refresh()
                    }
                )
            }
        }
    }

    private fun renderRotation(p: LinearLayout) {
        addNote(p, getString(R.string.rotation_note))
        val nextIndex = RoleRepository.nextIndex()
        if (nextIndex < 0) addNote(p, getString(R.string.empty_counselors))
        RoleRepository.rotation.forEachIndexed { i, c ->
            val st = RoleRepository.statusOf(c)
            val chip = if (i == nextIndex) getString(R.string.next_up) else getString(st.labelRes)
            addRow(p, "${i + 1}. ${c.name}", getString(st.labelRes), chip, if (i == nextIndex) Badge.INFO else counselorBadge(st)) {
                showActions(
                    c.name, listOf(getString(R.string.move_end_question)),
                    R.string.move_to_end, {
                        RoleRepository.moveToEnd(c)
                        toast(R.string.toast_rotation)
                        refresh()
                    }
                )
            }
        }
    }

    private fun renderReports(p: LinearLayout) {
        val all = RoleRepository.requests
        addStats(
            p, listOf(
                Triple(R.drawable.ic_list, all.size.toString(), R.string.stat_total),
                Triple(R.drawable.ic_bell, ReportLogic.urgentCount(all).toString(), R.string.stat_urgent),
                Triple(R.drawable.ic_calendar, ReportLogic.countByStatus(all, RequestStatus.DONE).toString(), R.string.stat_done)
            )
        )
        addSection(p, R.string.section_by_type)
        ReportLogic.countByType(all).forEach { (type, n) ->
            addRow(p, type, getString(R.string.requests_count_fmt, n), n.toString(), Badge.INFO)
        }
        addSection(p, R.string.section_by_status)
        RequestStatus.values().forEach { s ->
            addRow(p, getString(s.labelRes), getString(R.string.requests_count_fmt, ReportLogic.countByStatus(all, s)), null)
        }
    }
}
