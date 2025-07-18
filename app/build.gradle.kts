// app/build.gradle.kts

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.madcourseworkwellnest"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.madcourseworkwellnest"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true // Recommended for easier view access, though we'll use findViewById for this guide
    }
}

dependencies {

    implementation("com.github.bumptech.glide:glide:4.12.0") // Or the latest version

    // Dependencies from feature/complete-auth-home (Firebase, Google Auth, Material, Lottie)
    implementation(platform("com.google.firebase:firebase-bom:33.1.0")) // Adjust BOM version if needed
    implementation("com.google.firebase:firebase-dynamic-links")

    implementation("androidx.activity:activity-ktx:1.6.0")
    implementation ("androidx.activity:activity:1.6.0") // Note: activity-ktx is generally preferred, but keeping both if they were distinct
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-database-ktx")

    // Google Sign-In dependency
    implementation("com.google.android.gms:play-services-auth:21.2.0") // Use the latest stable version

    implementation("com.google.android.material:material:1.12.0")
    implementation("com.airbnb.android:lottie:6.4.0") // Keeping one instance of Lottie

    // Dependencies from feature/HomeScreen (Circular Progress Bar)
    implementation("com.mikhaellopez:circularprogressbar:3.1.0")


    // Common dependencies (already outside conflict blocks)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // Common dependencies for Firebase auth and credentials (from libs, likely from complete-auth-home too)
    implementation(libs.firebase.auth)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.firebase.firestore.ktx)
    implementation(libs.androidx.material3.android)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}