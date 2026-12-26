import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// https://developers.google.com/admob/android/test-ads
val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"
val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"

// The upload key of Google Play. Both the key and this file stay out of git; without them the build
// is unsigned, as before.
val uploadKey = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.voyaword.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.voyaword.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        // Google's public test ads, so no build can show or click a real ad by accident. The real
        // ids are in gradle.properties (voyaword.admob.*). Only a release built for the store with
        // -Pvoyaword.realAds=true uses them: watching or tapping your own ads can close the account.
        manifestPlaceholders["adMobAppId"] = TEST_APP_ID
        buildConfigField("String", "REWARDED_AD_UNIT", "\"$TEST_REWARDED\"")
        buildConfigField("String", "BANNER_AD_UNIT", "\"$TEST_BANNER\"")
        buildConfigField("String", "INTERSTITIAL_AD_UNIT", "\"$TEST_INTERSTITIAL\"")
    }

    if (!uploadKey.isEmpty) {
        signingConfigs {
            create("upload") {
                storeFile = file(uploadKey.getProperty("storeFile"))
                storePassword = uploadKey.getProperty("storePassword")
                keyAlias = uploadKey.getProperty("keyAlias")
                keyPassword = uploadKey.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val realAds = providers.gradleProperty("voyaword.realAds").orNull == "true"
            fun adId(name: String, test: String) = if (realAds) providers.gradleProperty("voyaword.admob.$name").get() else test
            manifestPlaceholders["adMobAppId"] = adId("app", TEST_APP_ID)
            buildConfigField("String", "REWARDED_AD_UNIT", "\"${adId("rewarded", TEST_REWARDED)}\"")
            buildConfigField("String", "BANNER_AD_UNIT", "\"${adId("banner", TEST_BANNER)}\"")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT", "\"${adId("interstitial", TEST_INTERSTITIAL)}\"")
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
    implementation(libs.play.app.update)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
