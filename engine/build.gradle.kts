import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { id("org.jetbrains.kotlin.jvm") }

/** The phone app's own engine and sync, compiled from there, never copied. On its own so it is only rebuilt when it changes. */
// A folder .phone holds a frozen copy of the phone code, for when the phone app is being worked on. Delete it to build from the live code again.
val phone = (if (providers.gradleProperty("live").orNull == null && rootProject.file(".phone/app").exists()) "../.phone" else "../../Life Tracker App") + "/app/src/main/java/com/lifetracker/app"
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets { main { kotlin.srcDir("$phone/engine"); kotlin.srcDir("$phone/sync") }
    // Uses parts the engine keeps to itself, so it can only run in here.
    test { kotlin.srcDir(phone.replace("/main/", "/test/")); /* the others run with the program itself */ kotlin.include("PlanTest.kt") } }
dependencies { testImplementation(kotlin("test-junit")); api("org.json:json:20240303"); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2") }
