plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

fun prop(name: String): String = (providers.gradleProperty(name).orNull ?: "").trim()

/**
 * Paslaptis imama iš Gradle savybės (`-P...`) arba aplinkos kintamojo.
 * Raktų slaptažodžių niekada nerašyk į `gradle.properties` – jis keliauja į git.
 */
fun secret(property: String, env: String): String? =
    (providers.gradleProperty(property).orNull ?: System.getenv(env))
        ?.trim()
        ?.takeIf { it.isNotEmpty() }

/** Release raktas, jei jis yra ir slaptažodis duotas; kitaip – debug parašas. */
val releaseKeystore = secret("penki.keystorePath", "PENKI_KEYSTORE_PATH")
    ?.let { rootProject.file(it) }
    ?.takeIf { it.exists() }

val releaseStorePassword = secret("penki.keystorePassword", "PENKI_KEYSTORE_PASSWORD")
val releaseKeyAlias = secret("penki.keyAlias", "PENKI_KEY_ALIAS") ?: "penki"
val releaseKeyPassword = secret("penki.keyPassword", "PENKI_KEY_PASSWORD")
    ?: releaseStorePassword

val hasReleaseKey = releaseKeystore != null && releaseStorePassword != null

android {
    namespace = "lt.penki"
    compileSdk = 34

    defaultConfig {
        applicationId = "lt.penki"
        minSdk = 26
        targetSdk = 34
        versionCode = 16
        versionName = "2.5"

        buildConfigField("String", "SUPABASE_URL", "\"${prop("penki.supabaseUrl")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${prop("penki.supabaseAnonKey")}\"")
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Be rakto release APK pasirašomas debug raktu – taip build niekada nelūžta.
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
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

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
