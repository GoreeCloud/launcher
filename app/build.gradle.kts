plugins { id("com.android.application") }
android {
    namespace = "com.goreecloud.launcher"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.goreecloud.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-dev"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
