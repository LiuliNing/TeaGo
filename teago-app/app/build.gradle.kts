import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun readConfig(key: String, default: String = ""): String =
    localProperties.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(key)?.takeIf { it.isNotBlank() }
        ?: default

val releaseStoreFilePath = readConfig("RELEASE_STORE_FILE").trim()
val releaseStorePassword = readConfig("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = readConfig("RELEASE_KEY_ALIAS").trim()
val releaseKeyPassword = readConfig("RELEASE_KEY_PASSWORD")
val visionBaseUrl = readConfig("VISION_BASE_URL").trim()
val visionApiKey = readConfig("VISION_API_KEY").trim()
val visionModel = readConfig("VISION_MODEL").trim()
val chatBaseUrl = readConfig("CHAT_BASE_URL").trim()
val chatApiKey = readConfig("CHAT_API_KEY").trim()
val chatModel = readConfig("CHAT_MODEL").trim()
val updateCnbRepoSlug = readConfig("CNB_REPO_SLUG", "TeaGo-2027/TeaGo").trim()
val updateGithubRepo = readConfig("UPDATE_GITHUB_REPO", "LiuliNing/TeaGo").trim()
val releaseStoreFile = releaseStoreFilePath.takeIf { it.isNotEmpty() }?.let(::file)
val hasReleaseSigning = releaseStoreFile != null &&
    releaseStoreFile.exists() &&
    releaseStorePassword.isNotEmpty() &&
    releaseKeyAlias.isNotEmpty() &&
    releaseKeyPassword.isNotEmpty()

android {
    namespace = "com.teago"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.teago"
        minSdk = 29
        targetSdk = 36
        versionCode = 13
        versionName = "1.3.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BUILD_DATE", "\"2027-01-01\"")
        buildConfigField("String", "UPDATE_CNB_REPO_SLUG", "\"${updateCnbRepoSlug.replace("\"", "\\\"")}\"")
        buildConfigField("String", "UPDATE_GITHUB_REPO", "\"${updateGithubRepo.replace("\"", "\\\"")}\"")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "VISION_BASE_URL", "\"${visionBaseUrl.replace("\"", "\\\"")}\"")
            buildConfigField("String", "VISION_API_KEY", "\"${visionApiKey.replace("\"", "\\\"")}\"")
            buildConfigField("String", "VISION_MODEL", "\"${visionModel.replace("\"", "\\\"")}\"")
            buildConfigField("String", "CHAT_BASE_URL", "\"${chatBaseUrl.replace("\"", "\\\"")}\"")
            buildConfigField("String", "CHAT_API_KEY", "\"${chatApiKey.replace("\"", "\\\"")}\"")
            buildConfigField("String", "CHAT_MODEL", "\"${chatModel.replace("\"", "\\\"")}\"")
            val allAbis = providers.gradleProperty("allAbis").orNull == "true"
            if (!allAbis) {
                ndk {
                    abiFilters += listOf("arm64-v8a")
                }
            }
        }
        release {
            buildConfigField("String", "VISION_BASE_URL", "\"\"")
            buildConfigField("String", "VISION_API_KEY", "\"\"")
            buildConfigField("String", "VISION_MODEL", "\"\"")
            buildConfigField("String", "CHAT_BASE_URL", "\"\"")
            buildConfigField("String", "CHAT_API_KEY", "\"\"")
            buildConfigField("String", "CHAT_MODEL", "\"\"")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        val isCi = providers.environmentVariable("CI").orNull.equals("true", ignoreCase = true)
        if (isCi) {
            unitTests.all {
                it.systemProperty(
                    "robolectric.dependency.repo.url",
                    "https://maven-central.storage-download.googleapis.com/maven2/",
                )
                it.systemProperty("robolectric.dependency.repo.id", "google-maven-central")
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.zxing.android.embedded)

    testImplementation(libs.junit)
    testRuntimeOnly(libs.json)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
