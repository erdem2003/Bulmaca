plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// https://developers.google.com/admob/android/test-ads
val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "com.voyaword.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.voyaword.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Google's public test ads, so no build can show or click a real ad by accident. The real
        // ids go into gradle.properties (voyaword.admob.*) and are used by release builds only.
        manifestPlaceholders["adMobAppId"] = TEST_APP_ID
        buildConfigField("String", "REWARDED_AD_UNIT", "\"$TEST_REWARDED\"")
        buildConfigField("String", "BANNER_AD_UNIT", "\"$TEST_BANNER\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            fun adId(name: String, test: String) = providers.gradleProperty("voyaword.admob.$name").getOrElse(test)
            manifestPlaceholders["adMobAppId"] = adId("app", TEST_APP_ID)
            buildConfigField("String", "REWARDED_AD_UNIT", "\"${adId("rewarded", TEST_REWARDED)}\"")
            buildConfigField("String", "BANNER_AD_UNIT", "\"${adId("banner", TEST_BANNER)}\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    bundle {
        // The language can be changed in the app, so every language must be on the phone.
        language { enableSplit = false }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
