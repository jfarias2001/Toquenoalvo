plugins {
    alias(libs.plugins.android.application)
}

val partidasUrl = providers.gradleProperty("partidasUrl")
    .orElse("http://10.0.2.2:8080/partidas")

android {
    namespace = "com.puc.toque_no_alvo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.puc.toque_no_alvo"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "PARTIDAS_URL", "\"${partidasUrl.get()}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.recyclerview)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
