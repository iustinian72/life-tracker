import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keyFile = rootProject.file("keystore/signing.properties")
val keyProps = Properties().apply { if (keyFile.exists()) keyFile.inputStream().use { load(it) } }

android {
    namespace = "com.lifetracker.app"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "com.lifetracker.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 51
        versionName = "3.2.1"
    }
    signingConfigs {
        if (keyFile.exists()) create("release") {
            storeFile = rootProject.file(keyProps.getProperty("storeFile"))
            storePassword = keyProps.getProperty("storePassword")
            keyAlias = keyProps.getProperty("keyAlias")
            keyPassword = keyProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // -PquietBuild leaves out the part that reads notifications. In some countries Play Protect blocks every download that has it, used or not.
    if (project.hasProperty("quietBuild")) listOf("debug", "release").forEach { sourceSets[it].manifest.srcFile("src/quiet/AndroidManifest.xml") }
    testOptions { unitTests.isReturnDefaultValues = true }
    lint { checkReleaseBuilds = false }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// the compiler of JDK 21.0.8 crashes now and then on two files (C2: an achievement in SportyKt, a list in PagesKt); the tests run them uncompiled
tasks.withType<Test>().configureEach { maxParallelForks = 3; jvmArgs("-XX:CompileCommand=quiet", "-XX:CompileCommand=exclude,com.lifetracker.app.engine.SportyKt::*", "-XX:CompileCommand=exclude,com.lifetracker.app.engine.PagesKt::*"); (project.findProperty("ltExport") as String?)?.let { systemProperty("ltExport", it) } }
