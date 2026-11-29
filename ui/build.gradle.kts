plugins {
    kotlin("android")
    id("com.android.library")
}

// Kotlin 2.x 起 Compose 编译器是独立插件；插件本体由根 buildscript 提供。
apply(plugin = "org.jetbrains.kotlin.plugin.compose")

android {
    namespace = "com.liomix.virgo.ui"
    compileSdk = 35

    defaultConfig {
        minSdk = 21
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // 导航：Navigation Compose（Navigation 3 要求 compileSdk 36 + AGP 8.9.1，主工程不满足）
    implementation("androidx.navigation:navigation-compose:2.8.9")
}
