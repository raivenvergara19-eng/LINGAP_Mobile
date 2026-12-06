package ph.edu.pup.lingap.staff.data

import ph.edu.pup.lingap.staff.logic.RotationLogic
import ph.edu.pup.lingap.staff.model.AppSettings
import ph.edu.pup.lingap.staff.model.AuditEntry
import ph.edu.pup.lingap.staff.model.Counselor
import ph.edu.pup.lingap.staff.model.CounselorStatus
import ph.edu.pup.lingap.staff.model.GuidanceRequest
import ph.edu.pup.lingap.staff.model.Referral
import ph.edu.pup.lingap.staff.model.RequestStatus
import ph.edu.pup.lingap.staff.model.Role
import ph.edu.pup.lingap.staff.model.SignInResult
import ph.edu.pup.lingap.staff.model.StaffAccount
import ph.edu.pup.lingap.staff.model.Student
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The signed-in account for the running app (mock session). */
object Session {
    var account: StaffAccount? = null
    fun clear() { account = null }
}

/**
 * In-memory mock data for the Front Desk, Chief Counselor, Class Adviser, Student and
 * System Admin screens. Stands in for the Laravel/MySQL backend; all data is synthetic and
 * resets when the app process ends.
 */
object RoleRepository {

    const val DEFAULT_PASSWORD = "Lingap@2026"

    val referralTypes = listOf(
        "Academic concern", "Personal concern", "Career guidance", "Behavioral concern", "Family concern"
    )
    val sources = listOf("Walk-in", "SINTA", "Adviser referral", "Student request")
    val strands = listOf("—", "STEM", "ABM", "HUMSS", "GAS", "TVL-ICT")
    val modalities = listOf("In-person", "Online")
    val urgencyLevels = listOf("1", "2", "3", "4", "5")

    // ---- Students (added by the System Admin) ----
    val students: MutableList<Student> = mutableListOf()

    fun addStudent(s: Student) {
        students.add(s)
        log(actor(), "Student record added", s.id)
    }

    // ---- Counselors = active counselor accounts ----
    val counselors: List<Counselor>
        get() = accounts.filter { it.role == Role.COUNSELOR && it.active }.map { Counselor(it.id, it.name) }

    private val statusById = mutableMapOf<Int, CounselorStatus>()

    fun statusFor(id: Int?): CounselorStatus = statusById[id] ?: CounselorStatus.AVAILABLE
    fun setStatus(id: Int?, status: CounselorStatus) {
        if (id != null) statusById[id] = status
    }
    fun statusOf(c: Counselor): CounselorStatus = statusFor(c.id)

    /** Rotation order (counselor ids) and who received the last assignment. */
    private val rotationIds = mutableListOf<Int>()
    private var lastAssignedId: Int? = null

    val rotation: List<Counselor>
        get() {
            val cs = counselors
            rotationIds.retainAll(cs.map { it.id })
            cs.forEach { if (it.id !in rotationIds) rotationIds.add(it.id) }
            return rotationIds.map { id -> cs.first { it.id == id } }
        }

    fun lastAssignedIndex(): Int = rotation.indexOfFirst { it.id == lastAssignedId }

    /** Index of the counselor whose turn is next, or -1 when there are no counselors. */
    fun nextIndex(): Int {
        val n = rotation.size
        return if (n == 0) -1 else (lastAssignedIndex() + 1) % n
    }

    // ---- Requests ----
    private var nextRequestNo = 101

    val requests: MutableList<GuidanceRequest> = mutableListOf()

    val referrals: MutableList<Referral> = mutableListOf()

    // ---- Accounts ----
    private var nextAccountId = 5

    val accounts: MutableList<StaffAccount> = mutableListOf(
        StaffAccount(1, "System Admin", "admin@pup.edu.ph", Role.ADMIN, DEFAULT_PASSWORD),
        StaffAccount(2, "Front Desk", "frontdesk@pup.edu.ph", Role.FRONT_DESK, DEFAULT_PASSWORD),
        StaffAccount(3, "Chief Counselor", "chief@pup.edu.ph", Role.CHIEF, DEFAULT_PASSWORD),
        StaffAccount(4, "Counselor", "counselor@pup.edu.ph", Role.COUNSELOR, DEFAULT_PASSWORD)
    )

    val settings = AppSettings(timeoutMinutes = 15, maxAttempts = 5, maintenance = false)

    val audit: MutableList<AuditEntry> = mutableListOf()

    private fun stamp(): String =
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())

    fun log(by: String, action: String, detail: String) {
        audit.add(0, AuditEntry(stamp(), by, action, detail))
    }

    private fun actor(): String = Session.account?.email ?: "system"

    // ---- Sign-in ----
    fun findAccount(email: String): StaffAccount? =
        accounts.firstOrNull { it.email.equals(email, ignoreCase = true) }

    fun signIn(email: String, password: String): SignInResult {
        val acc = findAccount(email)
        if (acc == null) return SignInResult.BAD_CREDENTIALS
        if (acc.locked) return SignInResult.LOCKED
        if (!acc.active) return SignInResult.DISABLED
        if (acc.password != password) {
            acc.failedAttempts++
            if (acc.failedAttempts >= settings.maxAttempts) {
                acc.locked = true
                log("system", "Account locked", acc.email)
                return SignInResult.LOCKED
            }
            return SignInResult.BAD_CREDENTIALS
        }
        if (settings.maintenance && acc.role != Role.ADMIN) return SignInResult.MAINTENANCE
        acc.failedAttempts = 0
        Session.account = acc
        log(acc.email, "Sign in", acc.role.name)
        return SignInResult.OK
    }

    fun attemptsLeft(email: String): Int {
        val acc = findAccount(email) ?: return settings.maxAttempts
        return (settings.maxAttempts - acc.failedAttempts).coerceAtLeast(0)
    }

    /** The role a typed email belongs to, used to label the sign-in screen. */
    fun roleOf(email: String): Role? = findAccount(email.trim())?.role

    // ---- Requests ----
    /** The student record linked to the signed-in Student account, if any. */
    fun currentStudent(): Student? =
        students.firstOrNull { it.id == Session.account?.studentId }

    fun advisorySection(): String = Session.account?.section.orEmpty()

    fun advisees(): List<Student> =
        students.filter { advisorySection().isNotEmpty() && it.section.equals(advisorySection(), ignoreCase = true) }

    fun requestsOf(student: Student): List<GuidanceRequest> =
        requests.filter { it.student.id == student.id }

    fun createRequest(
        student: Student, type: String, source: String, modality: String, urgency: Int
    ): GuidanceRequest {
        val r = GuidanceRequest(
            "R${nextRequestNo++}", student, type, source, modality, urgency,
            RequestStatus.NEW, null, null
        )
        requests.add(0, r)
        log(actor(), "Request created", "${r.id} · ${student.name}")
        return r
    }

    fun suggestCounselor(request: GuidanceRequest): Counselor? =
        RotationLogic.propose(rotation, lastAssignedIndex(), request.urgency) { statusOf(it) }

    /** Front desk submits an assignment for the Chief Counselor's approval. */
    fun submitAssignment(request: GuidanceRequest, counselor: Counselor) {
        request.counselor = counselor
        request.status = RequestStatus.FOR_APPROVAL
        request.returnedNote = false
        log(actor(), "Assignment submitted", "${request.id} → ${counselor.name}")
    }

    fun approveAssignment(request: GuidanceRequest) {
        val c = request.counselor ?: return
        request.status = RequestStatus.SCHEDULED
        assignSlot(request, requests.count { it.status == RequestStatus.SCHEDULED })
        if (RotationLogic.usesTurn(request.urgency)) lastAssignedId = c.id
        log(actor(), "Assignment approved", "${request.id} → ${c.name}")
    }

    fun returnAssignment(request: GuidanceRequest) {
        request.status = RequestStatus.NEW
        request.counselor = null
        request.returnedNote = true
        log(actor(), "Assignment returned", request.id)
    }

    /** Gives the request the next free slot (9, 10, 1 and 2 o'clock), counted from tomorrow. */
    private fun assignSlot(r: GuidanceRequest, booked: Int) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1 + booked / 4)
        val hours = listOf(9, 10, 13, 14)
        r.slotHour = hours[booked % 4]
        r.slotMinute = 0
        cal.set(Calendar.HOUR_OF_DAY, r.slotHour)
        cal.set(Calendar.MINUTE, 0)
        r.timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
        r.dateLabel = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
        r.schedule = "${r.dateLabel} · ${r.timeLabel}"
    }

    fun moveToEnd(counselor: Counselor) {
        rotation // refresh the id list
        rotationIds.remove(counselor.id)
        rotationIds.add(counselor.id)
        log(actor(), "Rotation changed", "${counselor.name} moved to end")
    }

    // ---- Referrals ----
    fun addReferral(student: Student, reason: String): Referral {
        val r = Referral("F${101 + referrals.size}", student, reason.trim(), Session.account?.name ?: "Adviser", false)
        referrals.add(0, r)
        log(actor(), "Referral submitted", student.name)
        return r
    }

    fun logReferral(referral: Referral): GuidanceRequest {
        referral.logged = true
        val req = createRequest(referral.student, "Behavioral concern", "Adviser referral", "In-person", 2)
        log(actor(), "Referral logged", "${referral.id} → ${req.id}")
        return req
    }

    // ---- Admin ----
    fun createAccount(
        name: String, email: String, role: Role, password: String,
        studentId: String? = null, section: String? = null
    ): StaffAccount {
        val a = StaffAccount(
            nextAccountId++, name.trim(), email.trim().lowercase(), role, password,
            studentId = if (role == Role.STUDENT) studentId else null,
            section = if (role == Role.ADVISER) section?.trim() else null
        )
        accounts.add(a)
        log(actor(), "Account created", "${a.email} (${role.name})")
        return a
    }

    fun resetPassword(acc: StaffAccount, newPassword: String) {
        acc.password = newPassword
        acc.locked = false
        acc.failedAttempts = 0
        log(actor(), "Password reset", acc.email)
    }

    fun toggleActive(acc: StaffAccount) {
        acc.active = !acc.active
        log(actor(), if (acc.active) "Account enabled" else "Account disabled", acc.email)
    }

    fun saveSettings(timeout: Int, maxAttempts: Int, maintenance: Boolean) {
        settings.timeoutMinutes = timeout
        settings.maxAttempts = maxAttempts
        settings.maintenance = maintenance
        log(actor(), "Settings saved", "timeout=$timeout, maxAttempts=$maxAttempts, maintenance=$maintenance")
    }

    // ---- Notifications (computed from the data above) ----
    fun notificationsFor(role: Role): List<String> {
        val newOnes = requests.filter { it.status == RequestStatus.NEW }
        val pending = requests.filter { it.status == RequestStatus.FOR_APPROVAL }
        return when (role) {
            Role.FRONT_DESK -> newOnes.map { "${it.student.name} needs a counselor (${it.id})." } +
                referrals.filter { !it.logged }.map { "Adviser referral for ${it.student.name} is waiting to be logged." }
            Role.CHIEF -> pending.map { "${it.id} for ${it.student.name} awaits your approval." }
            Role.ADVISER -> referrals.filter { r -> advisees().any { it.id == r.student.id } }.map { "Referral for ${it.student.name}: ${if (it.logged) "logged" else "pending"}." }
            Role.STUDENT -> (currentStudent()?.let { requestsOf(it) } ?: emptyList()).map { "${it.id}: ${it.type} – ${it.status.name.lowercase().replace('_', ' ')}." }
            Role.ADMIN -> accounts.filter { it.locked }.map { "${it.email} is locked." } +
                audit.take(2).map { "${it.action}: ${it.detail}" }
            Role.COUNSELOR -> MockRepository.notifications
        }
    }
}
