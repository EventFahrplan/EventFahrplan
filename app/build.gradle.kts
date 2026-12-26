import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.android.build.api.dsl.ApplicationProductFlavor
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.unmock)
    alias(libs.plugins.dexcount)
    alias(libs.plugins.sonarqube)
    alias(libs.plugins.roborazzi)
}

extra["APP_VERSION"] = gitSha()

// Align Roborazzi Compose Preview shards with JVM unit-test parallelism (Roborazzi generatedTestClassCount).
val unitTestMaxParallelForks = maxOf(1, Runtime.getRuntime().availableProcessors() / 2)

apply(from = "../gradle/sonarqube.gradle")

android {
    namespace = "nerd.tuxmobil.fahrplan.congress"

    compileSdk = config.versions.compile.sdk.get().toInt()
    buildToolsVersion = config.versions.build.tools.get()

    defaultConfig {
        versionCode = 200200
        versionName = "2.0.2"
        minSdk = config.versions.min.sdk.get().toInt()
        targetSdk = config.versions.target.sdk.get().toInt()
        base.archivesName = "Fahrplan-$versionName"

        vectorDrawables.useSupportLibrary = true // allows using fillColor, fillType, strokeColor functionalities below Android 7.0 (API 24)

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["runnerBuilder"] = "de.mannodermaus.junit5.AndroidJUnit5Builder"

        // Build information
        resValue("string", "modification_time", """"${modificationTime()}"""")
        resValue("string", "git_sha", """"${gitSha()}"""")

        // Build configuration / feature flags
        buildConfigField("String", "F_DROID_URL", """""""")
        buildConfigField("boolean", "USE_LEGACY_SESSION_ID_INSTEAD_OF_GUID", "false")
        buildConfigField("String", "EVENT_POSTAL_ADDRESS", """""""")
        buildConfigField("String", "TRANSLATION_PLATFORM_URL", """"https://crowdin.com/project/eventfahrplan"""")
        buildConfigField("String", "SOURCE_CODE_URL", """"https://github.com/EventFahrplan/EventFahrplan"""")
        buildConfigField("String", "ISSUES_URL", """"https://github.com/EventFahrplan/EventFahrplan/issues"""")
        buildConfigField("String", "DATA_PRIVACY_STATEMENT_DE_URL", """"https://github.com/EventFahrplan/EventFahrplan/blob/master/DATA-PRIVACY-DE.md"""")
        buildConfigField("boolean", "ENGAGE_C3NAV_APP_INSTALLATION", "false")
        buildConfigField("String", "C3NAV_URL", """""""")
        buildConfigField("boolean", "ENABLE_ALTERNATIVE_SCHEDULE_URL", "false")
        buildConfigField("boolean", "ENABLE_CHAOSFLIX_EXPORT", "false")
        buildConfigField("boolean", "ENABLE_ENGELSYSTEM_SHIFTS", "false")
        buildConfigField("boolean", "ENABLE_HUB_FAVORITES", "false")
        buildConfigField("String", "HUB_FAVORITES_API_URL", """""""")
        buildConfigField("String", "HUB_TOKEN_MANAGEMENT_URL", """""""")
        resValue("string", "engelsystem_alias", "Engelsystem")
        resValue("string", "engelsystem_shifts_alias", "Engelshifts")
        resValue("string", "preference_hint_engelsystem_json_export_url", """""""")
        buildConfigField("boolean", "SHOW_APP_DISCLAIMER", "true")
        buildConfigField("boolean", "ENGAGE_GOOGLE_BETA_TESTING", "true")
        buildConfigField("boolean", "ENGAGE_GOOGLE_PLAY_RATING", "true")
        buildConfigField("boolean", "ENGAGE_LANDSCAPE_ORIENTATION", "true")
        buildConfigField("boolean", "ENABLE_FOSDEM_ROOM_STATES", "false")
        buildConfigField("String", "FOSDEM_ROOM_STATES_URL", """""""")
        buildConfigField("String", "LIVE_STREAMS_URL", """""""")
        buildConfigField("String", "VIDEO_RECORDINGS_URL", """""""")
    }

    buildFeatures {
        buildConfig = true
        compose = true
        resValues = true
    }

    buildTypes {
        debug {
            resValue("string", "build_time", "\"${buildTime()}\"")
            versionNameSuffix = "-DEBUG"
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
        release {
            resValue("string", "build_time", "")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules/proguard-project.txt",
                "proguard-rules/okhttp3.pro",
                "proguard-rules/okio.pro",
                "proguard-rules/zstd.pro",
            )
        }
    }

    signingConfigs {
        create("ccc40c3")
    }

    val defaultDimension = "default"
    flavorDimensions += defaultDimension

    productFlavors {
        create("ccc40c3") {
            dimension = defaultDimension
            applicationId = "info.metadude.android.congress.schedule"
            buildConfigField("String", "GOOGLE_PLAY_URL", """"https://play.google.com/store/apps/details?id=info.metadude.android.congress.schedule"""")
            buildConfigField("String", "F_DROID_URL", """"https://f-droid.org/packages/info.metadude.android.congress.schedule"""")
            buildConfigField("String", "SCHEDULE_URL", """"https://metadude.uber.space/40c3/schedule.v2.json"""")
            buildConfigField("String", "SCHEDULE_FILE_FORMAT", """"schedule_v2_json"""")
            buildConfigField("String", "EVENT_URL", """""""")
            buildConfigField("String", "EVENT_WEBSITE_URL", """"https://events.ccc.de/congress/2026/"""")
            buildConfigField("String", "EVENT_POSTAL_ADDRESS", """"Messeplatz 1, 20357 Hamburg"""")
            buildConfigField("String", "SERVER_BACKEND_TYPE", """"pretalx"""")
            buildConfigField("boolean", "SHOW_APP_DISCLAIMER", "false")
            buildConfigField("boolean", "ENGAGE_C3NAV_APP_INSTALLATION", "true")
            buildConfigField("String", "C3NAV_URL", """"https://40c3.c3nav.de/l/"""")
            buildConfigField("boolean", "ENABLE_ALTERNATIVE_SCHEDULE_URL", "true")
            buildConfigField("boolean", "ENABLE_CHAOSFLIX_EXPORT", "true")
            buildConfigField("boolean", "ENABLE_ENGELSYSTEM_SHIFTS", "true")
            buildConfigField("boolean", "ENABLE_HUB_FAVORITES", "true")
            buildConfigField("String", "HUB_FAVORITES_API_URL", """"https://api.events.ccc.de/congress/2026/events/"""")
            buildConfigField("String", "HUB_TOKEN_MANAGEMENT_URL", """"https://events.ccc.de/congress/2026/hub/accounts/api_tokens/"""")
            resValue("string", "preference_hint_engelsystem_json_export_url", """"https://engel.events.ccc.de/shifts-json-export?key=YOUR_KEY"""")
            buildConfigField("String", "SOCIAL_MEDIA_HASHTAGS_HANDLES", """"#40c3 #fahrplan"""")
            buildConfigField("String", "TRACE_DROID_EMAIL_ADDRESS", """"tobias.preuss+40c3@googlemail.com"""")
            buildConfigField("String", "SCHEDULE_FEEDBACK_URL", """""""")
            buildConfigField("String", "LIVE_STREAMS_URL", """"📹 https://streaming.media.ccc.de/40c3/"""")
            buildConfigField("String", "VIDEO_RECORDINGS_URL", """"📼 https://media.ccc.de/c/40c3"""")
        }
    }

    productFlavors.configureEach {
        if (hasSigningConfig(name)) {
            configureSigningConfig()
        }
    }

    lint {
        checkDependencies = true
        // for okio - https://github.com/square/okio/issues/58
        warning += setOf(
            "InvalidPackage",
            "MissingDefaultResource",
        )
    }

    compileOptions {
        targetCompatibility = JavaVersion.toVersion(config.versions.java.get())
        sourceCompatibility = JavaVersion.toVersion(config.versions.java.get())
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/LICENSE.md",
                "META-INF/LICENSE-notice.md",
            )
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Robolectric/Roborazzi preview rendering: scope to AGP unit-test tasks only (not all Test tasks).
            all { test ->
                test.maxParallelForks = unitTestMaxParallelForks
                test.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                test.maxHeapSize = "4096m"
            }
        }
    }

}

@OptIn(ExperimentalRoborazziApi::class)
roborazzi {
    outputDir.set(file("src/test/screenshots"))
    generateComposePreviewRobolectricTests {
        enable.set(true)
        packages.set(listOf("nerd.tuxmobil.fahrplan.congress"))
        includePrivatePreviews.set(true)
        useScanOptionParametersInTester.set(true)
        generatedTestClassCount.set(unitTestMaxParallelForks)
        testerQualifiedClassName.set("nerd.tuxmobil.fahrplan.congress.screenshottesting.PackageStrippingComposePreviewTester")
        robolectricConfig.set(
            mapOf(
                "sdk" to "[35]",
                "qualifiers" to "RobolectricDeviceQualifiers.Pixel9Pro",
            )
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(config.versions.java.get())
        optIn.add("kotlin.RequiresOptIn")
    }
}

unMock {
    keepStartingWith("libcore.")
    keepStartingWith("org.ccil.cowan.tagsoup.")
    keep("android.content.ComponentName")
    keep("android.content.ContentValues")
    keep("android.content.Intent")
    keep("android.net.Uri")
    keepStartingWith("android.text.")
    keep("android.os.Bundle")
    keep("android.util.Patterns")
    keep("com.android.internal.util.ArrayUtils")
    keepAndRename("java.nio.charset.Charsets").to("xjava.nio.charset.Charsets")
}

gradle.projectsEvaluated {
    tasks.withType<JavaCompile>().configureEach {
        options.compilerArgs.addAll(
            listOf(
                "-Xlint:unchecked",
                "-Xlint:deprecation",
            )
        )
    }
}

configurations {
    maybeCreate("roborazziPluginRequiredDirectDeps")
}

dependencies {
    "roborazziPluginRequiredDirectDeps"(libs.junit)

    implementation(project(":commons"))
    implementation(project(":database"))
    implementation(project(":network"))

    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)

    // Android Studio preview support
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.compose.material3)

    implementation(libs.activity.compose)
    implementation(libs.appcompat)
    implementation(libs.better.link.movement.method)
    implementation(libs.constraintlayout)
    implementation(libs.core.ktx)
    implementation(libs.email.intent.builder)
    implementation(libs.engelsystem)
    implementation(libs.fragment.compose)
    implementation(libs.htmlconverter)
    implementation(libs.kotlin.coroutines.android)
    implementation(libs.kotlin.coroutines.core)
    implementation(libs.kotlin.serialization.json)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.markdown.renderer)
    implementation(libs.material)
    implementation(libs.material.icons.core)
    implementation(libs.moshi)
    ksp(libs.moshi.codegen)
    implementation(libs.navigation)
    implementation(libs.okhttp)
    implementation(libs.okhttp.zstd)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.room.states)
    implementation(libs.schedule.repositories)
    implementation(libs.snackengage.playrate)
    implementation(libs.tracedroid)

    testImplementation(project(":commons-testing"))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.annotation)
    testImplementation(libs.composable.preview.scanner)
    testImplementation(libs.core.testing)
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.junit.jupiter.params)
    testImplementation(libs.kotlin.coroutines.test) {
        // workaround for https://github.com/Kotlin/kotlinx.coroutines/issues/2023
        exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-debug")
    }
    testImplementation(libs.threetenbp)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.compose.preview.scanner.support)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testRuntimeOnly(libs.junit.vintage.engine)

    unmock(libs.robolectric.android.all)

    androidTestImplementation(libs.android.test.core)
    androidTestRuntimeOnly(libs.android.test.runner)
    androidTestImplementation(libs.junit.jupiter.api)
    androidTestImplementation(libs.junit.jupiter.params)
    androidTestImplementation(libs.truth)
}

private fun gitSha(): String {
    var result = project.execAndGetStdout("git", "rev-parse", "--short", "HEAD")
    val diff = project.execAndGetStdout("git", "diff")
    if (diff.isNotEmpty()) {
        result += "-dirty"
    }
    return result
}

private fun modificationTime(): String {
    // https://reproducible-builds.org/docs/source-date-epoch/
    // Set based on the current commit that is being built.
    val committedAt = System.getenv("SOURCE_DATE_EPOCH")
        .takeUnless { it.isNullOrEmpty() }
        ?: project.execAndGetStdout("git", "log", "-1", "--format=%ct")
    return getFormattedDate(Date(committedAt.toLong() * 1000))
}

private fun buildTime() = getFormattedDate(Date())

private fun getFormattedDate(date: Date) = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'")
    .apply { timeZone = TimeZone.getTimeZone("UTC") }
    .format(date)

private fun hasSigningConfig(flavor: String): Boolean {
    return listOf("keystoreFilePath", "keystorePassword", "keyAlias", "keyPassword")
        .all { getSigningProperty(flavor, propertyName = it) != null }
}

private fun ApplicationProductFlavor.configureSigningConfig() {
    val flavorName = name
    val signingConfig = android.signingConfigs.getByName(flavorName).apply {
        storeFile = file(getSigningProperty(flavorName, propertyName = "keystoreFilePath")!!)
        storePassword = getSigningProperty(flavorName, propertyName = "keystorePassword")
        keyAlias = getSigningProperty(flavorName, propertyName = "keyAlias")
        keyPassword = getSigningProperty(flavorName, propertyName = "keyPassword")
    }
    this.signingConfig = signingConfig
}

// Uses findProperty() rather than providers.gradleProperty(): the latter only sees build-level
// Gradle properties and misses the signing keys kept in app/gradle.properties.
private fun getSigningProperty(flavorName: String, propertyName: String) =
    project.findProperty("signing.$flavorName-release.$propertyName")?.toString()


private fun Project.execAndGetStdout(vararg command: String) = providers
    .exec {
        workingDir = rootDir
        commandLine(*command)
    }
    .standardOutput.asText.get()
    .trim()
