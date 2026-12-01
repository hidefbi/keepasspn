plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.keepasspn.icon"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 19
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

dependencies {
    implementation(project(":icon-pack:classic"))
    implementation(project(":icon-pack:material"))
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
