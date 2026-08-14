plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.checkin.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.checkin.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "3.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Release signing: use a production keystore when supplied via environment
    // variables (local release machine or CI secrets); otherwise fall back to
    // the debug keystore for internal builds. Keystores/passwords are NEVER
    // committed; see docs/release-checklist.md for how to configure this.
    val releaseKeystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
    val releaseKeystorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")
    val hasProductionSigning = !releaseKeystorePath.isNullOrBlank() &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank() &&
        file(releaseKeystorePath).isFile

    signingConfigs {
        getByName("debug")
        if (hasProductionSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Minify off for a reliable local release package; proguard-rules.pro
            // is present so enabling minify later only requires flipping this flag.
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (hasProductionSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    testOptions {
        unitTests {
            // Compose UI 测试（Robolectric）需要合并后的 Android resources/manifest
            isIncludeAndroidResources = true
            // Robolectric fetches android-all jars at test runtime through its
            // own HttpURLConnection (env proxy vars are not read), so the local
            // proxy is passed as JVM system properties. CI has direct internet
            // access and no local proxy, so the args are skipped there.
            all {
                if (System.getenv("GITHUB_ACTIONS") != "true") {
                    it.jvmArgs(
                        "-Dhttp.proxyHost=127.0.0.1",
                        "-Dhttp.proxyPort=7897",
                        "-Dhttps.proxyHost=127.0.0.1",
                        "-Dhttps.proxyPort=7897"
                    )
                }
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)

    // Material Design 3
    implementation("androidx.compose.material3:material3")

    // Material Icons
    implementation("androidx.compose.material:material-icons-extended")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.8.2")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Room Database
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Hilt DI
    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-process:2.7.0")

    // Core KTX
    implementation("androidx.core:core-ktx:1.12.0")
implementation("com.google.zxing:core:3.5.3")

    // Vico charts (statistics visualization); 1.15.x keeps androidx.core 1.13
    // and kotlin-stdlib 2.0 metadata, both consumable on compileSdk 34 / Kotlin 1.9
    implementation("com.patrykandpatrick.vico:compose:1.15.0")
    implementation("com.patrykandpatrick.vico:compose-m3:1.15.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("io.mockk:mockk:1.13.9")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("org.jetbrains.kotlin:kotlin-reflect:1.9.22")
    // Real org.json for JVM unit tests (Android framework stubs are incomplete)
    testImplementation("org.json:json:20240303")
    // Robolectric: provides the real Android framework (incl. SQLite) on the
    // JVM so Room in-memory databases can back BackupService transaction tests
    // without an emulator. 4.13+ supports the JDK 21 toolchain in use here.
    // The android-all jar it needs at runtime is pre-seeded in ~/.m2/repository
    // (org.robolectric:android-all-instrumented:14-robolectric-10818077-i6).
    testImplementation("org.robolectric:robolectric:4.13")
    // Compose UI 测试（Robolectric 在 JVM 上运行，无需模拟器）
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
