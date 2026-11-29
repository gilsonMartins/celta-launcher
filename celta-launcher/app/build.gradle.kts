plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

android {
  namespace = "com.celta.launcher"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.celta.launcher"
    minSdk = 24
    targetSdk = 36
    // Versão única vinda de /version.txt (gerenciada pelo release-please)
    val appVersion = rootProject.file("../version.txt").readText().trim()
    val (vMajor, vMinor, vPatch) = appVersion.split(".").map { it.toInt() }
    versionCode = vMajor * 10000 + vMinor * 100 + vPatch
    versionName = appVersion
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

composeCompiler {
  // Modelos de domínio (Kotlin puro) declarados estáveis sem importar androidx no domain
  stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
}

dependencies {
  // Modularização Multi-Módulo Clean Architecture (:core:model, :core:domain, :core:data)
  implementation(project(":core:model"))
  implementation(project(":core:domain"))
  implementation(project(":core:data"))

  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation("com.airbnb.android:lottie-compose:6.6.7")
  implementation("androidx.compose.material:material-icons-extended:1.7.8")
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.mockk)
  testImplementation(libs.turbine)
  testImplementation(libs.koin.test)
  testImplementation("org.json:json:20260814")

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // DI (Koin)
  implementation(libs.koin.android)
  implementation(libs.koin.androidx.compose)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // USB Serial driver para comunicacao com ESP32 (CH340/CH9102/CP2102/FTDI)
  implementation(libs.usb.serial.android)

  // Vosk Offline Speech Recognition
  implementation("net.java.dev.jna:jna:5.19.1@aar")
  implementation("com.alphacephei:vosk-android:0.3.75")
}
