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

    // 动画图标（LottieIcon）：放 res/raw 里的 json
    implementation("com.airbnb.android:lottie-compose:6.7.1")

    // 扫码导入：CameraX 出预览与帧，zxing 解二维码（纯 JVM，不依赖 Play 服务）
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation(libs.zxing.core)

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // 启停隧道要直接连后台进程的 Binder（与旧 UI 走同一条 IPC）：service 提供接口与模型，
    // common 提供 Intent 常量与兼容函数，kaidl 是 AIDL 的运行时代码。
    implementation(project(":service"))
    implementation(project(":common"))
    implementation(libs.kaidl.runtime)

    // 顶级页面用 Pager 承载，暂不需要 Navigation Compose；
    // 第一个二级页面出现时再把它加回来（届时 Pager 会成为一个目的地）。
}
