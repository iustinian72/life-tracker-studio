import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { id("org.jetbrains.kotlin.jvm") }

/** The phone app's own engine and sync, compiled from there, never copied. On its own so it is only rebuilt when it changes. */
val phone = "../../Life Tracker App/app/src/main/java/com/lifetracker/app"
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets { main { kotlin.srcDir("$phone/engine"); kotlin.srcDir("$phone/sync") } }
dependencies { api("org.json:json:20240303"); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2") }
