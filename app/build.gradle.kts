plugins {
    alias(libs.plugins.android.application)
//    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.kazemieh.fintrack"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kazemieh.fintrack"
        minSdk = 24
        targetSdk = 36
        versionCode = 16
        versionName = "6.9.1"
        testInstrumentationRunner = providers.gradleProperty("fintrackTestRunner")
            .getOrElse("com.kazemieh.fintrack.NotificationIdentityInstrumentation")
    }

    signingConfigs {
        create("release") {
            // این مقادیر باید در gradle.properties یا محیط CI تعریف شوند
            storeFile = file("keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "dummy_password"
            keyAlias = System.getenv("KEY_ALIAS") ?: "dummy_alias"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "dummy_password"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            // می‌توان تنظیمات خاص گوگل پلی را اینجا اضافه کرد
        }
        create("direct") {
            dimension = "distribution"
//            versionNameSuffix = "-direct"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        jvmToolchain(17)
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    firebaseCrashlytics {
        mappingFileUploadEnabled = true
    }
}

dependencies {
    implementation(libs.compose.components.resources)
    androidTestImplementation(libs.kotlinx.datetime)
    androidTestImplementation(libs.compose.components.resources)
    androidTestImplementation(libs.androidx.work.runtime.ktx)
    androidTestImplementation(project(":core:data-contract"))
    androidTestImplementation(project(":feature-share:debt"))
    androidTestImplementation(project(":feature-share:backup-export"))
    androidTestImplementation(project(":feature-share:installment"))
    implementation(project(":composeApp"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:preferences"))
    implementation(project(":feature-share:notifications"))
    implementation(project(":feature-share:widget"))
    implementation(project(":feature-share:sync"))
    implementation(project(":feature-share:fixed-expense"))
    implementation(project(":feature-share:sms-reader"))


    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
}

/**
 * Compose resources from KMP libraries are runtime assets on Android. A normal Android app does
 * not merge them automatically, so copy both generated trees before every variant's asset merge.
 */
val copyKmpComposeResourcesForAndroid by tasks.registering(Copy::class) {
    dependsOn(
        ":composeApp:jvmProcessResources",
        ":core:designsystem:jvmProcessResources",
    )
    from(project(":composeApp").layout.buildDirectory.dir("processedResources/jvm/main"))
    from(project(":core:designsystem").layout.buildDirectory.dir("processedResources/jvm/main"))
    into(layout.buildDirectory.dir("generated/kmpComposeResources/android"))
}

android.sourceSets["main"].assets.srcDir(
    layout.buildDirectory.dir("generated/kmpComposeResources/android").get().asFile
)

tasks.configureEach {
    // Android Lint also reads the asset source set while constructing its models. Wire the
    // generated KMP resources to every lint task, not only asset-merging tasks, so Gradle 9
    // can safely order the producer before lint's model and analysis tasks.
    if (
        (name.startsWith("merge") && name.endsWith("Assets")) ||
        name.contains("lint", ignoreCase = true)
    ) {
        dependsOn(copyKmpComposeResourcesForAndroid)
    }
}
