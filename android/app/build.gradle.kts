plugins {
    id("com.android.application")
}

android {
    namespace = "ai.nova.assistant"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.nova.assistant"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
}
