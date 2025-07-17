package com.example.madcourseworkwellnest.auth

import android.util.Log
import com.example.madcourseworkwellnest.data.models.User
import com.google.firebase.firestore.FirebaseFirestore

object UserManager {

    private const val TAG = "UserManager"
    var currentUser: User? = null

    // Fetch user data from Firestore and update the currentUser
    fun fetchUserDataFromFirestore(userId: String, callback: (User?) -> Unit) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users")  // Ensure your Firestore collection is named "users"
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null) {
                    val user = document.toObject(User::class.java)
                    currentUser = user
                    callback(user)
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { exception ->
                Log.d(TAG, "Error fetching user data: ", exception)
                callback(null)
            }
    }

    // Save user data to Firestore (when the user updates their profile)
    fun saveUserDataToFirestore(userId: String, user: User) {
        val db = FirebaseFirestore.getInstance()

        db.collection("users")  // Ensure your Firestore collection is named "users"
            .document(userId)
            .set(user)
            .addOnSuccessListener {
                Log.d(TAG, "User data saved successfully.")
            }
            .addOnFailureListener { exception ->
                Log.d(TAG, "Error saving user data: ", exception)
            }
    }

    // Update current user's data in memory
    fun updateUserData(user: User) {
        currentUser = user
    }
}