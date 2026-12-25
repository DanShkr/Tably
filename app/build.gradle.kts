import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val signingProperties = Properties().apply {
    val file = rootProject.file(".release-signing/key.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(name: String): String? = System.getenv(name) ?: signingProperties.getProperty(name)

android {
    namespace = "space.sawn.tably"
    compileSdk = 35

    defaultConfig {
        applicationId = "space.sawn.tably"
        minSdk = 26
        targetSdk = 35
        val appVersionName = providers.gradleProperty("VERSION_NAME").get()
        versionName = appVersionName
        versionCode = providers.gradleProperty("VERSION_CODE").get().toInt()
    }

    val releaseKeystorePath = System.getenv("UPLOAD_KEYSTORE_PATH")
        ?: rootProject.file(".release-signing/tably-upload.jks").absolutePath
    val hasReleaseKeystore = !releaseKeystorePath.isNullOrBlank() && file(releaseKeystorePath).exists()

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = signingValue("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = signingValue("UPLOAD_KEY_ALIAS")
                keyPassword = signingValue("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseKeystore) signingConfig = signingConfigs.getByName("release")
        }
        create("fdroid") {
            initWith(getByName("release"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

tasks.register("assembleFdroidRelease") {
    dependsOn("assembleFdroid")
}

tasks.configureEach {
    if (name in setOf("assembleRelease", "bundleRelease", "packageRelease")) {
        doFirst {
            val path = System.getenv("UPLOAD_KEYSTORE_PATH")
                ?: rootProject.file(".release-signing/tably-upload.jks").absolutePath
            require(!path.isNullOrBlank() && file(path).exists()) {
                "Release builds require UPLOAD_KEYSTORE_PATH pointing to an existing keystore file."
            }
            val missing = listOf(
                "UPLOAD_KEYSTORE_PASSWORD",
                "UPLOAD_KEY_ALIAS",
                "UPLOAD_KEY_PASSWORD",
            ).filter { signingValue(it).isNullOrBlank() }
            require(missing.isEmpty()) { "Missing release variables: ${missing.joinToString()}" }
        }
    }
}
