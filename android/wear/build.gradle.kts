plugins {
    id("com.android.application")
}

android {
    namespace = "pl.planer.wear"
    compileSdk = 34

    defaultConfig {
        // ten sam identyfikator i podpis co na telefonie: inaczej dane się nie zsynchronizują
        applicationId = "pl.planer.app"
        minSdk = 30
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    implementation("androidx.wear.tiles:tiles:1.4.0")
    implementation("androidx.wear.protolayout:protolayout:1.2.0")
    implementation("com.google.guava:guava:33.2.1-android")
}