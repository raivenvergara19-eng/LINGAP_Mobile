package ph.edu.pup.lingap.staff

import android.widget.LinearLayout
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.logic.AdminLogic
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.Role
import ph.edu.pup.lingap.staff.model.StaffAccount
import ph.edu.pup.lingap.staff.model.Student

/** System Admin: accounts, audit log and system settings. */
class AdminActivity : ShellActivity() {

    override val role = Role.ADMIN

    override fun buildTabs() = listOf(
        Tab(R.string.nav_overview, R.drawable.ic_home, R.string.title_admin_overview) { renderOverview(it) },
        Tab(R.string.nav_accounts, R.drawable.ic_user, R.string.title_accounts) { renderAccounts(it) },
        Tab(R.string.nav_students, R.drawable.ic_document, R.string.title_students) { renderStudents(it) },
        Tab(R.string.nav_audit, R.drawable.ic_shield, R.string.title_audit) { renderAudit(it) },
        Tab(R.string.nav_settings, R.drawable.ic_lock, R.string.title_settings) { renderSettings(it) }
    )

    private fun renderOverview(p: LinearLayout) {
        val acc = RoleRepository.accounts
        addStats(
            p, listOf(
                Triple(R.drawable.ic_user, acc.size.toString(), R.string.stat_accounts),
                Triple(R.drawable.ic_lock, acc.count { it.locked }.toString(), R.string.stat_locked),
                Triple(R.drawable.ic_list, RoleRepository.requests.size.toString(), R.string.stat_requests)
            )
        )
        addSection(p, R.string.section_by_role)
        Role.values().forEach { r ->
            addRow(p, getString(r.labelRes), getString(R.string.accounts_count_fmt, acc.count { it.role == r }))
        }
    }

    private fun renderAccounts(p: LinearLayout) {
        addButton(p, R.string.new_account) { showNewAccount() }
        RoleRepository.accounts.forEach { a ->
            val (label, badge) = when {
                a.locked -> R.string.acc_locked to Badge.URGENT
                !a.active -> R.string.acc_disabled to Badge.GREY
                else -> R.string.acc_active to Badge.OK
            }
            addRow(p, a.name, getString(R.string.account_sub_fmt, a.email, getString(a.role.labelRes)), getString(label), badge) {
                openAccount(a)
            }
        }
    }

    private fun openAccount(a: StaffAccount) {
        showActions(
            a.name, listOf(a.email, getString(a.role.labelRes)),
            R.string.reset_password, { showReset(a) },
            if (a.active) R.string.disable else R.string.enable,
            {
                RoleRepository.toggleActive(a)
                toast(R.string.toast_account_updated)
                refresh()
            }
        )
    }

    // INPUT: name, email, role, temporary password. PROCESS: AdminLogic.validateNewAccount.
    private fun showNewAccount() {
        val roles = Role.values().toList()
        showForm(
            R.string.new_account_title,
            listOf(
                Field("name", R.string.f_full_name, Field.Kind.TEXT),
                Field("email", R.string.f_email, Field.Kind.TEXT, hintRes = R.string.login_hint_email),
                Field("role", R.string.f_role, Field.Kind.CHOICE, roles.map { getString(it.labelRes) }),
                Field("student", R.string.f_student_record, Field.Kind.CHOICE, listOf("—") + RoleRepository.students.map { "${it.name} (${it.id})" }),
                Field("section", R.string.f_adv_section, Field.Kind.TEXT),
                Field("pw", R.string.f_temp_password, Field.Kind.PASSWORD)
            ),
            R.string.create,
            R.string.pw_rule_hint
        ) { f ->
            val email = f.text("email").trim()
            val problem = AdminLogic.validateNewAccount(
                f.text("name"), email, f.text("pw"), RoleRepository.findAccount(email) != null
            )
            val chosenRole = roles[f.index("role")]
            val studentIdx = f.index("student") - 1
            val extra = when {
                chosenRole == Role.STUDENT && studentIdx < 0 -> R.string.err_need_student
                chosenRole == Role.ADVISER && f.text("section").isBlank() -> R.string.err_need_section
                else -> null
            }
            if (problem != null) {
                getString(problem)
            } else if (extra != null) {
                getString(extra)
            } else {
                RoleRepository.createAccount(
                    f.text("name"), email, chosenRole, f.text("pw"),
                    RoleRepository.students.getOrNull(studentIdx)?.id, f.text("section")
                )
                toast(R.string.toast_account_created)
                refresh()
                null
            }
        }
    }

    private fun showReset(a: StaffAccount) {
        showForm(
            R.string.reset_title,
            listOf(Field("pw", R.string.f_new_password, Field.Kind.PASSWORD)),
            R.string.reset_unlock,
            R.string.pw_rule_hint
        ) { f ->
            val problem = AdminLogic.validatePassword(f.text("pw"))
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.resetPassword(a, f.text("pw"))
                toast(R.string.toast_password_reset)
                refresh()
                null
            }
        }
    }

    private fun renderStudents(p: LinearLayout) {
        addButton(p, R.string.add_student) { showNewStudent() }
        if (RoleRepository.students.isEmpty()) addNote(p, getString(R.string.empty_students))
        RoleRepository.students.forEach { st ->
            addRow(p, st.name, getString(R.string.student_full_sub_fmt, st.id, st.grade, st.strand, st.section))
        }
    }

    // INPUT: student number, name, grade, section, strand, contact. PROCESS: AdminLogic.validateStudent.
    private fun showNewStudent() {
        showForm(
            R.string.add_student_title,
            listOf(
                Field("id", R.string.pf_id, Field.Kind.TEXT, hintRes = R.string.hint_student_id),
                Field("name", R.string.f_full_name, Field.Kind.TEXT),
                Field("grade", R.string.pf_grade, Field.Kind.CHOICE, listOf("11", "12")),
                Field("section", R.string.pf_section, Field.Kind.TEXT, hintRes = R.string.hint_section),
                Field("strand", R.string.pf_strand, Field.Kind.CHOICE, RoleRepository.strands),
                Field("email", R.string.pf_email, Field.Kind.TEXT),
                Field("contact", R.string.pf_contact, Field.Kind.NUMBER)
            ),
            R.string.save
        ) { f ->
            val id = f.text("id").trim()
            val problem = AdminLogic.validateStudent(
                id, f.text("name"), f.text("section"), RoleRepository.students.any { it.id.equals(id, true) }
            )
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.addStudent(
                    Student(
                        id, f.text("name").trim(), listOf(11, 12)[f.index("grade")],
                        RoleRepository.strands[f.index("strand")], f.text("section").trim(),
                        f.text("email").trim(), f.text("contact").trim()
                    )
                )
                toast(R.string.toast_student_added)
                refresh()
                null
            }
        }
    }

    private fun renderAudit(p: LinearLayout) {
        if (RoleRepository.audit.isEmpty()) addNote(p, getString(R.string.empty_audit))
        RoleRepository.audit.take(100).forEach { e ->
            addRow(p, e.action, getString(R.string.audit_sub_fmt, e.time, e.by, e.detail))
        }
    }

    private fun renderSettings(p: LinearLayout) {
        val s = RoleRepository.settings
        addInfo(p, R.string.set_timeout, getString(R.string.minutes_fmt, s.timeoutMinutes))
        addInfo(p, R.string.set_max_attempts, s.maxAttempts.toString())
        addInfo(p, R.string.set_maintenance, getString(if (s.maintenance) R.string.on else R.string.off))
        addButton(p, R.string.edit_settings) { showSettingsForm() }
    }

    private fun showSettingsForm() {
        val s = RoleRepository.settings
        showForm(
            R.string.settings_title,
            listOf(
                Field("timeout", R.string.set_timeout, Field.Kind.NUMBER, prefill = s.timeoutMinutes.toString()),
                Field("max", R.string.set_max_attempts, Field.Kind.NUMBER, prefill = s.maxAttempts.toString()),
                Field("maint", R.string.set_maintenance_long, Field.Kind.CHECK)
            ),
            R.string.save
        ) { f ->
            val timeout = f.text("timeout").toIntOrNull()
            val max = f.text("max").toIntOrNull()
            val problem = AdminLogic.validateSettings(timeout, max)
            if (problem != null) {
                getString(problem)
            } else {
                RoleRepository.saveSettings(timeout!!, max!!, f.checked("maint"))
                toast(R.string.toast_settings_saved)
                refresh()
                null
            }
        }
    }
}
