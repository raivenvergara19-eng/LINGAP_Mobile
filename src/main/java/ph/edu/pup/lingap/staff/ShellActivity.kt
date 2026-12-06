package ph.edu.pup.lingap.staff

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ph.edu.pup.lingap.staff.data.MockRepository
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.data.Session
import ph.edu.pup.lingap.staff.logic.AnnouncementLogic
import ph.edu.pup.lingap.staff.logic.ScheduleLogic
import ph.edu.pup.lingap.staff.model.Announcement
import ph.edu.pup.lingap.staff.model.Badge
import ph.edu.pup.lingap.staff.model.Role
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** One input of a [showForm] dialog. */
class Field(
    val key: String,
    @StringRes val labelRes: Int,
    val kind: Kind,
    val options: List<String> = emptyList(),
    @StringRes val hintRes: Int = 0,
    val prefill: String = ""
) {
    enum class Kind { TEXT, MULTILINE, NUMBER, PASSWORD, CHOICE, CHECK }
}

/** What the person entered in a [showForm] dialog. */
class FormResult(
    private val texts: Map<String, String>,
    private val indexes: Map<String, Int>,
    private val checks: Map<String, Boolean>
) {
    fun text(key: String): String = texts[key] ?: ""
    fun index(key: String): Int = indexes[key] ?: -1
    fun checked(key: String): Boolean = checks[key] ?: false
}

/** One bottom-navigation tab. [render] fills the scroll area when the tab is shown. */
class Tab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    val render: (LinearLayout) -> Unit
)

/**
 * Shared screen for every role except the Counselor: Figma-style header, a scrolling
 * content area and the bottom tab bar. Each role only declares its tabs.
 */
abstract class ShellActivity : AppCompatActivity() {

    protected abstract val role: Role
    protected abstract fun buildTabs(): List<Tab>

    private lateinit var tvHeaderSubtitle: TextView
    private lateinit var tvHeaderTitle: TextView
    private lateinit var paneScroll: ScrollView
    private lateinit var paneContent: LinearLayout
    private lateinit var tabBar: LinearLayout

    private var tabs: List<Tab> = emptyList()
    private var tabViews: List<View> = emptyList()
    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Session.account == null) {
            goToLogin()
            return
        }
        setContentView(R.layout.activity_shell)

        tvHeaderSubtitle = findViewById(R.id.tvHeaderSubtitle)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        paneScroll = findViewById(R.id.paneScroll)
        paneContent = findViewById(R.id.paneContent)
        tabBar = findViewById(R.id.tabBar)

        val tvAvatar = findViewById<TextView>(R.id.tvAvatar)
        tvAvatar.text = initials(Session.account?.name.orEmpty())
        tvAvatar.setOnClickListener { showAccountMenu(it) }
        findViewById<ImageView>(R.id.ivBell).setOnClickListener { showNotificationsDialog() }

        tabs = buildTabs()
        tabViews = tabs.mapIndexed { index, tab ->
            val v = layoutInflater.inflate(R.layout.item_tab, tabBar, false)
            v.findViewById<ImageView>(R.id.tabIcon).setImageResource(tab.iconRes)
            v.findViewById<TextView>(R.id.tabLabel).setText(tab.labelRes)
            v.setOnClickListener { showTab(index) }
            tabBar.addView(v)
            v
        }
        showTab(0)
    }

    // ------------------------------------------------------------------ tabs

    protected fun showTab(index: Int) {
        currentTab = index
        tabViews.forEachIndexed { i, v ->
            val selected = i == index
            val color = ContextCompat.getColor(this, if (selected) R.color.maroon else R.color.tab_inactive)
            val label = v.findViewById<TextView>(R.id.tabLabel)
            v.findViewById<ImageView>(R.id.tabIcon).imageTintList = ColorStateList.valueOf(color)
            label.setTextColor(color)
            label.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            v.findViewById<View>(R.id.tabIndicator).visibility = if (selected) View.VISIBLE else View.INVISIBLE
        }
        if (index == 0) {
            tvHeaderSubtitle.text = getString(
                R.string.greeting_fmt,
                getString(greetingPart()),
                getString(role.labelRes)
            )
        } else {
            tvHeaderSubtitle.text = SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(Date())
        }
        tvHeaderTitle.setText(tabs[index].titleRes)
        refresh()
        paneScroll.scrollTo(0, 0)
    }

    /** Re-draws the current tab after the data changed. */
    protected fun refresh() {
        paneContent.removeAllViews()
        tabs[currentTab].render(paneContent)
    }

    private fun greetingPart(): Int {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> R.string.part_morning
            hour < 18 -> R.string.part_afternoon
            else -> R.string.part_evening
        }
    }

    private fun initials(name: String): String =
        name.split(" ").filter { it.isNotBlank() && it.first().isLetter() && !it.endsWith(".") }
            .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "U" }

    // ------------------------------------------------------------------ view builders

    protected fun addSection(parent: ViewGroup, @StringRes text: Int) {
        val v = layoutInflater.inflate(R.layout.item_section, parent, false) as TextView
        v.setText(text)
        parent.addView(v)
    }

    protected fun addNote(parent: ViewGroup, text: String) {
        val v = layoutInflater.inflate(R.layout.item_note, parent, false) as TextView
        v.text = text
        parent.addView(v)
    }

    protected fun addButton(parent: ViewGroup, @StringRes text: Int, onClick: () -> Unit) {
        val b = layoutInflater.inflate(R.layout.item_button, parent, false) as MaterialButton
        b.setText(text)
        b.setOnClickListener { onClick() }
        parent.addView(b)
    }

    /** A row of stat tiles: (icon, number, label). */
    protected fun addStats(parent: ViewGroup, stats: List<Triple<Int, String, Int>>) {
        val row = layoutInflater.inflate(R.layout.item_stat_row, parent, false) as LinearLayout
        stats.forEach { (icon, number, label) ->
            val t = layoutInflater.inflate(R.layout.item_stat, row, false)
            t.findViewById<ImageView>(R.id.ivStatIcon).setImageResource(icon)
            t.findViewById<TextView>(R.id.tvStatNumber).text = number
            t.findViewById<TextView>(R.id.tvStatLabel).setText(label)
            row.addView(t)
        }
        parent.addView(row)
    }

    protected fun addInfo(parent: ViewGroup, @StringRes label: Int, value: String) {
        val v = layoutInflater.inflate(R.layout.item_info, parent, false)
        v.findViewById<TextView>(R.id.tvInfoLabel).setText(label)
        v.findViewById<TextView>(R.id.tvInfoValue).text = value
        parent.addView(v)
    }

    /** A tappable card row with an optional coloured chip. */
    protected fun addRow(
        parent: ViewGroup,
        title: String,
        subtitle: String,
        chipText: String? = null,
        badge: Badge = Badge.GREY,
        onClick: (() -> Unit)? = null
    ) {
        val v = layoutInflater.inflate(R.layout.item_row, parent, false)
        v.findViewById<TextView>(R.id.tvRowTitle).text = title
        v.findViewById<TextView>(R.id.tvRowSub).text = subtitle
        val chip = v.findViewById<TextView>(R.id.tvRowChip)
        if (chipText == null) {
            chip.visibility = View.GONE
        } else {
            chip.text = chipText
            chip.setBackgroundResource(badge.bgRes)
            chip.setTextColor(ContextCompat.getColor(this, badge.textRes))
        }
        val chevron = v.findViewById<View>(R.id.ivRowChevron)
        if (onClick == null) {
            chevron.visibility = View.GONE
        } else {
            v.isClickable = true
            v.isFocusable = true
            v.foreground = ContextCompat.getDrawable(this, resolveSelectable())
            v.setOnClickListener { onClick() }
        }
        parent.addView(v)
    }

    private fun resolveSelectable(): Int {
        val out = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)
        return out.resourceId
    }

    // ------------------------------------------------------------------ shared Updates tab

    /** Announcements list; [canCreate] adds the Create announcement button. */
    protected fun renderUpdates(parent: LinearLayout, canCreate: Boolean) {
        if (canCreate) addButton(parent, R.string.create_announcement) { showCreateAnnouncement() }
        if (MockRepository.announcements.isEmpty()) {
            addNote(parent, getString(R.string.empty_announcements))
        }
        MockRepository.announcements.forEach { a ->
            val whenLabel = if (a.isToday) getString(R.string.published_today) else a.publishedLabel
            addRow(parent, a.title, getString(R.string.published_fmt, whenLabel, a.audience), null, Badge.GREY) {
                showAnnouncement(a)
            }
        }
    }

    private fun showAnnouncement(a: Announcement) {
        val view = layoutInflater.inflate(R.layout.dialog_announcement_detail, null)
        val whenLabel = if (a.isToday) getString(R.string.published_today) else a.publishedLabel
        view.findViewById<TextView>(R.id.tvAnnDetailTitle).text = a.title
        view.findViewById<TextView>(R.id.tvAnnDetailMeta).text =
            getString(R.string.published_fmt, whenLabel, a.audience)
        view.findViewById<TextView>(R.id.tvAnnDetailMessage).text = a.message
        val dialog = showCustomDialog(view)
        view.findViewById<MaterialButton>(R.id.btnAnnDetailClose).setOnClickListener { dialog.dismiss() }
    }

    private fun showCreateAnnouncement() {
        val audiences = resources.getStringArray(R.array.audience_options).toList()
        showForm(
            R.string.create_title,
            listOf(
                Field("title", R.string.field_title, Field.Kind.TEXT, hintRes = R.string.hint_title),
                Field("message", R.string.field_message, Field.Kind.MULTILINE, hintRes = R.string.hint_message),
                Field("audience", R.string.field_audience, Field.Kind.CHOICE, audiences)
            ),
            R.string.publish
        ) { f ->
            val problem = AnnouncementLogic.validate(f.text("title"), f.text("message"))
            if (problem != null) {
                getString(problem)
            } else {
                MockRepository.addAnnouncement(f.text("title").trim(), f.text("message").trim(), audiences[f.index("audience")])
                toast(R.string.toast_published)
                refresh()
                null
            }
        }
    }

    // ------------------------------------------------------------------ dialogs

    protected fun toast(@StringRes res: Int) = Toast.makeText(this, res, Toast.LENGTH_SHORT).show()

    protected fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    protected fun showCustomDialog(view: View): AlertDialog {
        val dialog = AlertDialog.Builder(this).setView(view).create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        return dialog
    }

    /**
     * Generic form dialog. [onSubmit] returns an error message to keep the dialog open,
     * or null when the input was accepted (the dialog then closes).
     */
    protected fun showForm(
        @StringRes title: Int,
        fields: List<Field>,
        @StringRes submit: Int,
        @StringRes intro: Int = 0,
        onSubmit: (FormResult) -> String?
    ) {
        val view = layoutInflater.inflate(R.layout.dialog_form, null)
        view.findViewById<TextView>(R.id.tvFormTitle).setText(title)
        if (intro != 0) {
            val tvIntro = view.findViewById<TextView>(R.id.tvFormIntro)
            tvIntro.setText(intro)
            tvIntro.visibility = View.VISIBLE
        }
        val holder = view.findViewById<LinearLayout>(R.id.formFields)
        val edits = mutableMapOf<String, EditText>()
        val spinners = mutableMapOf<String, Spinner>()
        val checks = mutableMapOf<String, CheckBox>()

        for (f in fields) {
            when (f.kind) {
                Field.Kind.CHOICE -> {
                    val row = layoutInflater.inflate(R.layout.field_spinner, holder, false)
                    row.findViewById<TextView>(R.id.fieldLabel).setText(f.labelRes)
                    val sp = row.findViewById<Spinner>(R.id.fieldSpinner)
                    val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, f.options)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    sp.adapter = adapter
                    val pre = f.options.indexOf(f.prefill)
                    if (pre >= 0) sp.setSelection(pre)
                    spinners[f.key] = sp
                    holder.addView(row)
                }
                Field.Kind.CHECK -> {
                    val cb = layoutInflater.inflate(R.layout.field_check, holder, false) as CheckBox
                    cb.setText(f.labelRes)
                    checks[f.key] = cb
                    holder.addView(cb)
                }
                else -> {
                    val row = layoutInflater.inflate(R.layout.field_edittext, holder, false)
                    row.findViewById<TextView>(R.id.fieldLabel).setText(f.labelRes)
                    val et = row.findViewById<EditText>(R.id.fieldInput)
                    if (f.hintRes != 0) et.setHint(f.hintRes)
                    et.setText(f.prefill)
                    when (f.kind) {
                        Field.Kind.MULTILINE -> {
                            et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                            et.minLines = 3
                            et.gravity = android.view.Gravity.TOP or android.view.Gravity.START
                        }
                        Field.Kind.NUMBER -> et.inputType = InputType.TYPE_CLASS_NUMBER
                        Field.Kind.PASSWORD -> et.inputType = InputType.TYPE_CLASS_TEXT
                        else -> et.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                    }
                    edits[f.key] = et
                    holder.addView(row)
                }
            }
        }

        val tvError = view.findViewById<TextView>(R.id.tvFormError)
        val btnSubmit = view.findViewById<MaterialButton>(R.id.btnFormSubmit)
        btnSubmit.setText(submit)
        val dialog = showCustomDialog(view)
        view.findViewById<MaterialButton>(R.id.btnFormCancel).setOnClickListener { dialog.dismiss() }
        btnSubmit.setOnClickListener {
            val result = FormResult(
                edits.mapValues { it.value.text.toString() },
                spinners.mapValues { it.value.selectedItemPosition },
                checks.mapValues { it.value.isChecked }
            )
            val error = onSubmit(result)
            if (error == null) {
                dialog.dismiss()
            } else {
                tvError.text = error
                tvError.visibility = View.VISIBLE
            }
        }
    }

    /** Title + detail lines + up to two action buttons. */
    protected fun showActions(
        title: String,
        lines: List<String>,
        @StringRes primary: Int,
        onPrimary: () -> Unit,
        @StringRes secondary: Int = 0,
        onSecondary: () -> Unit = {}
    ) {
        val b = MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(lines.joinToString("\n"))
            .setNegativeButton(R.string.close, null)
            .setPositiveButton(primary) { _, _ -> onPrimary() }
        if (secondary != 0) b.setNeutralButton(secondary) { _, _ -> onSecondary() }
        b.show()
    }

    protected fun showMessage(title: String, lines: List<String>) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(lines.joinToString("\n"))
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun showNotificationsDialog() {
        val items = RoleRepository.notificationsFor(role)
        val b = MaterialAlertDialogBuilder(this).setTitle(R.string.notifications_title)
        if (items.isEmpty()) b.setMessage(R.string.no_notifications)
        else b.setItems(items.toTypedArray(), null)
        b.setPositiveButton(R.string.close, null).show()
    }

    // ------------------------------------------------------------------ account menu

    private fun showAccountMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.menu_account, popup.menu)
        popup.setOnMenuItemClickListener {
            if (it.itemId == R.id.menu_sign_out) confirmSignOut()
            true
        }
        popup.show()
    }

    private fun confirmSignOut() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.signout_title)
            .setMessage(R.string.signout_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.menu_sign_out) { _, _ ->
                Session.clear()
                goToLogin()
            }
            .show()
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
