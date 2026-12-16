import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.nexus.desktop"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nexus.desktop"
        minSdk = 29
        targetSdk = 35
        versionCode = 120
        versionName = "1.2.0"
    }

    // Release signing comes only from a local keystore.properties (never committed) or env vars.
    // Without them, assembleRelease produces an unsigned APK. See README "Signing a release".
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun secret(key: String, env: String): String? = keystoreProps.getProperty(key) ?: System.getenv(env)
    val storePath = secret("storeFile", "NEXUS_KEYSTORE")
    signingConfigs {
        if (storePath != null) {
            create("release") {
                storeFile = file(storePath)
                storePassword = secret("storePassword", "NEXUS_KEYSTORE_PASSWORD")
                keyAlias = secret("keyAlias", "NEXUS_KEY_ALIAS")
                keyPassword = secret("keyPassword", "NEXUS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (storePath != null) signingConfig = signingConfigs.getByName("release")
        }
        // Same R8-shrunk code as release, signed with the local debug key so it can be sideloaded
        // and updated over the debug build. Not for distribution.
        create("optimized") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            versionNameSuffix = "-optimized"
        }
    }
    // "full" has every feature. "lite" leaves out the four special-access permissions
    // (All files access, Usage access, Notification access, Modify system settings); the features
    // that need them are hidden or explained in the app. Same applicationId and signing key, so
    // one can be installed over the other.
    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            isDefault = true
            buildConfigField("boolean", "LITE", "false")
        }
        create("lite") {
            dimension = "edition"
            versionNameSuffix = "-lite"
            buildConfigField("boolean", "LITE", "true")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Robolectric + Compose UI tests run on the JVM with real resources.
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.coil.compose)
    // Installs the baseline profiles shipped inside Compose and other AndroidX libraries.
    implementation(libs.androidx.profileinstaller)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit)
    // Real org.json for JVM unit tests (Android's copy is stubbed there).
    testImplementation(libs.org.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
