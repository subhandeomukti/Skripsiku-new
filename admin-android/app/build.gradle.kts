import java.util.Base64

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.aistudio.skripsiku.admin"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.skripsiku.admin"
    minSdk = 24
    targetSdk = 37
    val ciVersionCode = (project.findProperty("APP_VERSION_CODE") as? String)?.toIntOrNull() ?: 2
    val ciVersionName = (project.findProperty("APP_VERSION_NAME") as? String)?.takeIf { it.isNotBlank() } ?: "1.1.0"
    val ciAppCheckToken = (project.findProperty("APP_CHECK_DEBUG_TOKEN") as? String)?.trim().orEmpty()
    val escapedAppCheckToken = ciAppCheckToken.replace("\\", "\\\\").replace("\"", "\\\"")
    versionCode = ciVersionCode
    versionName = ciVersionName
    buildConfigField("String", "CI_APP_CHECK_DEBUG_TOKEN", "\"$escapedAppCheckToken\"")
  }

  val adminKeystoreFile = rootProject.file("debug.keystore")
  if (!adminKeystoreFile.exists()) {
    val b64Candidate = listOf(
      rootProject.file("debug.keystore.base64"),
      rootProject.file("../debug.keystore.base64")
    ).firstOrNull { it.exists() }
    if (b64Candidate != null) {
      val cleaned = b64Candidate.readText().replace(Regex("[^A-Za-z0-9+/=]"), "")
      adminKeystoreFile.writeBytes(Base64.getDecoder().decode(cleaned))
    }
  }

  signingConfigs {
    create("permanentDebug") {
      storeFile = adminKeystoreFile
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    val explicitAppDisplayName = (project.findProperty("APP_DISPLAY_NAME") as? String)?.trim()?.takeIf { it.isNotBlank() }
    debug {
      val debugDisplayName = explicitAppDisplayName ?: "KALAM Admin"
      val escapedDebugDisplayName = debugDisplayName.replace("\\", "\\\\").replace("\"", "\\\"")
      manifestPlaceholders["appLabel"] = debugDisplayName
      buildConfigField("String", "APP_DISPLAY_NAME", "\"$escapedDebugDisplayName\"")
      signingConfig = signingConfigs.getByName("permanentDebug")
    }
    release {
      val releaseDisplayName = explicitAppDisplayName ?: "KALAM Admin"
      val escapedReleaseDisplayName = releaseDisplayName.replace("\\", "\\\\").replace("\"", "\\\"")
      manifestPlaceholders["appLabel"] = releaseDisplayName
      buildConfigField("String", "APP_DISPLAY_NAME", "\"$escapedReleaseDisplayName\"")
      isMinifyEnabled = false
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
  implementation(platform(libs.firebase.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.storage)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.coil.compose)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
