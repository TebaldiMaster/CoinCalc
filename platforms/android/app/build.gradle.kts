plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tebaldi.coincalc"
    compileSdk = 35
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.tebaldi.coincalc"
        minSdk = 24
        targetSdk = 35
        testInstrumentationRunner = "com.tebaldi.coincalc.CoreParity"
        versionCode = 17
        versionName = "0.5.2.1"
    }

    signingConfigs {
        val ksPath = System.getenv("KEYSTORE_FILE")
        if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("KEY_ALIAS") ?: ""
                keyPassword = System.getenv("KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let {
                signingConfig = it
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

val nativeLibraries = layout.buildDirectory.dir("generated/coincalc-jni")
android.sourceSets["main"].jniLibs.srcDir(nativeLibraries)
val buildCoinCalcCore by tasks.registering(Exec::class) {
    val script = rootProject.file("scripts/build-core.sh")
    inputs.file(script)
    inputs.dir("src/main/c")
    inputs.files(rootProject.fileTree("../../core") { exclude("target/**") })
    inputs.property("ndkVersion", android.ndkVersion)
    outputs.dir(nativeLibraries)
    val ndkPath = androidComponents.sdkComponents.sdkDirectory.map { it.dir("ndk/${android.ndkVersion}") }
    doFirst {
        commandLine("bash", script, ndkPath.get().asFile, nativeLibraries.get().asFile)
    }
}
tasks.named("preBuild") { dependsOn(buildCoinCalcCore) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
