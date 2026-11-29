import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    kotlin("android")
    kotlin("kapt")
    id("com.android.application")
}

dependencies {
    compileOnly(project(":hideapi"))

    implementation(project(":core"))
    implementation(project(":service"))
    implementation(project(":design"))
    implementation(project(":common"))
    implementation(project(":ui"))

    implementation(libs.kotlin.coroutine)
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.coordinator)
    implementation(libs.androidx.recyclerview)
    implementation(libs.google.material)
    implementation(libs.quickie.bundled)
    implementation(libs.androidx.activity.ktx)
}

tasks.getByName("clean", type = Delete::class) {
    delete(file("release"))
}

val geoFilesDownloadDir = "src/main/assets"

// 改为：只捕获可序列化的值 + 声明 outputs，既兼容配置缓存，又能在文件已存在时跳过下载
val downloadGeoFiles = tasks.register("downloadGeoFiles") {
    val outputDir = layout.projectDirectory.dir(geoFilesDownloadDir)
    val geoFilesUrls = mapOf(
        "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip.metadb" to "geoip.metadb",
        "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geosite.dat" to "geosite.dat",
        // "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/country.mmdb" to "country.mmdb",
        "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/GeoLite2-ASN.mmdb" to "ASN.mmdb",
        "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/BundleMRS.7z" to "BundleMRS.7z",
    )

    outputs.files(geoFilesUrls.values.map { outputDir.file(it) })

    doLast {
        geoFilesUrls.forEach { (downloadUrl, outputFileName) ->
            val outputPath = outputDir.file(outputFileName).asFile
            if (outputPath.exists()) {
                println("$outputFileName exists, skip download")
                return@forEach
            }
            outputPath.parentFile.mkdirs()
            URL(downloadUrl).openStream().use { input ->
                Files.copy(input, outputPath.toPath(), StandardCopyOption.REPLACE_EXISTING)
                println("$outputFileName downloaded to $outputPath")
            }
        }
    }
}

tasks.configureEach {
    if (name.startsWith("assemble")) {
        dependsOn(downloadGeoFiles)
    }
    // downloadGeoFiles 产出 assets，资源合并任务必须显式排在它之后
    if (name.startsWith("merge") && name.endsWith("Assets")) {
        dependsOn(downloadGeoFiles)
    }
    // lint 相关任务同样读取 src/main/assets，未声明依赖时 Gradle 8 会直接判构建失败
    if (name.startsWith("lint") || name.contains("Lint")) {
        dependsOn(downloadGeoFiles)
    }
}

tasks.getByName("clean", type = Delete::class) {
    delete(file(geoFilesDownloadDir))
}