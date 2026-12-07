plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.example.pizzeriaapp.datos"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":utilidades"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}