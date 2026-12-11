plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val uploadKeystorePath = providers.environmentVariable("POMO_UPLOAD_KEYSTORE").orNull
val uploadStorePassword = providers.environmentVariable("POMO_UPLOAD_STORE_PASSWORD").orNull
val uploadKeyAlias = providers.environmentVariable("POMO_UPLOAD_KEY_ALIAS").orNull
val uploadKeyPassword = providers.environmentVariable("POMO_UPLOAD_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(
    uploadKeystorePath,
    uploadStorePassword,
    uploadKeyAlias,
    uploadKeyPassword
).all { !it.isNullOrBlank() }
val releaseBuildRequested = gradle.startParameter.taskNames.any {
    it.substringAfterLast(':') in setOf(
        "bundleRelease",
        "assembleRelease",
        "assemble",
        "build"
    )
}

if (releaseBuildRequested) {
    if (!hasReleaseSigning) {
        throw GradleException(
            "Release signing is not configured. Set POMO_UPLOAD_KEYSTORE, " +
                "POMO_UPLOAD_STORE_PASSWORD, POMO_UPLOAD_KEY_ALIAS, and " +
                "POMO_UPLOAD_KEY_PASSWORD in your secure build environment."
        )
    }
    if (!rootProject.file(uploadKeystorePath!!).isFile) {
        throw GradleException("The configured POMO_UPLOAD_KEYSTORE file does not exist.")
    }
}

android {
    namespace = "com.example.pocketmoney"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.marzuque.pomo"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(uploadKeystorePath!!)
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
}