package com.example.madcourseworkwellnest.data.demo

import android.util.Log
import com.example.madcourseworkwellnest.data.models.JournalEntry // Adjust import path if your models are elsewhere
import com.example.madcourseworkwellnest.data.models.MoodType      // Adjust import path if your models are elsewhere
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.util.Random

/**
 * JournalDemoData is a singleton object responsible for populating realistic demo
 * journal entries into Firestore.
 *
 * It generates approximately 25 entries for each past month of the current year,
 * AND for the current month, it generates entries up to the current day.
 * Each entry has varied content, titles, and emotions, distributed realistically.
 *
 * IMPORTANT USAGE NOTES:
 * 1.  Replace "YOUR_DEMO_USER_ID" with an actual Firebase User UID. If testing without
 * Firebase Auth, ensure your Firestore Security Rules are temporarily open
 * ('allow write: if true;') for the 'journal_entries' collection.
 * 2.  This function should ONLY be called once during development/testing.
 * Remove or comment out the call to `JournalDemoData.populateRealisticDemoJournalEntries()`
 * before deploying to production to prevent adding duplicate data on every app start.
 * 3.  Consider clearing any existing demo data from your Firestore console before running
 * this to ensure a clean slate and avoid duplicate entries.
 */
object JournalDemoData {

    /**
     * Generates and adds realistic journal entries to Firestore.
     */
    fun populateRealisticDemoJournalEntries() {
        val db = FirebaseFirestore.getInstance()
        val random = Random()

        // >>> IMPORTANT: REPLACE THIS WITH A REAL USER ID OR A PLACEHOLDER FOR TESTING <<<
        val demoUserId = "Zt3vBBowJRhAwPiREJfkyJCCRo13" // Example: "V2ABMYZOSEYFWS.2pgB0gMnPut"

        if (demoUserId == "Zt3vBBowJRhAwPiREJfkyJCCRo13") {
            Log.e("FirestoreDemo", "WARNING: Please replace 'YOUR_DEMO_USER_ID' with an actual user UID.")
        }

        val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        val now = LocalDate.now() // Get the current date (e.g., 2025-07-19)
        val currentYear = now.year
        val currentMonthValue = now.monthValue
        val currentDayOfMonth = now.dayOfMonth // E.g., 19

        // --- Content Templates for Realistic Entries ---
        // (These remain the same as the previous response)
        val happyTitles = listOf(
            "Great Start!", "Productive Day", "Feeling Positive", "Lovely Evening",
            "Achieved Goal", "Small Wins", "Joyful Moments", "Good Vibes",
            "Perfect Day", "Happy Thoughts"
        )
        val happyContents = listOf(
            "Had a wonderful day, everything just clicked into place. Feeling very content and grateful.",
            "Managed to finish all my tasks ahead of schedule. Such a relief and feeling accomplished.",
            "Spent quality time with friends/family. Laughter was abundant, feeling truly happy.",
            "The weather was perfect, enjoyed a long walk and felt completely at peace.",
            "Learned something new today that truly excited me. Looking forward to exploring it more.",
            "Just a good, simple day. Enjoyed my coffee and the quiet moments. Happy for the small things.",
            "Received some good news today that lifted my spirits instantly. Feeling incredibly positive.",
            "Successfully tackled a challenge I was dreading. The feeling of overcoming it is amazing.",
            "My favorite song came on the radio at the perfect moment. Little things making me smile.",
            "A spontaneous adventure turned out to be incredibly fun. Feeling refreshed and happy."
        )

        val neutralTitles = listOf(
            "Routine Day", "Just Another Day", "Quiet Reflection", "Steady Pace",
            "Observing", "Regular Grind", "Plain Day", "Thinking Mode",
            "Unremarkable Day"
        )
        val neutralContents = listOf(
            "Today was fairly uneventful, just going through the usual routine. Nothing special, but nothing bad either.",
            "Focused on work/studies for most of the day. A lot of concentration, but no strong feelings.",
            "Spent the evening reading a book and unwinding. A calm and peaceful end to the day.",
            "The day flowed smoothly. No major ups or downs, just a steady, consistent pace.",
            "Thinking a lot about future plans. A lot of mental activity but feeling balanced.",
            "Attended a few meetings, did some paperwork. Standard day, no complaints.",
            "Just observing the world go by today. Didn't have much energy for anything exciting.",
            "Caught up on errands and household chores. Necessary but not exciting.",
            "Reviewed some documents and planned for the week ahead. Very methodical day."
        )

        val sadTitles = listOf(
            "Feeling Low", "Difficult Day", "Heavy Heart", "Struggling",
            "Gloomy Mood", "Tearful Moments", "Disappointed", "Melancholy",
            "A Little Blue"
        )
        val sadContents = listOf(
            "Woke up feeling a bit heavy today. Not sure why, just a general sense of sadness.",
            "Had a challenging conversation that left me feeling down and reflective.",
            "Missed someone/something dearly today. A quiet, melancholic day.",
            "Things didn't go as planned, and it left me feeling disappointed and disheartened.",
            "Just couldn't shake off a feeling of gloom. Hoping tomorrow brings brighter spirits.",
            "Felt overwhelmed by everything on my plate. A few tears shed, but trying to push through.",
            "Received news that made me genuinely sad. It's tough to process right now.",
            "Lost something important today, and it's left me feeling unexpectedly upset.",
            "Just one of those days where nothing feels quite right. Hoping for a better tomorrow."
        )

        val angryTitles = listOf(
            "Frustrating Morning", "Annoyed", "Irritated", "Lost Temper",
            "Unfair Situation", "Boiling Point", "Raging", "Outraged"
        )
        val angryContents = listOf(
            "Something really frustrating happened at work/school. Feeling quite annoyed and short-tempered.",
            "Someone's actions today just completely irritated me. Struggling to let it go.",
            "Felt a surge of anger over a minor issue. Need to work on managing these emotions better.",
            "Dealt with an unfair situation that left me feeling completely enraged and helpless.",
            "Couldn't control my temper in a situation. Regretting my reaction, but the anger was intense.",
            "Everything felt like it was going wrong today. Just couldn't catch a break, making me furious.",
            "Had a heated argument that left me seething. Still processing the anger."
        )

        // Loop through all months from January (1) up to and INCLUDING the current month.
        for (monthNum in 1..currentMonthValue) { // Changed 'until' to '..'
            val monthEnum = Month.of(monthNum)
            Log.d("FirestoreDemo", "Generating entries for ${monthEnum.name} $currentYear...")

            // Determine the maximum day to generate entries for in this month.
            val maxDayForMonth = if (monthNum == currentMonthValue) {
                currentDayOfMonth // For the current month, only generate up to today's date.
            } else {
                // For past months, generate across the full length of the month.
                monthEnum.length(LocalDate.of(currentYear, monthNum, 1).isLeapYear)
            }

            // Ensure we don't try to generate entries if maxDayForMonth is 0 (shouldn't happen for valid dates).
            if (maxDayForMonth <= 0) {
                Log.w("FirestoreDemo", "No valid days to generate for ${monthEnum.name} $currentYear up to day $maxDayForMonth. Skipping.")
                continue
            }

            val selectedDays = mutableSetOf<Int>() // Use a set to ensure unique days for entries
            val numberOfEntriesToGenerate = 25 // Target number of entries per month

            // Select 'numberOfEntriesToGenerate' unique days.
            // Ensure we don't try to select more days than are available in the month/up to current day.
            while (selectedDays.size < numberOfEntriesToGenerate && selectedDays.size < maxDayForMonth) {
                val day = random.nextInt(maxDayForMonth) + 1 // Random day from 1 to maxDayForMonth
                selectedDays.add(day)
            }

            // Create journal entries for the selected unique days of the month
            for (day in selectedDays) {
                val entryDate = LocalDate.of(currentYear, monthNum, day)
                val emotionChoice = random.nextDouble() // Value between 0.0 and 1.0

                val emotion: String
                val title: String
                val content: String

                // Realistic emotion distribution: More happy/neutral, fewer sad/angry
                when {
                    emotionChoice < 0.45 -> { // 45% Happy
                        emotion = MoodType.HAPPY.name
                        title = happyTitles[random.nextInt(happyTitles.size)]
                        content = happyContents[random.nextInt(happyContents.size)]
                    }
                    emotionChoice < 0.80 -> { // 35% Neutral (0.45 to 0.80)
                        emotion = MoodType.NEUTRAL.name
                        title = neutralTitles[random.nextInt(neutralTitles.size)]
                        content = neutralContents[random.nextInt(neutralContents.size)]
                    }
                    emotionChoice < 0.95 -> { // 15% Sad (0.80 to 0.95)
                        emotion = MoodType.SAD.name
                        title = sadTitles[random.nextInt(sadTitles.size)]
                        content = sadContents[random.nextInt(sadContents.size)]
                    }
                    else -> { // 5% Angry (0.95 to 1.00)
                        emotion = MoodType.ANGRY.name
                        title = angryTitles[random.nextInt(angryTitles.size)]
                        content = angryContents[random.nextInt(angryContents.size)]
                    }
                }

                val journalEntry = JournalEntry(
                    userId = demoUserId,
                    title = title,
                    content = content,
                    date = entryDate.format(dateFormatter), // Format date as "YYYY-MM-DD" string
                    emotion = emotion,
                    timestamp = Timestamp.now() // Use current timestamp for creation time
                )

                db.collection("journal_entries")
                    .add(journalEntry) // Generates a unique document ID for each entry
                    .addOnSuccessListener { documentReference ->
                        Log.d("FirestoreDemo", "Added journal entry for ${journalEntry.date} (ID: ${documentReference.id})")
                    }
                    .addOnFailureListener { e ->
                        Log.w("FirestoreDemo", "Error adding journal entry for ${journalEntry.date}: ${e.message}", e)
                    }
            }
        }
        Log.d("FirestoreDemo", "Finished populating realistic demo journal entries.")
    }
}

/*
rules_version = '2';
service cloud.firestore {
    match /databases/{database}/documents {

        // General rule for authenticated users to read/write their own user data
        match /users/{userId} {
            // Allow creating a user document only if authenticated
            allow create: if request.auth != null && request.auth.uid == userId;

            // Allow updating a user document only if authenticated and the user is the owner
            allow update: if request.auth != null && request.auth.uid == userId;

            // Allow reading the user document only if authenticated
            allow read: if request.auth != null && request.auth.uid == userId;

            // Allow access to subcollections (goals) under the user document
            match /goals/{goalId} {
                // Allow creating, updating, and deleting goals if authenticated and the user is the owner
                allow create, update, delete: if request.auth != null && request.auth.uid == userId;

                // Allow reading goals if the user is authenticated and is the owner
                allow read: if request.auth != null && request.auth.uid == userId;
            }
        }

        // TEMPORARY RULE FOR JOURNAL ENTRIES TO ALLOW DEMO DATA POPULATION
        // *** WARNING: This rule allows ANYONE to write to the 'journal_entries' collection. ***
        // *** DO NOT use this in a production environment. Revert to more secure rules after populating data. ***
        match /journal_entries/{journalEntryId} {
            allow write: if true; // Temporarily allows anyone to write data for demo purposes

            // Keep read, update, delete restricted to the owner for now
            allow read, update, delete: if request.auth != null && resource.data.userId == request.auth.uid;
        }
    }
}
*/