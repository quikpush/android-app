import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Push notifications need Firebase: the plugin is applied only when the google-services.json of the Firebase project,
// with the Android app com.quikpush.android, has been placed in this directory (it is not committed). Without it a debug
// build still builds and runs, but no device token is issued. A release build without it could never receive a push,
// so it fails unless -Pquikpush.skipFirebase says that is intended (CI).
val hasFirebaseConfig: Boolean = file("google-services.json").exists()
val isFirebaseSkipped: Boolean = project.hasProperty("quikpush.skipFirebase")
if (hasFirebaseConfig && !isFirebaseSkipped)
{
    apply(plugin = "com.google.gms.google-services")
}

if (!hasFirebaseConfig && !isFirebaseSkipped)
{
    val missingConfigMessage: String = "app/google-services.json is missing, so this release build could not receive pushes. " +
        "Add it (see README), or pass -Pquikpush.skipFirebase to build without Firebase on purpose."
    tasks.matching { it.name == "preReleaseBuild" }.configureEach {
        doFirst { throw GradleException(missingConfigMessage) }
    }
}

// Server URLs are build configuration (ADR 0003). They are read from Gradle properties or local.properties so a
// developer can point a debug build at a local server without editing this file.
val localProperties = Properties()
val localPropertiesFile: File = rootProject.file("local.properties")
if (localPropertiesFile.exists())
{
    localPropertiesFile.inputStream().use { localProperties.load(it) }
}

fun serverUrl(name: String, fallback: String): String
{
    val value: String = (project.findProperty(name) as String?) ?: localProperties.getProperty(name) ?: fallback
    return "\"" + value.trimEnd('/') + "\""
}

android {
    namespace = "com.quikpush.android"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.quikpush.android"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("String", "PUSH_SERVER_URL", serverUrl("quikpush.debug.pushServerUrl", "http://10.0.2.2:8080"))
            buildConfigField("String", "AUTH_SERVER_URL", serverUrl("quikpush.debug.authServerUrl", "http://10.0.2.2:8081"))
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "PUSH_SERVER_URL", serverUrl("quikpush.release.pushServerUrl", "https://push.quikpush.com"))
            buildConfigField("String", "AUTH_SERVER_URL", serverUrl("quikpush.release.authServerUrl", "https://auth.quikpush.com"))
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
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    lint {
        // Lint 9.0.1 crashes analysing tests that use mockwebserver3; tests are not shipped.
        ignoreTestSources = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)
    ksp(libs.androidx.room.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
