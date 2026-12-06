package ph.edu.pup.lingap.staff.logic

import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R
import ph.edu.pup.lingap.staff.model.Announcement

/** PROCESS step of the Create announcement feature. */
object AnnouncementLogic {

    private const val MIN_TITLE_LENGTH = 3
    private const val MIN_MESSAGE_LENGTH = 10

    /** Returns the string resource of the first problem found, or null when the input is valid. */
    @StringRes
    fun validate(title: String, message: String): Int? {
        return when {
            title.trim().length < MIN_TITLE_LENGTH -> R.string.err_ann_title
            message.trim().length < MIN_MESSAGE_LENGTH -> R.string.err_ann_message
            else -> null
        }
    }

    fun countPublishedToday(list: List<Announcement>): Int = list.count { it.isToday }
}
