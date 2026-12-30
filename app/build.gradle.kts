plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.dailyhabittrackingapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.dailyhabittrackingapp"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// 本机已有 Gradle daemon 持有旧 classes.jar 句柄（不可杀进程/不可停 daemon）；
// BundleAllClasses 的输出为 RegularFileProperty(outputJar)，重定向文件名后下游经 Provider 自动消费新路径。
afterEvaluate {
    listOf(
        "bundleDebugClassesToCompileJar" to "intermediates/compile_app_classes_jar/debug/bundleDebugClassesToCompileJar-miuix/classes-miuix.jar",
        "bundleDebugClassesToRuntimeJar" to "intermediates/compile_app_classes_jar/debug/bundleDebugClassesToRuntimeJar-miuix/classes-miuix-runtime.jar"
    ).forEach { (taskName, relativePath) ->
        tasks.named(taskName).configure {
            val prop = this@configure.javaClass.getMethod("getOutputJar").invoke(this) as org.gradle.api.file.RegularFileProperty
            prop.set(layout.buildDirectory.file(relativePath))
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.miuix.android)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.room.compiler)

    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.annotation)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.room.testing)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}
