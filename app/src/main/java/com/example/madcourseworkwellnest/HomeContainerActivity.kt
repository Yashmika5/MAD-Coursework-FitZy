package com.example.madcourseworkwellnest

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.madcourseworkwellnest.ui.home.HomeFragment
import com.example.madcourseworkwellnest.ui.goals.MyGoalsFragment
import com.example.madcourseworkwellnest.ui.mentalHub.MentalHubHomeFragment
import com.example.madcourseworkwellnest.ui.trackers.TrackersHomeFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class HomeContainerActivity : AppCompatActivity() {

    private lateinit var bottomNavigationView: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Use the layout that contains the FragmentContainerView and BottomNavigationView
        setContentView(R.layout.activity_main) // This is the layout we previously named activity_main.xml

        bottomNavigationView = findViewById(R.id.bottom_navigation)

        // Set initial fragment when the activity is created
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
            bottomNavigationView.selectedItemId = R.id.navigation_home // Ensure correct tab is highlighted
        }

        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.navigation_target -> {
                    loadFragment(MyGoalsFragment())
                    true
                }
                R.id.navigation_heart -> {
                    loadFragment(TrackersHomeFragment())
                    true
                }
                R.id.navigation_brain -> {
                    loadFragment(MentalHubHomeFragment())
                    true
                }
                else -> false
            }
        }

        // Handle Floating Action Button (FAB) click
        val fabPeople = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fab_people)
        fabPeople.setOnClickListener {
            // Example: If this FAB leads to a separate activity (e.g., a community screen)
            // val intent = Intent(this, CommunityActivity::class.java)
            // startActivity(intent)
            // overridePendingTransition(R.anim.slide_in_up, R.anim.no_animation)

            // Or if it's a dialog, or a specific fragment (less common for a central FAB)
        }
    }

    // Helper function to load fragments with transitions
    public fun loadFragment(fragment: Fragment) {
        val transaction = supportFragmentManager.beginTransaction()

        // Determine animation direction based on tab order
        val currentItemId = bottomNavigationView.selectedItemId
        val newId = when (fragment) {
            is HomeFragment -> R.id.navigation_home
            is MyGoalsFragment -> R.id.navigation_target
            is TrackersHomeFragment -> R.id.navigation_heart
            is MentalHubHomeFragment -> R.id.navigation_brain
            else -> -1
        }

        // Define a simple order for animation
        val tabOrder = mapOf(
            R.id.navigation_home to 0,
            R.id.navigation_target to 1,
            R.id.navigation_heart to 2,
            R.id.navigation_brain to 3
        )

        val currentIndex = tabOrder[currentItemId] ?: -1
        val newIndex = tabOrder[newId] ?: -1

        if (newIndex > currentIndex) {
            // Slide left (new fragment comes from right)
            transaction.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
        } else if (newIndex < currentIndex && newIndex != -1) {
            // Slide right (new fragment comes from left)
            transaction.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
        }
        // No animation if it's the very first load or if indices are problematic

        transaction.replace(R.id.fragment_container, fragment, fragment.javaClass.simpleName) // Use fragment class name as tag
        transaction.commit()
    }

    override fun onBackPressed() {
        // This is important for handling back button with fragments
        // If there are fragments in the back stack (though for bottom nav, we typically don't add to back stack),
        // pop them. Otherwise, let activity handle it.
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            super.onBackPressed()
            // Optional: Add activity exit animation
            // overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }
    }
}
