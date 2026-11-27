plugins { id("com.android.application") }

android {
    namespace = "com.omnisave.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.omnisave.android"
        minSdk = 24
        targetSdk = 28
        versionCode = 1
        versionName = "1.0.0"
        ndk { abiFilters += "armeabi-v7a" }
    }
    packaging {
        jniLibs { useLegacyPackaging = true }
    }
}

dependencies {
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")
}
