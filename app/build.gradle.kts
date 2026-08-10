plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.moreplex.moreplexplus"
    compileSdk = 36
    
    signingConfigs {
        create("release") {
            // You'll need to provide these values when building for release
            // Either through environment variables or a secure properties file
            // storeFile = file(RELEASE_STORE_FILE)
            // storePassword = RELEASE_STORE_PASSWORD
            // keyAlias = RELEASE_KEY_ALIAS
            // keyPassword = RELEASE_KEY_PASSWORD
        }
    }

    defaultConfig {
        applicationId = "com.moreplex.moreplexplus"
        minSdk = 24
        targetSdk = 36
        versionCode = 9
        versionName = "1.7"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Uncomment this when you have the signing config set up
            // signingConfig = signingConfigs.getByName("release")
            
            // Additional optimizations
            isDebuggable = false
            multiDexEnabled = true
        }
        
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx.v1150)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.webkit)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Play Core library for in-app updates
    implementation("com.google.android.play:app-update:2.1.0")
    implementation("com.google.android.play:app-update-ktx:2.1.0")
}