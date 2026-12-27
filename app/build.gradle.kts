plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.xixi.nocos.app"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.xixi.nocos"
        minSdk = 31
        targetSdk = 37
        versionCode = 154
        versionName = "1.2"
    }

    lint { checkReleaseBuilds = false }
    testOptions.unitTests.isIncludeAndroidResources = true

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // COUI-Kit：页面、分组列表、顶栏、底栏与玻璃材质
    implementation("io.github.itoseo:coui:17.0.1")
    implementation("io.github.itoseo:coui-icons:17.0.1")

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")

    // 现代 Xposed API：只编译期依赖，运行时由框架提供
    compileOnly("io.github.libxposed:api:102.0.0")
    // 模块与服务端通信，用于读取激活状态、框架版本和运行目标
    implementation("io.github.libxposed:service:102.0.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.13.0")
}
