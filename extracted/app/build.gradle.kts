plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.bohdan.horror"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.bohdan.horror"
        minSdk = 24
        targetSdk = 34
        versionCode = 150001
        versionName = "15.0.1"
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += listOf("glb", "ogg") }
}
