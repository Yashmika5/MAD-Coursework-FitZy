package com.example.madcourseworkwellnest

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.example.madcourseworkwellnest.auth.LoginActivity
import com.example.madcourseworkwellnest.data.models.User
import com.google.android.material.imageview.ShapeableImageView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class EditProfileActivity : AppCompatActivity() {

    private lateinit var backButton: ImageView
    private lateinit var saveButton: Button
    private lateinit var ivProfilePic: ShapeableImageView
    private lateinit var editProfileImage: ImageView
    private lateinit var profileName: TextView
    private lateinit var fullNameEditText: EditText
    private lateinit var phoneNumberEditText: EditText
    private lateinit var heightEditText: EditText
    private lateinit var weightEditText: EditText
    private lateinit var logoutButton: TextView // Declare the logout button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storageRef: StorageReference
    private var currentUser: User? = null

    private var initialFullName: String = ""
    private var initialPhoneNumber: String = ""
    private var initialHeight: String = ""
    private var initialWeight: String = ""
    private var initialProfilePicUrl: String = ""

    private var selectedImageUri: Uri? = null
    private var currentPhotoPath: String? = null // To store the file path for camera output

    private val TAG = "EditProfileActivity"

    // Unified ActivityResultLauncher for both gallery and camera
    private val imageCaptureLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val imageUri = result.data?.data // This will be null if from camera (output written to file)

                val finalImageUri = if (imageUri != null) {
                    // From Gallery
                    imageUri
                } else {
                    // From Camera (check if a photo was actually taken to the temp file)
                    currentPhotoPath?.let { path ->
                        FileProvider.getUriForFile(
                            this,
                            "${applicationContext.packageName}.fileprovider",
                            File(path)
                        )
                    }
                }

                if (finalImageUri != null) {
                    selectedImageUri = finalImageUri
                    ivProfilePic.setImageURI(finalImageUri) // Display the selected image immediately
                    checkIfDataChanged() // Re-check if save button should be enabled
                } else {
                    Toast.makeText(this, "Failed to get image. No URI found.", Toast.LENGTH_SHORT).show()
                    Log.e(TAG, "Failed to get image. imageUri: $imageUri, currentPhotoPath: $currentPhotoPath")
                }
                currentPhotoPath = null // Reset the temp path after use

            } else if (result.resultCode == Activity.RESULT_CANCELED) {
                Log.d(TAG, "Image selection cancelled by user.")
                // If a photo was taken, but then cancelled from preview, delete the temp file
                currentPhotoPath?.let { path ->
                    File(path).delete()
                    Log.d(TAG, "Deleted temp camera file: $path")
                    currentPhotoPath = null
                }
            }
        }

    // Permission launcher
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            Log.d(TAG, "Permission request results: $permissions")
            val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false

            // Check the appropriate storage permission based on API level
            val storageReadGranted =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13 (API 33)
                    permissions[Manifest.permission.READ_MEDIA_IMAGES] ?: false
                } else { // Android 12 (API 31) and below
                    permissions[Manifest.permission.READ_EXTERNAL_STORAGE] ?: false
                }

            // WRITE_EXTERNAL_STORAGE is largely deprecated for API 29+ when using app-specific directories.
            // This permission is typically only required for older Android versions if writing to public storage.
            // Since createImageFile() uses getExternalFilesDir(), WRITE_EXTERNAL_STORAGE is not explicitly needed for that.
            val writeStorageGranted = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) { // Android 9 (API 28) and below
                permissions[Manifest.permission.WRITE_EXTERNAL_STORAGE] ?: false
            } else {
                true // Assume granted or not needed for API 29+ with app-specific storage or MediaStore API
            }


            if (cameraGranted && storageReadGranted && writeStorageGranted) {
                Log.d(TAG, "All required permissions granted after request.")
                showImageSourceDialog() // Permissions granted, show the dialog
            } else {
                Log.w(TAG, "Not all permissions granted: Camera=$cameraGranted, ReadStorage=$storageReadGranted, WriteStorage=$writeStorageGranted")
                Toast.makeText(this, "Permissions required to select or take a photo. Please grant them in app settings.", Toast.LENGTH_LONG).show()
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editprofile)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storageRef = FirebaseStorage.getInstance().reference

        // Initialize UI elements
        backButton = findViewById(R.id.backButton)
        saveButton = findViewById(R.id.saveButton)
        ivProfilePic = findViewById(R.id.iv_profile_pic)
        editProfileImage = findViewById(R.id.editProfileImage)
        profileName = findViewById(R.id.profileName)
        fullNameEditText = findViewById(R.id.fullNameEditText)
        phoneNumberEditText = findViewById(R.id.phoneNumberEditText)
        heightEditText = findViewById(R.id.heightEditText)
        weightEditText = findViewById(R.id.weightEditText)
        logoutButton = findViewById(R.id.logoutButton) // Initialize the logout button

        // Set up listeners
        backButton.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        saveButton.setOnClickListener {
            saveProfile()
        }

        // Initially disable save button
        saveButton.isEnabled = false
        saveButton.alpha = 0.5f

        // Add TextWatchers to all editable fields to detect changes
        addTextWatcher(fullNameEditText)
        addTextWatcher(phoneNumberEditText)
        addTextWatcher(heightEditText)
        addTextWatcher(weightEditText)

        // Handle profile picture edit click - now asks for source
        editProfileImage.setOnClickListener {
            checkPermissionsAndShowSourceDialog()
        }

        // Set up logout button listener
        logoutButton.setOnClickListener {
            showLogoutConfirmationDialog()
        }

        // Load user data
        loadUserProfile()
    }

    private fun addTextWatcher(editText: EditText) {
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                checkIfDataChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun checkIfDataChanged(): Boolean {
        val currentFullName = fullNameEditText.text.toString()
        val currentPhoneNumber = phoneNumberEditText.text.toString()
        val currentHeight = heightEditText.text.toString()
        val currentWeight = weightEditText.text.toString()

        val dataChanged = currentFullName != initialFullName ||
                currentPhoneNumber != initialPhoneNumber ||
                currentHeight != initialHeight ||
                currentWeight != initialWeight

        // Check if an image was selected OR if the existing image URL changed
        // This logic handles:
        // 1. A new image is picked (selectedImageUri is not null) AND it's different from the initial URL.
        // 2. An image was initially present, but now selectedImageUri is null (user potentially cleared/removed it, though current UI doesn't support clear)
        // For imageChanged, we consider it changed if selectedImageUri is not null, indicating a new selection.
        val imageChanged = selectedImageUri != null && selectedImageUri.toString() != initialProfilePicUrl

        val changed = dataChanged || imageChanged

        saveButton.isEnabled = changed
        saveButton.alpha = if (changed) 1.0f else 0.5f

        return changed
    }

    private fun loadUserProfile() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    currentUser = document.toObject(User::class.java)
                    currentUser?.let { user ->
                        profileName.text = user.name
                        fullNameEditText.setText(user.name)
                        phoneNumberEditText.setText(user.phoneNumber)
                        heightEditText.setText(if (user.heightCm != 0) user.heightCm.toString() else "")
                        weightEditText.setText(if (user.weightKg != 0) user.weightKg.toString() else "")

                        val picUrl = user.profilePicUrl
                        if (!picUrl.isNullOrEmpty()) {
                            Glide.with(this)
                                .load(Uri.parse(picUrl))
                                .placeholder(R.drawable.defaultpfp)
                                .error(R.drawable.defaultpfp)
                                .into(ivProfilePic)
                        } else {
                            ivProfilePic.setImageResource(R.drawable.defaultpfp)
                        }

                        initialFullName = user.name
                        initialPhoneNumber = user.phoneNumber
                        initialHeight = if (user.heightCm != 0) user.heightCm.toString() else ""
                        initialWeight = if (user.weightKg != 0) user.weightKg.toString() else ""
                        initialProfilePicUrl = user.profilePicUrl ?: ""

                        saveButton.isEnabled = false
                        saveButton.alpha = 0.5f
                        selectedImageUri = null // Clear any pending selected image
                        currentPhotoPath = null // Clear any pending camera path
                    }
                } else {
                    Toast.makeText(this, "User data not found.", Toast.LENGTH_SHORT).show()
                    Log.d(TAG, "No such document")
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error loading profile: ${exception.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error getting documents: ", exception)
            }
    }

    // --- Permission and Image Source Logic ---

    private fun checkPermissionsAndShowSourceDialog() {
        val permissionsToRequest = mutableListOf<String>()

        // 1. Camera permission (always needed for taking photos)
        val cameraPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (!cameraPermission) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
            Log.d(TAG, "Adding CAMERA to permissions to request")
        }

        // 2. Storage permission for reading media (for choosing from gallery)
        // Adapt based on API level
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Android 13 (API 33) and above
            val readMediaImagesPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            if (!readMediaImagesPermission) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES)
                Log.d(TAG, "Adding READ_MEDIA_IMAGES to permissions to request (API 33+)")
            }
        } else { // Android 12 (API 31) and below
            val readExternalStoragePermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            if (!readExternalStoragePermission) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                Log.d(TAG, "Adding READ_EXTERNAL_STORAGE to permissions to request (API <= 32)")
            }
        }

        // 3. WRITE_EXTERNAL_STORAGE (legacy, typically not needed for app-specific dirs or MediaStore on modern Android)
        val writeStoragePermissionNeededForOldApi = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED

        if (writeStoragePermissionNeededForOldApi) {
            permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            Log.d(TAG, "Adding WRITE_EXTERNAL_STORAGE to permissions to request (API <= P)")
        }


        if (permissionsToRequest.isNotEmpty()) {
            Log.d(TAG, "Requesting permissions: ${permissionsToRequest.joinToString()}")
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            Log.d(TAG, "All necessary permissions already granted. Showing image source dialog.")
            showImageSourceDialog()
        }
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery")
        AlertDialog.Builder(this)
            .setTitle("Select Profile Picture")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> dispatchTakePictureIntent() // Take Photo
                    1 -> openImageChooser() // Choose from Gallery
                }
            }
            .show()
    }

    private fun openImageChooser() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        imageCaptureLauncher.launch(intent)
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        // Use getExternalFilesDir() which is specific to your app and doesn't require WRITE_EXTERNAL_STORAGE
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)

        // Ensure the directory exists
        storageDir?.mkdirs()

        val file = File.createTempFile(
            "JPEG_${timeStamp}_", /* prefix */
            ".jpg", /* suffix */
            storageDir /* directory */
        )
        // Save a file: path for use with ACTION_VIEW intents
        currentPhotoPath = file.absolutePath
        Log.d(TAG, "Created temp camera file: $currentPhotoPath")
        return file
    }

    private fun dispatchTakePictureIntent() {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).also { takePictureIntent ->
            // Ensure that there's a camera activity to handle the intent
            takePictureIntent.resolveActivity(packageManager)?.also {
                // Create the File where the photo should go
                val photoFile: File? = try {
                    createImageFile()
                } catch (ex: IOException) {
                    // Error occurred while creating the File
                    Log.e(TAG, "Error creating image file: ${ex.message}", ex)
                    Toast.makeText(this, "Error creating photo file.", Toast.LENGTH_SHORT).show()
                    null
                }
                // Continue only if the File was successfully created
                photoFile?.also {
                    val photoURI: Uri = FileProvider.getUriForFile(
                        this,
                        "${applicationContext.packageName}.fileprovider",
                        it
                    )
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                    Log.d(TAG, "Launching camera with URI: $photoURI")
                    imageCaptureLauncher.launch(takePictureIntent)
                }
            }
        }
    }

    private fun saveProfile() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            return
        }

        val updatedName = fullNameEditText.text.toString().trim()
        val updatedPhoneNumber = phoneNumberEditText.text.toString().trim()
        val updatedHeightStr = heightEditText.text.toString().trim()
        val updatedWeightStr = weightEditText.text.toString().trim()

        // Basic validation
        if (updatedName.isEmpty()) {
            fullNameEditText.error = "Full name is required"
            fullNameEditText.requestFocus()
            return
        }
        if (updatedPhoneNumber.isEmpty()) {
            phoneNumberEditText.error = "Phone number is required"
            phoneNumberEditText.requestFocus()
            return
        }
        if (updatedPhoneNumber.length < 9 || updatedPhoneNumber.length > 10) {
            phoneNumberEditText.error = "Enter a valid 9 or 10 digit phone number"
            phoneNumberEditText.requestFocus()
            return
        }

        val updatedHeight = updatedHeightStr.toIntOrNull() ?: 0
        val updatedWeight = updatedWeightStr.toIntOrNull() ?: 0

        val updates = mutableMapOf<String, Any>()
        if (updatedName != initialFullName) updates["name"] = updatedName
        if (updatedPhoneNumber != initialPhoneNumber) updates["phoneNumber"] = updatedPhoneNumber
        if (updatedHeight != initialHeight.toIntOrNull()) updates["heightCm"] = updatedHeight
        if (updatedWeight != initialWeight.toIntOrNull()) updates["weightKg"] = updatedWeight

        // Handle image upload if a new image is selected and is different from the initial URL
        // The condition now only checks if selectedImageUri is not null, implying a new selection
        if (selectedImageUri != null) {
            Log.d(TAG, "Image selected, starting upload...")
            // Disable save button and maybe show progress during upload
            saveButton.isEnabled = false
            saveButton.alpha = 0.5f
            // You might want a ProgressBar or similar feedback here

            uploadImageToFirebaseStorage(userId) { imageUrl ->
                if (imageUrl != null) {
                    updates["profilePicUrl"] = imageUrl
                    updateFirestoreProfile(userId, updates)
                } else {
                    Toast.makeText(this, "Failed to upload profile picture. Please try again.", Toast.LENGTH_SHORT).show()
                    // Re-enable save button if upload fails and no other changes
                    saveButton.isEnabled = checkIfDataChanged() // Check current state
                    saveButton.alpha = if (saveButton.isEnabled) 1.0f else 0.5f
                }
            }
        } else {
            // Only update Firestore if no new image is selected or no changes were made to the image URL
            if (updates.isEmpty()) {
                Toast.makeText(this, "No changes to save.", Toast.LENGTH_SHORT).show()
                return
            }
            Log.d(TAG, "No new image selected, updating text data only.")
            updateFirestoreProfile(userId, updates)
        }
    }

    private fun uploadImageToFirebaseStorage(userId: String, onComplete: (String?) -> Unit) {
        selectedImageUri?.let { uri ->
            val fileName = "profile_pics/${userId}_${UUID.randomUUID()}"
            val imageRef = storageRef.child(fileName)
            Log.d(TAG, "Uploading image to Firebase Storage: $fileName from URI: $uri")

            imageRef.putFile(uri)
                .addOnSuccessListener { taskSnapshot ->
                    taskSnapshot.metadata?.reference?.downloadUrl?.addOnSuccessListener { downloadUri ->
                        val imageUrl = downloadUri.toString()
                        Log.d(TAG, "Image uploaded successfully, download URL: $imageUrl")
                        onComplete(imageUrl)
                    }?.addOnFailureListener {
                        Log.e(TAG, "Failed to get download URL after upload", it)
                        onComplete(null)
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Image upload failed completely", exception)
                    Toast.makeText(this, "Image upload failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                    onComplete(null)
                }
        } ?: run {
            Log.w(TAG, "No selectedImageUri found for upload.")
            onComplete(null)
        }
    }

    private fun updateFirestoreProfile(userId: String, updates: MutableMap<String, Any>) {
        Log.d(TAG, "Attempting to update Firestore profile for userId: $userId with updates: $updates")
        db.collection("users").document(userId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                Log.d(TAG, "Profile updated successfully in Firestore.")
                // Update initial values to reflect saved state
                initialFullName = fullNameEditText.text.toString().trim()
                initialPhoneNumber = phoneNumberEditText.text.toString().trim()
                initialHeight = heightEditText.text.toString().trim()
                initialWeight = weightEditText.text.toString().trim()

                // If profilePicUrl was updated, reflect it in initialProfilePicUrl
                if (updates.containsKey("profilePicUrl")) {
                    initialProfilePicUrl = updates["profilePicUrl"] as String
                    Log.d(TAG, "Updated initialProfilePicUrl to: $initialProfilePicUrl")
                }

                selectedImageUri = null // Reset selected image URI after successful upload/update
                currentPhotoPath = null // Reset camera temp path

                saveButton.isEnabled = false // Disable button after saving
                saveButton.alpha = 0.5f
                profileName.text = initialFullName
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error updating profile: ${e.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error updating document in Firestore", e)
            }
    }

    // --- Logout Functionality ---

    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Yes") { dialog, which ->
                performLogout()
            }
            .setNegativeButton("No") { dialog, which ->
                dialog.dismiss()
            }
            .show()
    }

    private fun performLogout() {
        auth.signOut()
        Toast.makeText(this, "Logged out successfully.", Toast.LENGTH_SHORT).show()
        // Navigate to the login/onboarding screen after logout
        // Make sure to clear the back stack so the user cannot navigate back to profile
        val intent = Intent(this, LoginActivity::class.java) // Replace LoginActivity with your actual login screen activity
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish() // Finish the current activity
    }
}