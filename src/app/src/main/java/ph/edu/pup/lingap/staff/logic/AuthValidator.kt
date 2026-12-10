package ph.edu.pup.lingap.staff.logic

import android.util.Patterns
import androidx.annotation.StringRes
import ph.edu.pup.lingap.staff.R

object AuthValidator {

    private const val STAFF_DOMAIN = "@pup.edu.ph"
    private const val MIN_PASSWORD_LENGTH = 8

    @StringRes
    fun validate(email: String, password: String): Int? {
        return when {
            email.isEmpty() -> R.string.err_email_empty
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> R.string.err_email_invalid
            !email.lowercase().endsWith(STAFF_DOMAIN) -> R.string.err_email_domain
            password.isEmpty() -> R.string.err_password_empty
            password.length < MIN_PASSWORD_LENGTH -> R.string.err_password_short
            else -> null
        }
    }
}
