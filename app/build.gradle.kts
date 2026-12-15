import java.util.Properties

// 1. Plugins MUST be immediately after imports
plugins {
    alias(libs.plugins.android.application)
}

// 2. Property logic goes here
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()){
    localProperties.load(localPropertiesFile.inputStream())
}
val serverIp = localProperties.getProperty("SERVER_IP") ?: "127.0.0.1"
// Secondary IP for the dedicated authentication server (/api/login); falls back to SERVER_IP if unset.
val authServerIp = localProperties.getProperty("SERVER_IP2") ?: serverIp

// 3. Android configuration
android {
    namespace = "com.example.warehouselocationscanner"

    // Fixed SDK syntax
    compileSdk = 37

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.warehouselocationscanner"
        minSdk = 26
        targetSdk = 37 // Matched to compileSdk for stability
        versionCode = 3
        versionName = "1.3.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Secure variable injection
        buildConfigField("String", "SERVER_IP", "\"$serverIp\"")
        buildConfigField("String", "AUTH_SERVER_IP", "\"$authServerIp\"")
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
}

dependencies {
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")
    implementation(libs.androidx.activity.ktx)
    // Fragment KTX: lets each bottom-nav tab live as a Fragment inside MainActivity and
    // provides the activityViewModels() delegate so tabs can share the scanner ViewModel.
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.material)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}