// Canlı Manzara masaüstü sürümü (Windows, macOS, Linux).
// Sahne çizim kodu Android uygulamasıyla ortaktır; android.graphics, Skia üstünde yeniden tanımlanır.
plugins {
    id("org.jetbrains.kotlin.jvm")
    application
}

val appVersion = "0.8.1"
val skikoVersion = "0.9.47"

val osName = System.getProperty("os.name").lowercase()
val osArch = System.getProperty("os.arch").lowercase()
val arm = osArch == "aarch64" || osArch == "arm64"
val skikoTarget = when {
    osName.contains("win") -> "windows-x64"
    osName.contains("mac") -> if (arm) "macos-arm64" else "macos-x64"
    else -> if (arm) "linux-arm64" else "linux-x64"
}

dependencies {
    implementation("org.jetbrains.skiko:skiko-awt:$skikoVersion")
    implementation("org.jetbrains.skiko:skiko-awt-runtime-$skikoTarget:$skikoVersion")
    implementation("net.java.dev.jna:jna:5.15.0")
    implementation("org.json:json:20240303")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

sourceSets {
    main {
        kotlin {
            // Android uygulamasıyla ortak kaynaklar: sahneler, gök hesapları, hava verisi
            srcDir("../app/src/main/java")
            include(
                "android/graphics/**",
                "com/duvarkagidi/canli/desktop/**",
                "com/duvarkagidi/canli/scene/**",
                "com/duvarkagidi/canli/astro/**",
                "com/duvarkagidi/canli/data/OpenMeteo.kt",
                "com/duvarkagidi/canli/data/WeatherCodes.kt",
                "com/duvarkagidi/canli/data/CityList.kt",
            )
        }
    }
}

application {
    mainClass.set("com.duvarkagidi.canli.desktop.MainKt")
    applicationDefaultJvmArgs = buildList {
        add("-Dfile.encoding=UTF-8")
        // macOS: main() AppKit main thread olsun; dispatch_async_f çalışsın
        if (osName.contains("mac")) add("-XstartOnFirstThread")
    }
}

tasks.jar {
    manifest { attributes("Implementation-Version" to appVersion) }
}

// Paketleme için ikon dosyaları (png, ico, icns)
tasks.register<JavaExec>("generateIcons") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.duvarkagidi.canli.desktop.IconArtKt")
    args(layout.buildDirectory.dir("icons").get().asFile.absolutePath)
}

// Geliştirme: tüm sahnelerin önizleme resimleri
tasks.register<JavaExec>("preview") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.duvarkagidi.canli.desktop.PreviewKt")
    args(layout.buildDirectory.dir("preview").get().asFile.absolutePath)
}
