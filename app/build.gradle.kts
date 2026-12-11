plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.wing.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.wing.tv"
        minSdk = 21          // 覆盖当贝盒子 X5 (Android 11) 及主流盒子
        targetSdk = 34       // 支持 Pixel 6 Pro 最新安卓系统
        versionCode = 15
        versionName = "1.5.0"
    }

    // 两个版本：tv = 电视/盒子版（遥控器 UI），mobile = 手机版（触屏 UI）
    flavorDimensions += "device"
    productFlavors {
        create("tv") {
            dimension = "device"
            applicationIdSuffix = ".tv"
            versionNameSuffix = "-tv"
        }
        create("mobile") {
            dimension = "device"
            applicationIdSuffix = ".mobile"
            versionNameSuffix = "-mobile"
        }
    }

    // release 包使用 debug 签名，方便直接安装使用
    signingConfigs {
        getByName("debug") {}
        create("release") {
            storeFile = file("wingtv-release.keystore")
            storePassword = "wingtv2026"
            keyAlias = "wingtv"
            keyPassword = "wingtv2026"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources.excludes += "META-INF/*"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.annotation:annotation:1.7.1")

    // Media3 / ExoPlayer 播放核心（支持 HLS 直播流）
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
}
