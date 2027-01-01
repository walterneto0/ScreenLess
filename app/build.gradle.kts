plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.screenless"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.screenless"
        minSdk = 30
        targetSdk = 36
        versionCode = 3
        versionName = "0.3"
    }
    buildFeatures { compose = true }
    androidResources { generateLocaleConfig = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.0")
    // Setup without a computer (docs/specs/phone-setup.md)
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.bouncycastle:bcprov-jdk15to18:1.81")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    testImplementation("junit:junit:4.13.2")
}
