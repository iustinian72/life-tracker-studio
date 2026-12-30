import java.time.Duration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.9.3"
}

val onMac = System.getProperty("os.name").startsWith("Mac")
/** The phone app's own source. Its engine is the module :engine. */
// A folder .phone holds a frozen copy of the phone code, for when the phone app is being worked on. Delete it to build from the live code again.
val phone = (if (file(".phone/app").exists()) ".phone" else "../Life Tracker App") + "/app/src"

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17); optIn.addAll("androidx.compose.ui.ExperimentalComposeUiApi", "androidx.compose.ui.text.ExperimentalTextApi") } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets {
    // The phone's engine tests that need nothing from Android run here too.
    test { kotlin.srcDir("$phone/test/java/com/lifetracker/app"); kotlin.exclude("HelpTest.kt", "CalmTest.kt", "EditionTest.kt", "ExportTest.kt", "FeatTest.kt", "LangTest.kt", "LiteTest.kt", "OddTest.kt", "PlanTest.kt", "ShareTest.kt", "SimpleTest.kt", "VersusTest.kt", "YearTest.kt") }
}
dependencies {
    implementation(if (providers.gradleProperty("chip").orNull == "apple") compose.desktop.macos_arm64 else compose.desktop.currentOs); implementation(compose.material3); implementation(compose.materialIconsExtended)
    implementation(project(":engine")); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2"); implementation("org.xerial:sqlite-jdbc:3.47.1.0"); implementation("net.java.dev.jna:jna-platform:" + if (onMac) "5.17.0" else "5.6.0") // the older one knows no Apple chips
    testImplementation(kotlin("test-junit"))
}
/** SpeedTest and ShotTest run only by name: gradle test -Ponly=SpeedTest */
val only = providers.gradleProperty("only").orNull
/** The app shows its own changelog. */
tasks.processResources { from("CHANGELOG.md", "CHANGELOG-ro.md") }
tasks.test { providers.gradleProperty("place").orNull?.split("-")?.let { systemProperty("user.language", it[0]); systemProperty("user.country", it[1]); if (it.size > 2) systemProperty("user.extensions", it.drop(2).joinToString("-")) }; timeout = Duration.ofMinutes(30); maxHeapSize = "700m"; maxParallelForks = if (only != null) 1 else if (System.getenv("CI") != null) 2 else 4; testLogging { showStandardStreams = true }
    filter { if (only != null) includeTestsMatching(only) else { excludeTestsMatching("SpeedTest"); excludeTestsMatching("*groupsSpeakRomanian"); excludeTestsMatching("ShotTest") } } }

compose.desktop.application {
    mainClass = "com.lifetracker.studio.MainKt"; jvmArgs("-Xmx512m", "-XX:+UseG1GC", "-XX:G1PeriodicGCInterval=10000", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=20", "-Dskiko.buffering=DOUBLE") // gives memory back while idle: about 210 MB instead of 1 GB, measured
    // While developing, data stays in the project folder. The installed app uses %APPDATA%.
    if (gradle.startParameter.taskNames.any { it.endsWith("run") }) jvmArgs("-Dlt.home=${file(".data")}")
    nativeDistributions { packageName = "Life Tracker Studio"; packageVersion = "5.1.0"; copyright = "© 2026 Iustinian Stefanescu"; modules("java.sql", "java.naming", "java.management", "jdk.unsupported", "jdk.crypto.ec", "jdk.accessibility"); vendor = "Iustinian Stefanescu"; description = "Life Tracker Studio"; windows { iconFile.set(project.file("icon.ico")) }
        macOS { packageVersion = "1.0.0"; dmgPackageVersion = "1.0.0"; bundleID = "com.lifetracker.studio"; dockName = "Life Tracker Studio"; minimumSystemVersion = "12.0"; appCategory = "public.app-category.productivity"; if (onMac) targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg); file("build/icon.icns").let { if (it.exists()) iconFile.set(it) } } }
}

/** Writes the class path for tools/ and probes that run without Gradle: gradle paths */
tasks.register("paths") { val cp = sourceSets.test.get().runtimeClasspath; dependsOn("testClasses"); doLast { file("build/paths.txt").writeText(cp.asPath) } }
