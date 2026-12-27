import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val isCi = System.getenv("GITHUB_ACTIONS") == "true"
val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val rawGeminiApiKey = (
    localProperties.getProperty("GEMINI_API_KEY")
        ?: System.getenv("GEMINI_API_KEY")
        ?: ""
    ).trim().replace("\\", "\\\\").replace("\"", "\\\"")

// Resolve o caminho da keystore via KEYSTORE_PATH (prioridade) ou caminho padrão
val keystorePathEnv = System.getenv("KEYSTORE_PATH")?.trim().orEmpty()
val releaseKeystoreFile = if (keystorePathEnv.isNotBlank()) {
    file(keystorePathEnv)
} else {
    rootProject.file("app/agendapro-release.jks")
}

val keystorePassword = System.getenv("KEYSTORE_PASSWORD")?.trim().orEmpty()
val keyAliasEnv = System.getenv("KEY_ALIAS")?.trim().orEmpty().ifBlank { "agendapro" }
val keyPasswordEnv = System.getenv("KEY_PASSWORD")?.trim().orEmpty()

val hasReleaseSigning = releaseKeystoreFile.exists() &&
    keystorePassword.isNotBlank() &&
    keyPasswordEnv.isNotBlank()

// Blindagem no CI: impede que o GitHub Actions gere APK com chave temporária
if (isCi && !hasReleaseSigning) {
    throw GradleException(
        "Assinatura fixa ausente no CI! Verifique se KEYSTORE_PATH/app/agendapro-release.jks, " +
            "KEYSTORE_PASSWORD, KEY_ALIAS e KEY_PASSWORD estão configurados corretamente."
    )
}

android {
    namespace = "br.com.agendapro"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.agendapro"
        minSdk = 26
        targetSdk = 35
        versionCode = maxOf(ciRunNumber, 8)
        versionName = "1.3.9"

        buildConfigField("String", "GEMINI_API_KEY", "\"$rawGeminiApiKey\"")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = releaseKeystoreFile
                storePassword = keystorePassword
                keyAlias = keyAliasEnv
                keyPassword = keyPasswordEnv
            }
        }
    }

    buildTypes {
        debug {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
        }
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,DEPENDENCIES,INDEX.LIST}"
        }
    }
}

dependencies {
    // Core Android & Lifecycle
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    // Jetpack Compose (Material 3)
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Firebase (Auth + Cloud Firestore)
    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

    // Remova a linha abaixo caso nenhuma classe fora do GeminiAudioParser.kt utilize o SDK
    // implementation("com.google.ai.client.generativeai:generativeai:0.9.0")
}
