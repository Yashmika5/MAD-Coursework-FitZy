package com.example.madcourseworkwellnest

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.FirebaseApp // Keep this if you have explicit FirebaseApp.initializeApp, though usually done automatically

class RegisterActivity : AppCompatActivity() {

    private lateinit var screenTitle: TextView
    private lateinit var backArrowButton: ImageButton

    private lateinit var nameEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var phoneNumberEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var confirmPasswordEditText: EditText
    private lateinit var signUpButton: MaterialButton
    private lateinit var googleSignUpButton: MaterialButton
    private lateinit var signInLinkText: TextView
    private lateinit var termsOfServiceText: TextView

    // Firebase instances
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore // For storing additional user data

    // Google Sign-In objects
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>

    // Define a TAG for logging
    private val TAG = "RegisterActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize Firebase Auth and Firestore
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // --- Google Sign-In Configuration ---
        // Configure Google Sign In to request the user's ID and basic profile.
        // DEFAULT_WEB_CLIENT_ID is crucial for Firebase authentication.
        // You get this from your google-services.json file, under client[0].oauth_client[0].client_id of type 3 (web).
        // It's usually found automatically by the google-services plugin, but sometimes explicit is needed.
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id)) // Important for Firebase Auth
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        // Initialize ActivityResultLauncher for Google Sign-In
        googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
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
            signUpButton.isEnabled = true // Re-enable if disabled before launching Google SignIn
            googleSignUpButton.isEnabled = true // Re-enable Google button too
        }
        // --- End Google Sign-In Configuration ---


        // UI element initializations
        screenTitle = findViewById(R.id.screen_title)
        backArrowButton = findViewById(R.id.back_arrow_button)

        backArrowButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        nameEditText = findViewById(R.id.name_edit_text)
        emailEditText = findViewById(R.id.email_edit_text_register)
        phoneNumberEditText = findViewById(R.id.phone_number_edit_text)
        passwordEditText = findViewById(R.id.password_edit_text_register)
        confirmPasswordEditText = findViewById(R.id.confirm_password_edit_text)
        signUpButton = findViewById(R.id.sign_up_button)
        googleSignUpButton = findViewById(R.id.google_sign_up_button)
        signInLinkText = findViewById(R.id.sign_in_link_text)
        termsOfServiceText = findViewById(R.id.terms_of_service_text)

        // Set listeners
        signUpButton.setOnClickListener {
            handleSignUp() // Email/Password registration
        }

        googleSignUpButton.setOnClickListener {
            Log.d(TAG, "Google Sign-Up button clicked.")
            signUpButton.isEnabled = false // Optional: Disable other buttons during Google Sign-in
            googleSignUpButton.isEnabled = false
            signInWithGoogle() // Initiate Google Sign-In flow
        }

        setupSignInLink()
        setupTermsOfServiceText()
    }

    private fun handleSignUp() {
        // ... (existing email/password validation and Firebase registration logic)
        val name = nameEditText.text.toString().trim()
        val email = emailEditText.text.toString().trim()
        val phoneNumber = phoneNumberEditText.text.toString().trim()
        val password = passwordEditText.text.toString()
        val confirmPassword = confirmPasswordEditText.text.toString()

        // --- Input Validation ---
        if (name.isEmpty()) {
            nameEditText.error = "Name is required"
            nameEditText.requestFocus()
            Log.d(TAG, "Validation: Name is empty")
            return
        }

        if (email.isEmpty()) {
            emailEditText.error = "Email is required"
            emailEditText.requestFocus()
            Log.d(TAG, "Validation: Email is empty")
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.error = "Enter a valid email address"
            emailEditText.requestFocus()
            Log.d(TAG, "Validation: Invalid email format for $email")
            return
        }

        if (phoneNumber.isEmpty()) {
            phoneNumberEditText.error = "Phone number is required"
            phoneNumberEditText.requestFocus()
            Log.d(TAG, "Validation: Phone number is empty")
            return
        }
        // Basic phone number length check for Sri Lankan numbers (adjust as needed for international support)
        if (phoneNumber.length < 9 || phoneNumber.length > 10) { // Assuming local format like 771234567 or 0771234567
            phoneNumberEditText.error = "Enter a valid 9 or 10 digit phone number (e.g., 771234567)"
            phoneNumberEditText.requestFocus()
            Log.d(TAG, "Validation: Invalid phone number length for $phoneNumber")
            return
        }
        // You might want to add a regex for phone numbers for more robust validation

        if (password.isEmpty()) {
            passwordEditText.error = "Password is required"
            passwordEditText.requestFocus()
            Log.d(TAG, "Validation: Password is empty")
            return
        }

        if (password.length < 6) {
            passwordEditText.error = "Password must be at least 6 characters"
            passwordEditText.requestFocus()
            Log.d(TAG, "Validation: Password too short")
            return
        }
        // Add more password complexity rules if needed (e.g., regex for uppercase, lowercase, digit, special character)

        if (confirmPassword.isEmpty()) {
            confirmPasswordEditText.error = "Confirm password is required"
            confirmPasswordEditText.requestFocus()
            Log.d(TAG, "Validation: Confirm password is empty")
            return
        }

        if (password != confirmPassword) {
            confirmPasswordEditText.error = "Passwords do not match"
            confirmPasswordEditText.requestFocus()
            Log.d(TAG, "Validation: Passwords do not match")
            return
        }

        // --- Firebase Registration ---
        // Disable sign-up button to prevent multiple clicks while registration is in progress
        signUpButton.isEnabled = false
        googleSignUpButton.isEnabled = false // Disable Google sign-up too
        Log.d(TAG, "Attempting Firebase email/password registration for email: $email")

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                signUpButton.isEnabled = true // Re-enable button
                googleSignUpButton.isEnabled = true // Re-enable Google sign-up too
                if (task.isSuccessful) {
                    // Sign up success, update UI with the signed-in user's information
                    val user = auth.currentUser
                    Log.d(TAG, "Firebase email/password registration successful for user ID: ${user?.uid}")
                    Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()

                    // Optional: Save additional user data to Firestore
                    saveUserDataToFirestore(user, name, email, phoneNumber)

                    // Navigate to LoginActivity or directly to your main app activity
                    val intent = Intent(this, LoginActivity::class.java)
                    startActivity(intent)
                    finish() // Prevent navigating back to RegisterActivity
                } else {
                    // If sign in fails, display a message to the user.
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthUserCollisionException -> {
                            Log.w(TAG, "Registration failed: Email already in use for $email")
                            "This email address is already registered. Please sign in."
                        }
                        else -> {
                            Log.e(TAG, "Firebase email/password registration failed for $email: ${task.exception?.message}", task.exception)
                            "Registration failed: ${task.exception?.message}"
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun signInWithGoogle() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        Log.d(TAG, "firebaseAuthWithGoogle: ID Token received. Attempting Firebase Auth.")
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Sign in success, update UI with the signed-in user's information
                    val user = auth.currentUser
                    Log.d(TAG, "Firebase Google Auth successful. User ID: ${user?.uid}")
                    Toast.makeText(this, "Google Sign-In successful!", Toast.LENGTH_SHORT).show()

                    // Optional: Save additional user data to Firestore
                    // For Google Sign-In, `name` and `email` can often be retrieved from the GoogleSignInAccount
                    val googleAccount = GoogleSignIn.getLastSignedInAccount(this)
                    val userName = googleAccount?.displayName ?: ""
                    val userEmail = googleAccount?.email ?: ""
                    // Phone number is not typically provided by Google Sign-In, so you might prompt for it later
                    // or leave it empty/default if it's not a required field for Google users initially.
                    val userPhoneNumber = "" // Or prompt user to enter it later

                    saveUserDataToFirestore(user, userName, userEmail, userPhoneNumber)

                    // Navigate to LoginActivity or directly to your main app activity
                    val intent = Intent(this, LoginActivity::class.java)
                    startActivity(intent)
                    finish() // Prevent navigating back to RegisterActivity
                } else {
                    // If sign in fails, display a message to the user.
                    val errorMessage = when (task.exception) {
                        is FirebaseAuthUserCollisionException -> {
                            Log.w(TAG, "Google Auth failed: Account already exists with a different credential. Error: ${task.exception?.message}")
                            "An account with this Google email already exists using a different sign-in method. Please sign in with that method."
                        }
                        else -> {
                            Log.e(TAG, "Firebase Google Auth failed: ${task.exception?.message}", task.exception)
                            "Google Sign-In with Firebase failed: ${task.exception?.message}"
                        }
                    }
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
                signUpButton.isEnabled = true // Re-enable buttons on completion
                googleSignUpButton.isEnabled = true
            }
    }

    // Helper function to save user data to Firestore
    private fun saveUserDataToFirestore(user: com.google.firebase.auth.FirebaseUser?, name: String, email: String, phoneNumber: String) {
        user?.let {
            val userMap = hashMapOf(
                "name" to name,
                "email" to email,
                "phoneNumber" to phoneNumber,
                "uid" to it.uid
            )
            Log.d(TAG, "Attempting to save user data to Firestore for user ID: ${it.uid}")

            db.collection("users").document(it.uid)
                .set(userMap)
                .addOnSuccessListener {
                    Log.d(TAG, "User data successfully saved to Firestore.")
                    Toast.makeText(this, "User data saved to Firestore.", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error saving user data to Firestore: ${e.message}", e)
                    Toast.makeText(this, "Error saving user data: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }


    private fun setupSignInLink() {
        val fullText = getString(R.string.already_have_account_link)
        val signInText = "Sign in"
        val spannableString = SpannableString(fullText)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                Log.d(TAG, "Sign In link clicked. Navigating to LoginActivity.")
                val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                startActivity(intent)
                finish()
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false
            }
        }

        val startIndex = fullText.indexOf(signInText)
        if (startIndex != -1) {
            spannableString.setSpan(clickableSpan, startIndex, startIndex + signInText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        signInLinkText.text = spannableString
        signInLinkText.movementMethod = LinkMovementMethod.getInstance()
    }

    private fun setupTermsOfServiceText() {
        val fullText = getString(R.string.by_continuing_text)
        val termsOfService = "Terms of Service"
        val privacyPolicy = "Privacy Policy"

        val spannableString = SpannableString(fullText)

        val termsClickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                Log.d(TAG, "Terms of Service link clicked.")
                Toast.makeText(this@RegisterActivity, "Terms of Service clicked! (Open URL/Activity)", Toast.LENGTH_SHORT).show()
                // Example: Open a browser or new activity
                // val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://yourwebsite.com/terms"))
                // startActivity(browserIntent)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false
            }
        }

        val privacyClickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                Log.d(TAG, "Privacy Policy link clicked.")
                Toast.makeText(this@RegisterActivity, "Privacy Policy clicked! (Open URL/Activity)", Toast.LENGTH_SHORT).show()
                // Example: Open a browser or new activity
                // val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://yourwebsite.com/privacy"))
                // startActivity(browserIntent)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false
            }
        }

        val termsStartIndex = fullText.indexOf(termsOfService)
        if (termsStartIndex != -1) {
            spannableString.setSpan(termsClickableSpan, termsStartIndex, termsStartIndex + termsOfService.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val privacyStartIndex = fullText.indexOf(privacyPolicy)
        if (privacyStartIndex != -1) {
            spannableString.setSpan(privacyClickableSpan, privacyStartIndex, privacyStartIndex + privacyPolicy.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        termsOfServiceText.text = spannableString
        termsOfServiceText.movementMethod = LinkMovementMethod.getInstance()
    }
}