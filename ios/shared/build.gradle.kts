import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    /** The same screens in a window on a computer. Only for looking at them and for tests. */
    jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { it.binaries.framework { baseName = "Shared"; isStatic = true } }
    sourceSets {
        commonMain.dependencies { implementation(compose.runtime); implementation(compose.foundation); implementation(compose.material3); implementation(compose.ui); implementation(compose.materialIconsExtended); implementation(compose.components.resources) }
        val desktopMain by getting { dependencies { implementation(compose.desktop.currentOs) } }
        val desktopTest by getting { dependencies { implementation(kotlin("test-junit")); @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class) implementation(compose.uiTest); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2") } }
    }
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
}

tasks.withType<Test>().configureEach { maxHeapSize = "1200m"; testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }; systemProperty("lt.shots", (project.findProperty("ltShots") as String?) ?: layout.buildDirectory.dir("shots").get().asFile.path) }
