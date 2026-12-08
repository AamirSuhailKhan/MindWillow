import java.time.Instant

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
fun prop(name: String, fallback: String = "") = providers.gradleProperty(name).orElse(fallback).get()
fun quoted(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
android {
    namespace = "com.stillfocus.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.stillfocus.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "2.3.0"
        buildConfigField("String", "PRODUCT_ID", quoted(prop("PLAY_PRODUCT_ID", "stillfocus_monthly")))
    }
    flavorDimensions += "distribution"
    productFlavors {
        create("adfree") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("boolean", "ADS_ENABLED", "false")
            buildConfigField("String", "API_URL", quoted(""))
        }
        create("monetized") {
            dimension = "distribution"
            buildConfigField("boolean", "ADS_ENABLED", "true")
            buildConfigField("String", "API_URL", quoted(prop("API_URL")))
            buildConfigField("String", "AD_UNIT", quoted(prop("ADMOB_REWARDED_ID", "ca-app-pub-3940256099942544/5224354917")))
            manifestPlaceholders["admobAppId"] = prop("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
    }
    bundle {
        language {
            enableSplit = false
        }
    }
    buildTypes {
        debug {
            val gitCommit = runCatching {
                ProcessBuilder("git", "rev-parse", "--short", "HEAD")
                    .directory(rootProject.projectDir)
                    .start()
                    .inputStream.bufferedReader().readText().trim()
            }.getOrDefault("").ifBlank { "unknown" }
            buildConfigField("boolean", "IS_QA_BUILD", "false")
            buildConfigField("String", "BUILD_COMMIT", quoted(gitCommit))
            buildConfigField("String", "BUILD_TIME_UTC", quoted(Instant.now().toString()))
        }
        create("qa") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            matchingFallbacks += listOf("debug")
            resValue("string", "app_name", "MindWillow QA")
            buildConfigField("boolean", "IS_QA_BUILD", "true")
        }
        release {
            buildConfigField("boolean", "IS_QA_BUILD", "false")
            buildConfigField("String", "BUILD_COMMIT", quoted("release"))
            buildConfigField("String", "BUILD_TIME_UTC", quoted(""))
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.17.0")
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("com.android.billingclient:billing:8.3.0")
    implementation("com.google.android.play:review-ktx:2.0.2")
    "monetizedImplementation"("com.google.android.gms:play-services-ads:24.7.0")
    "monetizedImplementation"("com.google.android.ump:user-messaging-platform:3.2.0")
    testImplementation("junit:junit:4.13.2")
}
// Fail closed for public release packaging until the operator configures live services.
val checkProductionConfig by tasks.registering {
    doLast {
        val url = prop("API_URL")
        val appId = prop("ADMOB_APP_ID")
        val rewardedId = prop("ADMOB_REWARDED_ID")
        require(url.startsWith("https://") && !url.endsWith(".invalid") && !url.contains("example.")) {
            "Set a deployed HTTPS API_URL in ~/.gradle/gradle.properties"
        }
        require(
            appId.startsWith("ca-app-pub-") &&
                !appId.startsWith("ca-app-pub-3940256099942544") &&
                !appId.contains("0000000000") &&
                !appId.contains("9999999999")
        ) { "Set live ADMOB_APP_ID" }
        require(
            rewardedId.startsWith("ca-app-pub-") &&
                !rewardedId.startsWith("ca-app-pub-3940256099942544") &&
                !rewardedId.contains("0000000000") &&
                !rewardedId.contains("9999999999")
        ) { "Set live ADMOB_REWARDED_ID" }
    }
}
tasks.matching { it.name == "preMonetizedReleaseBuild" }.configureEach { dependsOn(checkProductionConfig) }
