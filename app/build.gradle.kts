import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Assinatura: lida de keystore.properties (fora do Git). Sem ele, usa a chave de debug.
val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// E-mail do carro para o relatório: lido de local.properties (fora do Git, o repositório é público).
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "br.dakar.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.dakar.launcher"
        resValue("string", "email_carro", localProps.getProperty("dakar.email", ""))
        // A central é Android 10 (API 29), confirmado na etapa 0.
        minSdk = 29
        // targetSdk 22 é intencional: na central NWD a permissão WRITE_SETTINGS vem na
        // instalação, o que permite pedir à central para trocar o launcher padrão
        // (e voltar ao original). Também concede a localização sem pergunta.
        targetSdk = 22
        versionCode = 19
        versionName = "0.3.14-etapa3"

        // O mapa (MapLibre) tem código nativo por tipo de processador. A central é arm64;
        // o x86_64 entra só para testar no emulador (./gradlew -Pemulador ...).
        ndk {
            abiFilters += "arm64-v8a"
            if (project.hasProperty("emulador")) abiFilters += "x86_64"
        }
    }

    signingConfigs {
        if (keyProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(keyProps.getProperty("storeFile"))
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        debug {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = false
    }

    lint {
        disable += listOf("ExpiredTargetSdkVersion", "OldTargetApi")
        abortOnError = false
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
    val composeBom = platform("androidx.compose:compose-bom:2025.10.01")
    implementation(composeBom)
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-text")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")

    // Mapa: MapLibre Native (BSD-2), com os blocos do OpenFreeMap (dados do OpenStreetMap).
    implementation("org.maplibre.gl:android-sdk:13.9.0")
    testImplementation("junit:junit:4.13.2")
    // org.json de verdade nos testes (o do Android é só um esqueleto fora do aparelho).
    testImplementation("org.json:json:20240303")
}
