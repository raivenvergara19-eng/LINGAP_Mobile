package ph.edu.pup.lingap.staff

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Welcome screen. Tap "Sign in" or swipe up to continue to the login screen. */
class SplashActivity : AppCompatActivity() {

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val root = findViewById<LinearLayout>(R.id.splashRoot)
        val signInRow = findViewById<LinearLayout>(R.id.signInRow)

        // Tap on "Sign in >"
        signInRow.setOnClickListener { openLogin() }

        // Swipe up anywhere on the screen
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (velocityY < -SWIPE_VELOCITY) {
                    openLogin()
                    return true
                }
                return false
            }
        })
        root.setOnTouchListener { _, event -> detector.onTouchEvent(event) }
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    companion object {
        private const val SWIPE_VELOCITY = 800f
    }
}
