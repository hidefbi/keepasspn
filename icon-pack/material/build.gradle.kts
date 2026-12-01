plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.keepasspn.icon.material"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 19
    }

    resourcePrefix = "material_"
}
