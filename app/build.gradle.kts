plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = gropify.project.app.packageName
    compileSdk {
        version = release(gropify.project.android.compileSdk) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = gropify.project.app.packageName
        minSdk = gropify.project.android.minSdk
        targetSdk = gropify.project.android.targetSdk
        versionName = gropify.project.app.versionName
        versionCode = gropify.project.app.versionCode
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    packaging {
        resources {
            merges += "META-INF/xposed/*"
        }
    }
    lint { checkReleaseBuilds = false }
}

composeCompiler {
    includeComposeMappingFile = false
}

dependencies {
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.miuix.ui)
    implementation("top.yukonga.miuix.kmp:miuix-nav-android:${libs.versions.miuix.get()}")
    implementation("androidx.navigationevent:navigationevent-compose:1.2.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")
    // Eta progressive backdrop backend; keep all Miuix artifacts on the same version.
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:${libs.versions.miuix.get()}")
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:${libs.versions.miuix.get()}")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:${libs.versions.miuix.get()}")
    implementation("top.yukonga.miuix.kmp:miuix-material-android:${libs.versions.miuix.get()}")
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
