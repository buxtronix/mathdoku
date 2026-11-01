import java.time.Duration

plugins {
    id("com.android.application")
}

android {
    namespace = "net.cactii.mathdoku"

    val minAndroidVersion = 25
    val androidVersion = 36

    compileSdk = androidVersion
    // https://developer.android.com/studio/releases/build-tools
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = namespace
        minSdk = minAndroidVersion
        targetSdk = androidVersion
        versionCode = 605
        versionName = "2.15"
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        compileOptions.encoding = Charsets.UTF_8.name()

        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    applicationVariants.all {
        outputs.all {
            val output = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output?.outputFileName = "${namespace}-${name}.apk"
        }
    }

    lint {
        abortOnError = false
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

}

// A broken generator can loop forever, which should fail the build rather
// than hang it.
tasks.withType<Test>().configureEach {
    timeout.set(Duration.ofMinutes(5))
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    // Newer versions of these need a higher compileSdk.
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.activity:activity:1.9.3")
    implementation("androidx.fragment:fragment:1.8.5")
    implementation("androidx.viewpager:viewpager:1.0.0")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.legacy:legacy-support-core-ui:1.0.0")

    // AndroidX brings in two versions of the Kotlin libraries otherwise.
    implementation(platform("org.jetbrains.kotlin:kotlin-bom:1.8.22"))

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
