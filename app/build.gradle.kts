plugins {
    id("com.android.application")
}

android {
    namespace = "es.micalendario.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "es.micalendario.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // La app usa la misma página que la versión de iPhone: la carpeta web/ del repositorio.
    sourceSets {
        getByName("main") {
            assets.srcDir("../web")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Para publicar en Google Play, configura aquí tu propia firma (signingConfig).
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
