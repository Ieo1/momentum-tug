plugins {
    alias(libs.plugins.android.application)
}

val gitLastUpdate: String = runCatching {
    val process = ProcessBuilder("git", "log", "-1", "--format=%cd", "--date=format:%Y-%m-%d %H:%M")
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
    process.inputStream.bufferedReader().readText().trim().ifBlank { "indisponível" }
}.getOrElse { "indisponível" }

val assistantProxyUrl: String = providers.gradleProperty("ASSISTANT_PROXY_URL").orNull ?: ""

android {
    namespace = "com.example.momentumtug"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.momentumtug"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "LAST_CODE_UPDATE", "\"$gitLastUpdate\"")
        buildConfigField("String", "ASSISTANT_PROXY_URL", "\"$assistantProxyUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        buildConfig = true
    }

    sourceSets {
        getByName("main") {
            assets.srcDir("../docs/assistant")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // API/Network
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
}
