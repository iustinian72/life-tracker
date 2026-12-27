// Runs the engine tests against the iOS engine on this computer:  gradle :check:test -PltCheck
plugins { id("org.jetbrains.kotlin.jvm") }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17); optIn.add("kotlin.ExperimentalStdlibApi") } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
val tests = layout.buildDirectory.dir("tests")
/** The Android tests, minus the ones about NFC, widgets, alarms and Android's own time zones. */
val copyTests by tasks.registering(Copy::class) { inputs.property("edits", 2); from(rootProject.file("app/src/test/java")) { include("**/EngineTest.kt", "**/ExportTest.kt", "**/FeatureTest.kt", "**/SimpleTest.kt", "**/OddTest.kt", "**/ShareTest.kt", "**/LangTest.kt", "**/YearTest.kt"); filter { if ("Reminder.next" in it) "" else it.replace("org.json.", "com.lifetracker.app.engine.") } }; into(tests) }
sourceSets { main { kotlin.srcDir("../shared/src/commonMain/kotlin/com/lifetracker/app/engine") }; test { kotlin.srcDir(copyTests) } }
dependencies { testImplementation("junit:junit:4.13.2"); testImplementation("org.json:json:20240303") }
tasks.test { workingDir = rootProject.file("app"); maxParallelForks = 3; (project.findProperty("ltExport") as String?)?.let { systemProperty("ltExport", it) } }
