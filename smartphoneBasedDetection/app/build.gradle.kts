plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.offlinew.ocsreening"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.offlinew.ocscreening"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0 - oral cancer screening"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)


    implementation("com.google.mlkit:face-detection:16.1.7")

    implementation("com.google.ai.edge.litert:litert:2.1.6")
    //implementation("com.google.ai.edge.litert:litert-support")
    //implementation("org.tensorflow:tensorflow-lite:2.14.0")
    //implementation("org.tensorflow:tensorflow-lite-support:0.4.4")

    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("com.google.mlkit:face-mesh-detection:16.0.0-beta1")
}