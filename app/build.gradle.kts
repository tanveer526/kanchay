plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Google's public demo ad units: they always show test ads and never earn money.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testRewarded = "ca-app-pub-3940256099942544/5224354917"
val testInterstitial = "ca-app-pub-3940256099942544/1033173712"

fun prop(name: String, default: String = ""): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: default

val releaseAppId = prop("ADMOB_APP_ID")
val releaseRewarded = prop("ADMOB_REWARDED_ID")
val releaseInterstitial = prop("ADMOB_INTERSTITIAL_ID")
val keystorePath = prop("KEYSTORE_FILE")

android {
    namespace = "com.kanchay.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kanchay.game"
        minSdk = 26
        targetSdk = 36
        versionCode = prop("VERSION_CODE", "1").toInt()
        versionName = prop("VERSION_NAME", "1.0.0")
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        disable += "InvalidFragmentVersionForActivityResult"
        abortOnError = false
    }

    signingConfigs {
        if (keystorePath.isNotEmpty()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = prop("KEYSTORE_PASSWORD")
                keyAlias = prop("KEY_ALIAS")
                keyPassword = prop("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testRewarded\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitial\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["admobAppId"] = releaseAppId.ifEmpty { testAppId }
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"${releaseRewarded.ifEmpty { testRewarded }}\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"${releaseInterstitial.ifEmpty { testInterstitial }}\"")
            if (keystorePath.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("com.google.android.gms:play-services-ads:25.5.0")
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    doFirst {
        val missing = listOf("ADMOB_APP_ID" to releaseAppId, "ADMOB_REWARDED_ID" to releaseRewarded)
            .filter { it.second.isEmpty() || it.second.startsWith("ca-app-pub-3940256099942544") }
        if (missing.isNotEmpty() && prop("allowTestAds") != "true") {
            throw GradleException(
                "Release build blocked: set " + missing.joinToString { it.first } +
                    " in gradle.properties to your real AdMob IDs (or build with -PallowTestAds=true for test ads)."
            )
        }
    }
}
