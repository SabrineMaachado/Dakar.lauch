import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Assinatura: lida de keystore.properties (fora do Git). Sem ele, usa a chave de debug.
val keyProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "br.dakar.launcher"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.dakar.launcher"
        // Etapa 0: instala em qualquer central (Android 4.2 em diante) só para descobrir a versão real.
        minSdk = 17
        versionCode = 1
        versionName = "0.0.1-teste"
    }

    // Duas versões do teste, iguais por dentro:
    // - principal: targetSdk 22. Na central NWD (Android 10) a permissão de mexer nas
    //   configurações do sistema vem na instalação, o que permite pedir à central para
    //   trocar o launcher padrão. Não instala no Android 14 ou superior.
    // - alternativo: targetSdk 29. Só para o caso de a principal não instalar.
    flavorDimensions += "alvo"
    productFlavors {
        create("principal") {
            dimension = "alvo"
            targetSdk = 22
        }
        create("alternativo") {
            dimension = "alvo"
            targetSdk = 29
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
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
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
