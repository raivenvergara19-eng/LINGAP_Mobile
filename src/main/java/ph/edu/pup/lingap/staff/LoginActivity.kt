package ph.edu.pup.lingap.staff

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import ph.edu.pup.lingap.staff.data.RoleRepository
import ph.edu.pup.lingap.staff.data.Session
import ph.edu.pup.lingap.staff.model.Role
import ph.edu.pup.lingap.staff.model.SignInResult
import ph.edu.pup.lingap.staff.logic.AuthValidator

/**
 * Feature 1 - Staff sign-in.
 * INPUT: staff email + password. PROCESS: AuthValidator + mock account check.
 * OUTPUT: error message, or the main screen.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var ivTogglePassword: ImageView
    private lateinit var tvLoginError: TextView
    private lateinit var btnLogin: MaterialButton

    private var passwordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)
        tvLoginError = findViewById(R.id.tvLoginError)
        btnLogin = findViewById(R.id.btnLogin)

        // The role label under the logo follows the typed email
        val tvLoginRole = findViewById<TextView>(R.id.tvLoginRole)
        etEmail.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val role = RoleRepository.roleOf(s?.toString().orEmpty())
                tvLoginRole.setText(role?.labelRes ?: R.string.login_role_default)
            }
        })

        ivTogglePassword.setOnClickListener { togglePasswordVisibility() }
        btnLogin.setOnClickListener { attemptLogin() }

        // "Done" on the keyboard submits the form
        etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }
    }

    private fun togglePasswordVisibility() {
        passwordVisible = !passwordVisible
        if (passwordVisible) {
            etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
            ivTogglePassword.setImageResource(R.drawable.ic_eye_off)
        } else {
            etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            ivTogglePassword.setImageResource(R.drawable.ic_eye)
        }
        etPassword.setSelection(etPassword.text.length)
    }

    private fun attemptLogin() {
        // INPUT
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        // PROCESS
        val problem = AuthValidator.validate(email, password)
        if (problem != null) {
            showError(getString(problem))
            return
        }
        when (RoleRepository.signIn(email, password)) {
            SignInResult.LOCKED -> { showError(getString(R.string.err_locked_fmt, RoleRepository.settings.maxAttempts)); return }
            SignInResult.DISABLED -> { showError(getString(R.string.err_disabled)); return }
            SignInResult.MAINTENANCE -> { showError(getString(R.string.err_maintenance)); return }
            SignInResult.BAD_CREDENTIALS -> {
                showError(getString(R.string.err_credentials, RoleRepository.attemptsLeft(email)))
                return
            }
            SignInResult.OK -> Unit
        }

        // OUTPUT
        tvLoginError.visibility = View.GONE
        val target = when (Session.account?.role) {
            Role.ADMIN -> AdminActivity::class.java
            Role.FRONT_DESK -> FrontDeskActivity::class.java
            Role.CHIEF -> ChiefActivity::class.java
            Role.ADVISER -> AdviserActivity::class.java
            Role.STUDENT -> StudentActivity::class.java
            else -> MainActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }

    private fun showError(message: String) {
        tvLoginError.text = message
        tvLoginError.visibility = View.VISIBLE
    }
}
