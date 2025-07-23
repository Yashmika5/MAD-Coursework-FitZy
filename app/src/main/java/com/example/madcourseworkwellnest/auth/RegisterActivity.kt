package com.example.madcourseworkwellnest.auth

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
import android.widget.RadioGroup // Import RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.madcourseworkwellnest.auth.PendingVerificationActivity
import com.example.madcourseworkwellnest.R
import com.example.madcourseworkwellnest.data.models.Goal
import com.example.madcourseworkwellnest.auth.HeightWeightActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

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

    // Add RadioGroup for Gender
    private lateinit var genderRadioGroup: RadioGroup

    // Firebase instances
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    // Google Sign-In objects
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>

    private val TAG = "RegisterActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize Firebase Auth and Firestore
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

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
            signUpButton.isEnabled = true
            googleSignUpButton.isEnabled = true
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

        // Initialize genderRadioGroup
        genderRadioGroup = findViewById(R.id.gender_radio_group)

        // Set listeners
        signUpButton.setOnClickListener {
            handleSignUp() // Email/Password registration
        }

        googleSignUpButton.setOnClickListener {
            Log.d(TAG, "Google Sign-Up button clicked.")
            signUpButton.isEnabled = false
            googleSignUpButton.isEnabled = false
            signInWithGoogle() // Initiate Google Sign-In flow
        }

        setupSignInLink()
        setupTermsOfServiceText()
    }

    private fun handleSignUp() {
        val name = nameEditText.text.toString().trim()
        val email = emailEditText.text.toString().trim()
        val phoneNumber = phoneNumberEditText.text.toString().trim()
        val password = passwordEditText.text.toString()
        val confirmPassword = confirmPasswordEditText.text.toString()

        // Get selected gender
        val selectedGenderId = genderRadioGroup.checkedRadioButtonId
        val gender = when (selectedGenderId) {
            R.id.radio_male -> "Male"
            R.id.radio_female -> "Female"
            R.id.radio_other -> "Other"
            else -> "" // Handle case where no gender is selected, or make it mandatory
        }

        // --- Validation checks ---
        if (name.isEmpty()) {
            nameEditText.error = "Name is required"
            nameEditText.requestFocus()
            return
        }

        if (email.isEmpty()) {
            emailEditText.error = "Email is required"
            emailEditText.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.error = "Enter a valid email address"
            emailEditText.requestFocus()
            return
        }

        if (phoneNumber.isEmpty()) {
            phoneNumberEditText.error = "Phone number is required"
            phoneNumberEditText.requestFocus()
            return
        }

        if (phoneNumber.length < 9 || phoneNumber.length > 10) {
            phoneNumberEditText.error = "Enter a valid 9 or 10 digit phone number"
            phoneNumberEditText.requestFocus()
            return
        }

        if (gender.isEmpty()) {
            Toast.makeText(this, "Please select your gender.", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty()) {
            passwordEditText.error = "Password is required"
            passwordEditText.requestFocus()
            return
        }

        if (password.length < 6) {
            passwordEditText.error = "Password must be at least 6 characters"
            passwordEditText.requestFocus()
            return
        }

        if (confirmPassword.isEmpty()) {
            confirmPasswordEditText.error = "Confirm password is required"
            confirmPasswordEditText.requestFocus()
            return
        }

        if (password != confirmPassword) {
            confirmPasswordEditText.error = "Passwords do not match"
            confirmPasswordEditText.requestFocus()
            return
        }

        // --- Firebase Registration ---
        signUpButton.isEnabled = false
        googleSignUpButton.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                signUpButton.isEnabled = true
                googleSignUpButton.isEnabled = true
                if (task.isSuccessful) {
                    val user = auth.currentUser

                    // Send email verification
                    user?.sendEmailVerification()
                        ?.addOnCompleteListener { emailTask ->
                            if (emailTask.isSuccessful) {
                                Toast.makeText(this, "Verification email sent.", Toast.LENGTH_LONG).show()

                                // Save user data to Firestore
                                saveUserDataToFirestore(user, name, email, phoneNumber, gender)

                                // Navigate to PendingVerificationActivity
                                val intent = Intent(this, PendingVerificationActivity::class.java)
                                intent.putExtra("USER_EMAIL", user.email)
                                startActivity(intent)
                                finish()
                            } else {
                                Toast.makeText(this, "Registration successful, but failed to send verification email.", Toast.LENGTH_LONG).show()
                            }
                        }
                } else {
                    val errorMessage = "Registration failed: ${task.exception?.message}"
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun saveUserDataToFirestore(user: FirebaseUser?, name: String, email: String, phoneNumber: String, gender: String) {
        user?.let { firebaseUser ->
            // Access 'uid' from the FirebaseUser instance correctly
            val userMap = hashMapOf(
                "uid" to firebaseUser.uid, // Use 'firebaseUser.uid' instead of just 'uid'
                "email" to email,
                "name" to name,
                "profilePicUrl" to "https://upload.wikimedia.org/wikipedia/commons/a/ac/Default_pfp.jpg", // Default profile picture
                "currentMood" to "Neutral", // Default value
                "notificationCount" to 0, // Default value
                "heightCm" to 0, // Default height
                "weightKg" to 0, // Default weight
                "phoneNumber" to phoneNumber,
                "gender" to gender,
                "isEmailVerified" to firebaseUser.isEmailVerified, // Use firebaseUser.isEmailVerified
                "registrationDate" to Timestamp.now() // Store registration timestamp
            )

            db.collection("users").document(firebaseUser.uid)
                .set(userMap)
                .addOnSuccessListener {
                    Log.d(TAG, "User data saved to Firestore.")
                    addDefaultGoals(firebaseUser.uid)  // Initialize default goals
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error saving user data to Firestore: ${e.message}", e)
                }
        }
    }


    private fun addDefaultGoals(userId: String) {
        val db = FirebaseFirestore.getInstance()

        val defaultGoals = listOf(
            Goal("steps", "Steps", R.drawable.step_ic, R.color.primary_green, 0, 10000, "steps", true),
            Goal("water", "Water Intake", R.drawable.water_ic, R.color.primary_blue, 0, 2000, "ml", true),
            Goal("sleep", "Sleep Hours", R.drawable.sleep_ic, R.color.primary_purple, 0, 8, "hrs", true),
            Goal("workout", "Workout Sessions", R.drawable.workout_ic, R.color.primary_red, 0, 5, "sessions", true),
            Goal("meditation", "Meditation Sessions", R.drawable.meditation_ic, R.color.primary_orange, 0, 15, "sessions", true)
        )

        val goalsCollection = db.collection("users").document(userId).collection("goals")
        for (goal in defaultGoals) {
            val goalRef = goalsCollection.document(goal.id)
            goalRef.set(goal.toMap())
                .addOnSuccessListener {
                    Log.d("Add Goals", "Goal added successfully: ${goal.title}")
                }
                .addOnFailureListener { e ->
                    Log.e("Add Goals", "Error adding goal: ", e)
                }
        }
    }

    private fun signInWithGoogle() {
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
                    val user = auth.currentUser
                    val userName = user?.displayName ?: ""
                    val userEmail = user?.email ?: ""

                    saveUserDataToFirestore(user, userName, userEmail, "", "")  // Save Google user data
                    val intent = Intent(this, HeightWeightActivity::class.java)
                    intent.putExtra("USER_ID", user?.uid)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Google sign-in failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun setupSignInLink() {
        val fullText = getString(R.string.already_have_account_link)
        val signInText = "Sign in"
        val spannableString = SpannableString(fullText)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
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
                Toast.makeText(this@RegisterActivity, "Terms of Service clicked!", Toast.LENGTH_SHORT).show()
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false
            }
        }

        val privacyClickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                Toast.makeText(this@RegisterActivity, "Privacy Policy clicked!", Toast.LENGTH_SHORT).show()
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
