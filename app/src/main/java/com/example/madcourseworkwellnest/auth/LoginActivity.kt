package com.example.madcourseworkwellnest.auth

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.HomeContainerActivity // Import HomeContainerActivity
import com.example.madcourseworkwellnest.utils.SessionManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider

class LoginActivity : AppCompatActivity() {

    private lateinit var screenTitle: TextView
    private lateinit var backArrowButton: ImageButton // Note: backArrowButton might not be present in activity_login.xml if it's not using a top bar include. If it causes an issue, you might need to remove this line or add a back arrow to your login layout.

    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText // Corrected: Removed duplicate 'var'
    private lateinit var forgotPasswordText: TextView
    private lateinit var rememberMeCheckbox: CheckBox
    private lateinit var loginButton: MaterialButton
    private lateinit var googleLoginButton: MaterialButton
    private lateinit var signUpLinkText: TextView

    // Firebase instances
    private lateinit var auth: FirebaseAuth

    // Google Sign-In objects
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>

    // Session Manager
    private lateinit var sessionManager: SessionManager

    // Define a TAG for logging
    private val TAG = "LoginActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login) // Assuming this is your login layout

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()
        // Initialize Session Manager
        sessionManager = SessionManager(applicationContext)

        // --- Google Sign-In Configuration ---
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    val account = task.getResult(ApiException::class.java)
                    Log.d(TAG, "Google Sign-In successful. ID Token: ${account.idToken}")
                    firebaseAuthWithGoogle(account.idToken!!)
                } catch (e: ApiException) {
                    Log.w(TAG, "Google sign in failed", e)
                    Toast.makeText(this, "Google Sign-In failed: ${e.statusCode}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Log.d(TAG, "Google Sign-In cancelled or failed with result code: ${result.resultCode}")
                Toast.makeText(this, "Google Sign-In cancelled.", Toast.LENGTH_SHORT).show()
            }
            // Re-enable buttons regardless of success/failure
            loginButton.isEnabled = true
            googleLoginButton.isEnabled = true
        }
        // --- End Google Sign-In Configuration ---

        // UI element initializations (match your activity_login.xml IDs)
        screenTitle = findViewById(R.id.tv_login_title) // "Login" title
        emailEditText = findViewById(R.id.et_email)
        passwordEditText = findViewById(R.id.et_password)
        forgotPasswordText = findViewById(R.id.tv_forgot_password)
        rememberMeCheckbox = findViewById(R.id.cb_keep_signed_in) // The "Keep me signed in" checkbox
        loginButton = findViewById(R.id.btn_login)
        googleLoginButton = findViewById(R.id.btn_continue_with_google) // The "Continue with Google" button
        signUpLinkText = findViewById(R.id.tv_create_account) // The "Create an account" link

        // Handle auto-login / session clearing based on "Remember Me"
        checkLoginStatusAndNavigate()

        // Set listeners
        loginButton.setOnClickListener {
            handleEmailPasswordLogin()
        }

        googleLoginButton.setOnClickListener {
            Log.d(TAG, "Google Login button clicked.")
            loginButton.isEnabled = false // Optional: Disable other buttons during Google Sign-in
            googleLoginButton.isEnabled = false
            signInWithGoogle() // Initiate Google Sign-In flow
        }

        // --- FORGOT PASSWORD FUNCTIONALITY (SIMPLIFIED TO A TOAST) ---
        forgotPasswordText.setOnClickListener {
            // Simply show a Toast message instead of interacting with Firebase for password reset
            Toast.makeText(this, "Please contact support to reset your password.", Toast.LENGTH_LONG).show()
            Log.d(TAG, "Forgot password link clicked. Showing toast.")
        }
        // --- END FORGOT PASSWORD FUNCTIONALITY ---

        setupSignUpLink()
    }

    // --- The sendPasswordResetEmail helper function is no longer needed if not interacting with Firebase for reset ---
    // private fun sendPasswordResetEmail(email: String) {
    //     auth.sendPasswordResetEmail(email)
    //         .addOnCompleteListener(this) { task ->
    //             if (task.isSuccessful) {
    //                 Toast.makeText(this, "Password reset email sent! Please check your inbox.", Toast.LENGTH_LONG).show()
    //                 Log.d(TAG, "Password reset email successfully sent to: $email")
    //             } else {
    //                 Log.e(TAG, "Failed to send reset email: ${task.exception?.message}", task.exception)
    //                 Toast.makeText(this, "Failed to send reset email. Please try again later.", Toast.LENGTH_SHORT).show()
    //             }
    //         }
    // }

    // --- Login Session Handling ---
    private fun checkLoginStatusAndNavigate() {
        val currentFirebaseUser = auth.currentUser // Check Firebase's current user
        val isLoggedInSession = sessionManager.isLoggedIn()
        val rememberMeStatus = sessionManager.getRememberMeStatus()

        Log.d(TAG, "checkLoginStatus: Firebase User: ${currentFirebaseUser != null}, Session LoggedIn: $isLoggedInSession, Remember Me: $rememberMeStatus")

        if (currentFirebaseUser != null && isLoggedInSession && rememberMeStatus) {
            Log.d(TAG, "Auto-logging in user: ${currentFirebaseUser.email}")
            navigateToMainApp()
            return
        } else if (isLoggedInSession && !rememberMeStatus) {
            Log.d(TAG, "User was logged in but 'Remember Me' was OFF. Clearing session.")
            sessionManager.logoutUser() // Clear any existing session data
            auth.signOut()
            emailEditText.text.clear()
            passwordEditText.text.clear()
            rememberMeCheckbox.isChecked = false // Ensure checkbox is unchecked
        }
    }

    // --- Email/Password Login ---
    private fun handleEmailPasswordLogin() {
        val email = emailEditText.text.toString().trim()
        val password = passwordEditText.text.toString()
        val rememberMe = rememberMeCheckbox.isChecked

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password.", Toast.LENGTH_SHORT).show()
            return
        }

        loginButton.isEnabled = false // Disable button to prevent multiple clicks
        googleLoginButton.isEnabled = false // Also disable Google login
        forgotPasswordText.isEnabled = false // Also disable forgot password link

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                loginButton.isEnabled = true // Re-enable buttons
                googleLoginButton.isEnabled = true
                forgotPasswordText.isEnabled = true

                if (task.isSuccessful) {
                    Log.d(TAG, "signInWithEmail:success")
                    val user = auth.currentUser
                    user?.let {
                        sessionManager.createLoginSession(it.email ?: email, rememberMe)
                        navigateToMainApp()
                    }
                } else {
                    Log.w(TAG, "signInWithEmail:failure", task.exception)
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthInvalidUserException -> {
                            "No account found with this email. Please register."
                        }
                        is FirebaseAuthInvalidCredentialsException -> {
                            "Incorrect password. Please try again."
                        }
                        else -> {
                            "Login failed: ${task.exception?.message}"
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun signInWithGoogle() {
        Log.d(TAG, "Initiating Google Sign-In flow.")
        loginButton.isEnabled = false // Disable buttons
        googleLoginButton.isEnabled = false
        forgotPasswordText.isEnabled = false

        googleSignInClient.signOut().addOnCompleteListener(this) {
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Firebase Google Auth successful.")
                    val user = auth.currentUser
                    user?.let {
                        sessionManager.createLoginSession(it.email ?: "", true) // Always remember Google login
                        navigateToMainApp()
                    }
                } else {
                    Log.w(TAG, "Firebase Google Auth failed", task.exception)
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthInvalidCredentialsException -> {
                            "Google Sign-In failed due to invalid credentials. Please try again."
                        }
                        else -> {
                            "Google Sign-In with Firebase failed: ${task.exception?.message}"
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
                loginButton.isEnabled = true // Re-enable buttons on completion
                googleLoginButton.isEnabled = true
                forgotPasswordText.isEnabled = true
            }
    }

    // --- Navigation ---
    private fun navigateToMainApp() {
        // Navigate to HomeContainerActivity, which now hosts the main app fragments
        val intent = Intent(this, HomeContainerActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish() // Finish LoginActivity
    }

    // --- Setup for "Create an account" link ---
    private fun setupSignUpLink() {
        val fullText = getString(R.string.create_account_link)
        val signUpText = "Create an account"
        val spannableString = SpannableString(fullText)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                Log.d(TAG, "Create an account link clicked. Navigating to RegisterActivity.")
                val intent = Intent(this@LoginActivity, RegisterActivity::class.java)
                startActivity(intent)
                finish() // Optionally finish LoginActivity so user can't go back directly
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false
            }
        }

        val startIndex = fullText.indexOf(signUpText)
        if (startIndex != -1) {
            spannableString.setSpan(clickableSpan, startIndex, startIndex + signUpText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        signUpLinkText.text = spannableString
        signUpLinkText.movementMethod = LinkMovementMethod.getInstance()
    }
}
