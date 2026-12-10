package ph.edu.pup.lingap.staff

import android.widget.LinearLayout
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.RequestLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.Role

/** Class Adviser: see advisory students, refer a student to guidance, read announcements. */
class AdviserActivity : ShellActivity() {

    override val role = Role.ADVISER

    private val myStudents get() = RoleRepository.advisees()

    override fun buildTabs() = listOf(
        Tab(R.string.nav_overview, R.drawable.ic_home, R.string.title_adviser_overview) { renderOverview(it) },
        Tab(R.string.nav_referrals, R.drawable.ic_document, R.string.title_referrals) { renderReferrals(it) },
        Tab(R.string.nav_updates, R.drawable.ic_bell, R.string.title_updates) { renderUpdates(it, false) }
    )

    private fun renderOverview(p: LinearLayout) {
        val mine = RoleRepository.referrals.filter { r -> myStudents.any { it.id == r.student.id } }
        addStats(
            p, listOf(
                Triple(R.drawable.ic_user, myStudents.size.toString(), R.string.stat_students),
                Triple(R.drawable.ic_document, mine.size.toString(), R.string.stat_referrals),
                Triple(R.drawable.ic_clock, mine.count { !it.logged }.toString(), R.string.stat_pending)
            )
        )
        addInfo(p, R.string.advisory_section, RoleRepository.advisorySection().ifEmpty { "—" })
        addSection(p, R.string.section_my_students)
        if (myStudents.isEmpty()) addNote(p, getString(R.string.empty_advisees))
        myStudents.forEach { s ->
            addRow(p, s.name, getString(R.string.student_sub_fmt, s.id, s.grade, s.strand))
        }
    }

    private fun renderReferrals(p: LinearLayout) {
        addButton(p, R.string.refer_student) { showReferForm() }
        val list = RoleRepository.referrals.filter { r -> myStudents.any { it.id == r.student.id } }
        if (list.isEmpty()) addNote(p, getString(R.string.empty_referrals))
        list.forEach { ref ->
            addRow(
                p, ref.student.name, ref.reason,
                getString(if (ref.logged) R.string.ref_logged else R.string.ref_pending),
                if (ref.logged) Badge.OK else Badge.WARN
            ) {
                showMessage(
                    ref.student.name, listOf(
                        getString(R.string.dl_student, ref.student.name, ref.student.id),
                        getString(R.string.dl_reason, ref.reason)
                    )
                )
            }
        }
    }

    // INPUT: student + reason. PROCESS: RequestLogic.validateReferral. OUTPUT: new referral in the list.
    private fun showReferForm() {
        val students = myStudents
        if (students.isEmpty()) {
            toast(R.string.empty_advisees)
            return
        }
        showForm(
            R.string.refer_title,
            listOf(
                Field("student", R.string.f_student, Field.Kind.CHOICE, students.map { it.name }),
                Field("reason", R.string.f_reason, Field.Kind.MULTILINE, hintRes = R.string.hint_reason)
            ),
            R.string.submit,
            R.string.refer_intro
        ) { f ->
            val problem = RequestLogic.validateReferral(f.text("reason"))
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.addReferral(students[f.index("student")], f.text("reason"))
                toast(R.string.toast_referred)
                refresh()
                null
            }
        }
    }
}
