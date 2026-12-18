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
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.firebase.firestore)
    implementation(project(":utilidades"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
