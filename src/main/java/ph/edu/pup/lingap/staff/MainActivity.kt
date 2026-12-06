package ph.edu.pup.lingap.staff

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ph.edu.pup.lingap.staff.data.MockRepository
import ph.edu.pup.lingap.staff.logic.AnnouncementLogic
import ph.edu.pup.lingap.staff.logic.ScheduleLogic
import ph.edu.pup.lingap.staff.model.Announcement
import ph.edu.pup.lingap.staff.model.Appointment
import ph.edu.pup.lingap.staff.model.CounselorStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Main screen with four tabs: Overview, Schedule, Availability, Updates.
 * Each tab is a section of the same XML layout; only one is visible at a time.
 *
 * Feature 2 - Set availability: INPUT = status button tap, PROCESS = update the status,
 *             OUTPUT = "Current status" text + highlighted button.
 * Feature 3 - Create announcement: INPUT = title, message, audience, PROCESS = validate and
 *             add to the list, OUTPUT = new item in Updates and the Overview counter.
 */
class MainActivity : AppCompatActivity() {

    // Header
    private lateinit var tvAvatar: TextView
    private lateinit var ivBell: ImageView
    private lateinit var tvHeaderSubtitle: TextView
    private lateinit var tvHeaderTitle: TextView

    // Tabs
    private lateinit var panes: List<View>
    private lateinit var tabItems: List<LinearLayout>
    private lateinit var tabIcons: List<ImageView>
    private lateinit var tabLabels: List<TextView>
    private lateinit var tabIndicators: List<View>

    // Overview
    private lateinit var tvSessionsToday: TextView
    private lateinit var tvFirstAppointment: TextView
    private lateinit var tvDateDay: TextView
    private lateinit var tvDateMonth: TextView
    private lateinit var tvStatToday: TextView
    private lateinit var tvStatPending: TextView
    private lateinit var tvStatWeek: TextView
    private lateinit var tvStatUpdates: TextView
    private lateinit var tvSeeAll: TextView
    private lateinit var overviewAppointments: LinearLayout
    private lateinit var tvOverviewEmpty: TextView

    // Schedule
    private lateinit var tvScheduleDate: TextView
    private lateinit var scheduleList: LinearLayout
    private lateinit var tvScheduleEmpty: TextView

    // Availability
    private lateinit var tvCurrentStatus: TextView
    private lateinit var statusButtons: Map<CounselorStatus, MaterialButton>

    // Updates
    private lateinit var btnCreateAnnouncement: MaterialButton
    private lateinit var announcementList: LinearLayout
    private lateinit var tvAnnouncementEmpty: TextView

    private var currentTab = TAB_OVERVIEW

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setUpHeader()
        setUpTabs()
        setUpAvailabilityButtons()
        btnCreateAnnouncement.setOnClickListener { showCreateAnnouncementDialog() }

        renderOverview()
        renderSchedule()
        renderAvailability()
        renderAnnouncements()
        showTab(savedInstanceState?.getInt(KEY_TAB) ?: TAB_OVERVIEW)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, currentTab)
    }

    // ------------------------------------------------------------------ setup

    private fun bindViews() {
        tvAvatar = findViewById(R.id.tvAvatar)
        ivBell = findViewById(R.id.ivBell)
        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)

        panes = listOf<View>(
            findViewById(R.id.paneOverview),
            findViewById(R.id.paneSchedule),
            findViewById(R.id.paneAvailability),
            findViewById(R.id.paneUpdates)
        )
        tabItems = listOf(
            findViewById<LinearLayout>(R.id.tabOverview),
            findViewById<LinearLayout>(R.id.tabSchedule),
            findViewById<LinearLayout>(R.id.tabAvailability),
            findViewById<LinearLayout>(R.id.tabUpdates)
        )
        tabIcons = listOf(
            findViewById<ImageView>(R.id.tabIcon0),
            findViewById<ImageView>(R.id.tabIcon1),
            findViewById<ImageView>(R.id.tabIcon2),
            findViewById<ImageView>(R.id.tabIcon3)
        )
        tabLabels = listOf(
            findViewById<TextView>(R.id.tabLabel0),
            findViewById<TextView>(R.id.tabLabel1),
            findViewById<TextView>(R.id.tabLabel2),
            findViewById<TextView>(R.id.tabLabel3)
        )
        tabIndicators = listOf<View>(
            findViewById(R.id.tabIndicator0),
            findViewById(R.id.tabIndicator1),
            findViewById(R.id.tabIndicator2),
            findViewById(R.id.tabIndicator3)
        )

        tvSessionsToday = findViewById(R.id.tvSessionsToday)
        tvFirstAppointment = findViewById(R.id.tvFirstAppointment)
        tvDateDay = findViewById(R.id.tvDateDay)
        tvDateMonth = findViewById(R.id.tvDateMonth)
        tvStatToday = findViewById(R.id.tvStatToday)
        tvStatPending = findViewById(R.id.tvStatPending)
        tvStatWeek = findViewById(R.id.tvStatWeek)
        tvStatUpdates = findViewById(R.id.tvStatUpdates)
        tvSeeAll = findViewById(R.id.tvSeeAll)
        overviewAppointments = findViewById(R.id.overviewAppointments)
        tvOverviewEmpty = findViewById(R.id.tvOverviewEmpty)

        tvScheduleDate = findViewById(R.id.tvScheduleDate)
        scheduleList = findViewById(R.id.scheduleList)
        tvScheduleEmpty = findViewById(R.id.tvScheduleEmpty)

        tvCurrentStatus = findViewById(R.id.tvCurrentStatus)
        statusButtons = mapOf(
            CounselorStatus.AVAILABLE to findViewById<MaterialButton>(R.id.btnStatusAvailable),
            CounselorStatus.IN_SESSION to findViewById<MaterialButton>(R.id.btnStatusInSession),
            CounselorStatus.ON_OFFICIAL_BUSINESS to
                findViewById<MaterialButton>(R.id.btnStatusOfficialBusiness),
            CounselorStatus.ON_LEAVE to findViewById<MaterialButton>(R.id.btnStatusOnLeave)
        )

        btnCreateAnnouncement = findViewById(R.id.btnCreateAnnouncement)
        announcementList = findViewById(R.id.announcementList)
        tvAnnouncementEmpty = findViewById(R.id.tvAnnouncementEmpty)
    }

    private fun setUpHeader() {
        tvAvatar.text = MockRepository.counselorInitials()
        ivBell.setOnClickListener { showNotificationsDialog() }
        tvAvatar.setOnClickListener { showAccountMenu() }
    }

    private fun setUpTabs() {
        for (index in tabItems.indices) {
            tabItems[index].setOnClickListener { showTab(index) }
        }
        tvSeeAll.setOnClickListener { showTab(TAB_SCHEDULE) }
    }

    private fun setUpAvailabilityButtons() {
        for ((status, button) in statusButtons) {
            button.setOnClickListener {
                // INPUT: which status button was tapped; PROCESS: update the status
                MockRepository.currentStatus = status
                // OUTPUT: refresh the status text and highlighted button
                renderAvailability()
                Toast.makeText(
                    this,
                    getString(R.string.toast_status_fmt, getString(status.labelRes)),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ------------------------------------------------------------------ tabs

    private fun showTab(index: Int) {
        currentTab = index
        for (i in panes.indices) {
            val selected = i == index
            val color = ContextCompat.getColor(
                this,
                if (selected) R.color.maroon else R.color.tab_inactive
            )
            panes[i].visibility = if (selected) View.VISIBLE else View.GONE
            tabIcons[i].imageTintList = ColorStateList.valueOf(color)
            tabLabels[i].setTextColor(color)
            tabLabels[i].setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            tabIndicators[i].visibility = if (selected) View.VISIBLE else View.INVISIBLE
        }
        updateHeader(index)
    }

    private fun updateHeader(index: Int) {
        if (index == TAB_OVERVIEW) {
            val now = Date()
            tvHeaderSubtitle.text = SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(now)
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            tvHeaderTitle.setText(ScheduleLogic.greetingFor(hour))
        } else {
            tvHeaderSubtitle.setText(R.string.header_portal)
            tvHeaderTitle.setText(
                when (index) {
                    TAB_SCHEDULE -> R.string.title_schedule
                    TAB_AVAILABILITY -> R.string.title_availability
                    else -> R.string.title_updates
                }
            )
        }
    }

    // ------------------------------------------------------------------ rendering

    private fun renderOverview() {
        val today = MockRepository.appointments
        val now = Date()

        tvSessionsToday.text =
            resources.getQuantityString(R.plurals.sessions_today, today.size, today.size)
        val first = ScheduleLogic.firstAppointment(today)
        tvFirstAppointment.text = if (first == null) {
            getString(R.string.no_appointments_today)
        } else {
            getString(R.string.first_appointment_fmt, first.timeLabel)
        }
        tvDateDay.text = SimpleDateFormat("dd", Locale.ENGLISH).format(now)
        tvDateMonth.text = SimpleDateFormat("MMM", Locale.ENGLISH).format(now)
            .uppercase(Locale.ENGLISH)

        tvStatToday.text = today.size.toString()
        tvStatPending.text = ScheduleLogic.countPending(today).toString()
        tvStatWeek.text = today.size.toString()
        tvStatUpdates.text =
            AnnouncementLogic.countPublishedToday(MockRepository.announcements).toString()

        fillAppointments(
            overviewAppointments,
            tvOverviewEmpty,
            ScheduleLogic.sortedByTime(today).take(OVERVIEW_PREVIEW_COUNT)
        )
    }

    private fun renderSchedule() {
        val now = Date()
        tvScheduleDate.text = getString(
            R.string.schedule_today_fmt,
            SimpleDateFormat("MMMM d", Locale.ENGLISH).format(now).uppercase(Locale.ENGLISH)
        )
        fillAppointments(
            scheduleList,
            tvScheduleEmpty,
            ScheduleLogic.sortedByTime(MockRepository.appointments)
        )
    }

    /** Builds one card per appointment and adds it to [container]. */
    private fun fillAppointments(
        container: LinearLayout,
        emptyView: TextView,
        list: List<Appointment>
    ) {
        container.removeAllViews()
        emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        for (appointment in list) {
            val card = layoutInflater.inflate(R.layout.item_appointment, container, false)
            card.findViewById<TextView>(R.id.tvApptTime).text = appointment.timeLabel
            card.findViewById<TextView>(R.id.tvApptStudent).text = appointment.studentName
            card.findViewById<TextView>(R.id.tvApptNumber).text = appointment.studentNumber
            card.findViewById<TextView>(R.id.tvApptConcern).text = appointment.concern
            card.findViewById<TextView>(R.id.tvApptModality).text = appointment.modality
            val chip = card.findViewById<TextView>(R.id.tvApptStatus)
            applyStatusChip(chip, appointment)
            card.setOnClickListener { showAppointmentDialog(appointment) }
            container.addView(card)
        }
    }

    private fun applyStatusChip(chip: TextView, appointment: Appointment) {
        chip.setText(appointment.status.labelRes)
        chip.setBackgroundResource(appointment.status.chipRes)
        chip.setTextColor(ContextCompat.getColor(this, appointment.status.textColorRes))
    }

    private fun renderAvailability() {
        val current = MockRepository.currentStatus
        tvCurrentStatus.setText(current.labelRes)
        val maroon = ContextCompat.getColor(this, R.color.maroon)
        val white = ContextCompat.getColor(this, R.color.white)
        for ((status, button) in statusButtons) {
            val selected = status == current
            button.backgroundTintList = ColorStateList.valueOf(if (selected) maroon else white)
            button.setTextColor(if (selected) white else maroon)
        }
    }

    private fun renderAnnouncements() {
        announcementList.removeAllViews()
        val list = MockRepository.announcements
        tvAnnouncementEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        for (announcement in list) {
            val card = layoutInflater.inflate(R.layout.item_announcement, announcementList, false)
            card.findViewById<TextView>(R.id.tvAnnTitle).text = announcement.title
            card.findViewById<TextView>(R.id.tvAnnMeta).text = publishedText(announcement)
            card.setOnClickListener { showAnnouncementDialog(announcement) }
            announcementList.addView(card)
        }
    }

    private fun publishedText(announcement: Announcement): String {
        val whenLabel = if (announcement.isToday) {
            getString(R.string.published_today)
        } else {
            announcement.publishedLabel
        }
        return getString(R.string.published_fmt, whenLabel, announcement.audience)
    }

    // ------------------------------------------------------------------ dialogs

    /** Shows a custom XML layout in a dialog with a transparent window (the layout draws the card). */
    private fun showCustomDialog(view: View): AlertDialog {
        val dialog = AlertDialog.Builder(this).setView(view).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        return dialog
    }

    private fun showAppointmentDialog(appointment: Appointment) {
        val view = layoutInflater.inflate(R.layout.dialog_appointment_detail, null)
        view.findViewById<TextView>(R.id.tvDetailStudent).text = appointment.studentName
        view.findViewById<TextView>(R.id.tvDetailNumber).text = appointment.studentNumber
        view.findViewById<TextView>(R.id.tvDetailTime).text = getString(
            R.string.detail_time_fmt,
            appointment.timeLabel,
            appointment.dateLabel
        )
        view.findViewById<TextView>(R.id.tvDetailConcern).text = appointment.concern
        view.findViewById<TextView>(R.id.tvDetailModality).text = appointment.modality
        applyStatusChip(view.findViewById(R.id.tvDetailStatus), appointment)

        val dialog = showCustomDialog(view)
        view.findViewById<MaterialButton>(R.id.btnDetailClose).setOnClickListener {
            dialog.dismiss()
        }
    }

    private fun showAnnouncementDialog(announcement: Announcement) {
        val view = layoutInflater.inflate(R.layout.dialog_announcement_detail, null)
        view.findViewById<TextView>(R.id.tvAnnDetailTitle).text = announcement.title
        view.findViewById<TextView>(R.id.tvAnnDetailMeta).text = publishedText(announcement)
        view.findViewById<TextView>(R.id.tvAnnDetailMessage).text = announcement.message

        val dialog = showCustomDialog(view)
        view.findViewById<MaterialButton>(R.id.btnAnnDetailClose).setOnClickListener {
            dialog.dismiss()
        }
    }

    private fun showCreateAnnouncementDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_create_announcement, null)
        val etTitle = view.findViewById<EditText>(R.id.etAnnTitle)
        val etMessage = view.findViewById<EditText>(R.id.etAnnMessage)
        val spAudience = view.findViewById<Spinner>(R.id.spAnnAudience)
        val tvError = view.findViewById<TextView>(R.id.tvAnnError)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnAnnCancel)
        val btnPublish = view.findViewById<MaterialButton>(R.id.btnAnnPublish)

        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.audience_options,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAudience.adapter = adapter

        val dialog = showCustomDialog(view)
        btnCancel.setOnClickListener { dialog.dismiss() }
        btnPublish.setOnClickListener {
            // INPUT
            val title = etTitle.text.toString().trim()
            val message = etMessage.text.toString().trim()
            val audience = spAudience.selectedItem.toString()

            // PROCESS
            val problem = AnnouncementLogic.validate(title, message)
            if (problem != null) {
                tvError.setText(problem)
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            MockRepository.addAnnouncement(title, message, audience)

            // OUTPUT
            dialog.dismiss()
            renderAnnouncements()
            renderOverview()
            Toast.makeText(this, R.string.toast_published, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showNotificationsDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.notifications_title)
            .setItems(MockRepository.notifications.toTypedArray(), null)
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun showAccountMenu() {
        val menu = PopupMenu(this, tvAvatar)
        menu.menuInflater.inflate(R.menu.menu_account, menu.menu)
        menu.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.menu_sign_out) {
                confirmSignOut()
                true
            } else {
                false
            }
        }
        menu.show()
    }

    private fun confirmSignOut() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.signout_title)
            .setMessage(R.string.signout_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.menu_sign_out) { _, _ -> signOut() }
            .show()
    }

    private fun signOut() {
        ph.edu.pup.lingap.staff.data.Session.clear()
        val intent = Intent(this, LoginActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
    }

    companion object {
        private const val KEY_TAB = "current_tab"
        private const val TAB_OVERVIEW = 0
        private const val TAB_SCHEDULE = 1
        private const val TAB_AVAILABILITY = 2
        private const val OVERVIEW_PREVIEW_COUNT = 2
    }
}
