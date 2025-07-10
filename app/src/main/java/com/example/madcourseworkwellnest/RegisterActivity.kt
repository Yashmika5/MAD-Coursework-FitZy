package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ImageButton // Import ImageButton for your back arrow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.example.madcourseworkwellnest.R // Ensure your R file is correctly imported

class RegisterActivity : AppCompatActivity() {

    // Declare your UI elements
    // These IDs (screen_title, back_arrow_button) are now directly in activity_register.xml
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


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // --- Initialize UI elements directly from activity_register.xml ---
        // No need to find a parent include tag anymore
        screenTitle = findViewById(R.id.screen_title) // ID of the TextView for the screen title
        backArrowButton = findViewById(R.id.back_arrow_button) // ID of the ImageButton for the back arrow


        // Set up back button listener
        backArrowButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed() // Modern way to handle back button press
        }

        // --- Initialize other UI elements from the main activity_register layout ---
        nameEditText = findViewById(R.id.name_edit_text)
        emailEditText = findViewById(R.id.email_edit_text_register)
        phoneNumberEditText = findViewById(R.id.phone_number_edit_text)
        passwordEditText = findViewById(R.id.password_edit_text_register)
        confirmPasswordEditText = findViewById(R.id.confirm_password_edit_text)
        signUpButton = findViewById(R.id.sign_up_button)
        googleSignUpButton = findViewById(R.id.google_sign_up_button)
        signInLinkText = findViewById(R.id.sign_in_link_text)
        termsOfServiceText = findViewById(R.id.terms_of_service_text)


        // Set up click listener for the Sign Up button
        signUpButton.setOnClickListener {
            handleSignUp()
        }

        // Set up click listener for "Continue with Google" button
        googleSignUpButton.setOnClickListener {
            Toast.makeText(this, "Google Sign-Up clicked! (Integrate Google Sign-In SDK here)", Toast.LENGTH_SHORT).show()
            // Here you would integrate with Google Sign-In SDK
        }

        // Set up clickable span for "Already have an account? Sign in"
        setupSignInLink()

        // Set up clickable spans for "Terms of Service" and "Privacy Policy"
        setupTermsOfServiceText()
    }

    private fun handleSignUp() {
        val name = nameEditText.text.toString().trim()
        val email = emailEditText.text.toString().trim()
        val phoneNumber = phoneNumberEditText.text.toString().trim()
        val password = passwordEditText.text.toString()
        val confirmPassword = confirmPasswordEditText.text.toString()

        // --- Input Validation ---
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
        // Basic phone number length check for Sri Lankan numbers (9-10 digits after +94)
        if (phoneNumber.length < 9 || phoneNumber.length > 10) {
            phoneNumberEditText.error = "Enter a valid phone number (e.g., 771234567)"
            phoneNumberEditText.requestFocus()
            return
        }


        if (password.isEmpty()) {
            passwordEditText.error = "Password is required"
            passwordEditText.requestFocus()
            return
        }

        if (password.length < 6) { // Example: minimum 6 characters
            passwordEditText.error = "Password must be at least 6 characters"
            passwordEditText.requestFocus()
            return
        }
        // Add more password complexity rules (e.g., contains uppercase, lowercase, digit, special character) if needed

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

        // --- If all client-side validation passes, proceed with actual registration ---
        Toast.makeText(this, "Registration data collected: Name: $name, Email: $email, Phone: +94$phoneNumber", Toast.LENGTH_LONG).show()
        Toast.makeText(this, "Simulating registration success...", Toast.LENGTH_SHORT).show()

        // This navigation should ONLY happen AFTER you receive a successful response from your backend.
        val intent = Intent(this, LoginActivity::class.java) // Assuming you have a LoginActivity
        startActivity(intent)
        finish() // Prevent the user from navigating back to the RegisterActivity after successful registration
    }

    private fun setupSignInLink() {
        val fullText = getString(R.string.already_have_account_link) // "Already have an account? Sign in"
        val signInText = "Sign in"
        val spannableString = SpannableString(fullText)

        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                // Navigate to LoginActivity
                val intent = Intent(this@RegisterActivity, LoginActivity::class.java)
                startActivity(intent)
                finish() // Optional: finish current activity if you don't want to keep it in back stack
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                // Set the color for the clickable part from your colors.xml
                ds.color = resources.getColor(R.color.primary_blue, theme)
                ds.isUnderlineText = false // Remove underline if desired for a cleaner look
            }
        }

        val startIndex = fullText.indexOf(signInText)
        if (startIndex != -1) {
            spannableString.setSpan(clickableSpan, startIndex, startIndex + signInText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        signInLinkText.text = spannableString
        signInLinkText.movementMethod = LinkMovementMethod.getInstance() // Make the link clickable
    }

    private fun setupTermsOfServiceText() {
        val fullText = getString(R.string.by_continuing_text) // "By continuing you agree to our Terms of Service & Privacy Policy"
        val termsOfService = "Terms of Service"
        val privacyPolicy = "Privacy Policy"

        val spannableString = SpannableString(fullText)

        // ClickableSpan for "Terms of Service"
        val termsClickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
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

        // ClickableSpan for "Privacy Policy"
        val privacyClickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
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

        // Apply span for "Terms of Service"
        val termsStartIndex = fullText.indexOf(termsOfService)
        if (termsStartIndex != -1) {
            spannableString.setSpan(termsClickableSpan, termsStartIndex, termsStartIndex + termsOfService.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        // Apply span for "Privacy Policy"
        val privacyStartIndex = fullText.indexOf(privacyPolicy)
        if (privacyStartIndex != -1) {
            spannableString.setSpan(privacyClickableSpan, privacyStartIndex, privacyStartIndex + privacyPolicy.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        termsOfServiceText.text = spannableString
        termsOfServiceText.movementMethod = LinkMovementMethod.getInstance() // Make the links clickable
    }
}