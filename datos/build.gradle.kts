plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    // KSP genera el código de Room a partir de las anotaciones (@Entity, @Dao, @Database)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.pizzeria.datos"
    compileSdk = 35

    defaultConfig {
        minSdk = 21
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // El módulo de datos usa las validaciones y la seguridad del módulo de utilidades
    implementation(project(":utilidades"))
    // Coroutines y Flow
    api(libs.kotlinx.coroutines.core)
    // Base de datos local Room
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Pruebas unitarias (src/test)
    testImplementation(libs.junit)
}
