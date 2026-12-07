plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.imaboli.vibemusic"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.imaboli.vibemusic"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}


// Fetch the open-source Vazirmatn font before Android resource processing.
val downloadVazirmatn by tasks.registering {
    val fontFile = layout.projectDirectory.file("src/main/res/font/vazirmatn_regular.ttf")
    outputs.file(fontFile)
    doLast {
        fontFile.asFile.parentFile.mkdirs()
        java.net.URL("https://raw.githubusercontent.com/rastikerdar/vazirmatn/master/fonts/ttf/Vazirmatn-Regular.ttf").openStream().use { input ->
            fontFile.asFile.outputStream().use { output -> input.copyTo(output) }
        }
    }
}
tasks.named("preBuild").configure { dependsOn(downloadVazirmatn) }
