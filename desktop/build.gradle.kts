import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.compose") version "1.9.3"
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17); optIn.add("androidx.compose.ui.ExperimentalComposeUiApi") } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
/** The phone app's own engine, not a copy, so both always calculate the same scores. */
sourceSets { main { kotlin.srcDir("../app/src/main/java/com/lifetracker/app/engine") } }
dependencies {
    implementation(compose.desktop.currentOs); implementation(compose.material3); implementation(compose.materialIconsExtended)
    implementation("org.json:json:20240303"); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    testImplementation(kotlin("test-junit"))
}
tasks.test { maxHeapSize = "900m" }

compose.desktop.application {
    mainClass = "com.lifetracker.desk.MainKt"; jvmArgs("-Xmx512m")
    nativeDistributions { packageName = "Life Tracker"; packageVersion = "0.1.0"; copyright = "© 2026 Iustinian Stefanescu"; modules("jdk.unsupported"); windows { iconFile.set(project.file("icon.ico")) } }
}
