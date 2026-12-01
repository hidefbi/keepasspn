plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.keepasspn.icon.classic"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 19
    }

    resourcePrefix = "classic_"
}
