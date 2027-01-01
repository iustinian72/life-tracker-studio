import java.time.Duration
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.9.3"
}

val onMac = System.getProperty("os.name").startsWith("Mac"); val onLinux = System.getProperty("os.name").startsWith("Linux")
/** The phone app's own source. Its engine is the module :engine. */
// A folder .phone holds a frozen copy of the phone code, for when the phone app is being worked on. Delete it to build from the live code again.
val phone = (if (file(".phone/app").exists()) ".phone" else "../Life Tracker App") + "/app/src"

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17); optIn.addAll("androidx.compose.ui.ExperimentalComposeUiApi", "androidx.compose.ui.text.ExperimentalTextApi") } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets {
    if (onLinux) main { resources.srcDir(".linux") } // two fonts, from tools/linux/fonts.py
    // The phone's engine tests that need nothing from Android run here too.
    test { kotlin.srcDir("$phone/test/java/com/lifetracker/app"); kotlin.exclude("HelpTest.kt", "CalmTest.kt", "CatCardTest.kt", "EditionTest.kt", "ExportTest.kt", "EyesTest.kt", "FuzzTest.kt", "HeavyTest.kt", "FeatTest.kt", "LangTest.kt", "LiteTest.kt", "OddTest.kt", "PlainlyTest.kt", "PlanTest.kt", "ShareTest.kt", "SimpleTest.kt", "VersusTest.kt", "YearTest.kt")
        // These need the phone's own screens. By their place, because some of them are called like tests of this program.
        kotlin.exclude { f -> f.name in setOf("ColourTest.kt", "DogNoteTest.kt", "GlanceTest.kt", "HomeTest.kt", "PictureTest.kt", "ResetTest.kt", "SoundTest.kt", "SpinTest.kt", "WayDownTest.kt") && "/app/src/test/" in f.file.invariantSeparatorsPath } }
}
dependencies {
    implementation(compose.desktop.currentOs); implementation(compose.material3); implementation(compose.materialIconsExtended)
    implementation(project(":engine")); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2"); implementation("org.xerial:sqlite-jdbc:3.47.1.0"); implementation("net.java.dev.jna:jna-platform:" + if (onMac) "5.17.0" else "5.6.0") // the older one knows no Apple chips
    // The icon by the clock on Linux. Other systems compile it, but never load or ship it.
    "com.github.hypfvieh:dbus-java-core:5.2.2".let { if (onLinux) { implementation(it); runtimeOnly("com.github.hypfvieh:dbus-java-transport-native-unixsocket:5.2.2"); runtimeOnly("org.slf4j:slf4j-nop:2.0.17") } else { compileOnly(it); testCompileOnly(it) } }
    testImplementation(kotlin("test-junit"))
}
/** SpeedTest and ShotTest run only by name: gradle test -Ponly=SpeedTest */
val only = providers.gradleProperty("only").orNull
/** One part of the tests, for several computers at once: gradle test -Ppart=0/3 */
val part = providers.gradleProperty("part").orNull?.split("/")?.map { it.toInt() }
/** The app shows its own changelog. */
tasks.processResources { from("CHANGELOG.md", "CHANGELOG-ro.md"); if (onLinux) from("tools/linux/LICENSES.txt") { rename { "LICENSES-linux.txt" } } }
tasks.test { providers.gradleProperty("place").orNull?.split("-")?.let { systemProperty("user.language", it[0]); systemProperty("user.country", it[1]); if (it.size > 2) systemProperty("user.extensions", it.drop(2).joinToString("-")) }; timeout = Duration.ofMinutes(30); maxHeapSize = "700m"; maxParallelForks = if (only != null) 1 else if (System.getenv("CI") != null) 2 else 4; testLogging { showStandardStreams = true }
    filter { if (only != null) only.split(",").forEach { includeTestsMatching(it) } else { excludeTestsMatching("SpeedTest"); excludeTestsMatching("ArtTest"); excludeTestsMatching("*groupsSpeakRomanian"); excludeTestsMatching("ShotTest") } }
    if (part != null) exclude { f -> !f.isDirectory && Math.floorMod(f.name.substringBefore('$').removeSuffix(".class").hashCode(), part[1]) != part[0] } }

compose.desktop.application {
    mainClass = "com.lifetracker.studio.MainKt"; jvmArgs("-Xmx512m", "-XX:+UseG1GC", "-XX:G1PeriodicGCInterval=10000", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=20", "-Dskiko.buffering=DOUBLE"); if (onLinux) jvmArgs("--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED") // gives memory back while idle: about 210 MB instead of 1 GB, measured
    // While developing, data stays in the project folder. The installed app uses %APPDATA%.
    if (gradle.startParameter.taskNames.any { it.endsWith("run") }) jvmArgs("-Dlt.home=${file(".data")}")
    nativeDistributions { packageName = if (onLinux) "life-tracker-studio" else "Life Tracker Studio"; packageVersion = "6.2.0"; copyright = "© 2026 Iustinian Stefanescu"; modules("java.sql", "java.naming", "java.management", "jdk.unsupported", "jdk.crypto.ec", "jdk.accessibility"); if (onLinux) modules("jdk.security.auth"); vendor = "Iustinian Stefanescu"; description = "Life Tracker Studio"; windows { iconFile.set(project.file("icon.ico")) }; linux { iconFile.set(project.file("src/main/resources/icon.png")) }
        macOS { packageVersion = "1.0.0"; dmgPackageVersion = "1.0.0"; bundleID = "com.lifetracker.studio"; dockName = "Life Tracker Studio"; minimumSystemVersion = "12.0"; appCategory = "public.app-category.productivity"; if (onMac) targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg); file("build/icon.icns").let { if (it.exists()) iconFile.set(it) } } }
}

/** Writes the class path for tools/ and probes that run without Gradle: gradle paths */
tasks.register("paths") { val cp = sourceSets.test.get().runtimeClasspath; dependsOn("testClasses"); doLast { file("build/paths.txt").writeText(cp.asPath) } }
