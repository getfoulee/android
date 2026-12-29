plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.eno33.foulee"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.eno33.foulee"
        minSdk = 34
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        warningsAsErrors = true
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xjdk-release=17")
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

// Robolectric would otherwise download its SDK jar itself into ~/.m2, outside Gradle.
val robolectricSdk = configurations.create("robolectricSdk") {
    isCanBeConsumed = false
}

val syncRobolectricSdk = tasks.register<Sync>("syncRobolectricSdk") {
    from(robolectricSdk)
    into(layout.buildDirectory.dir("robolectric-sdk"))
}

tasks.withType<Test>().configureEach {
    dependsOn(syncRobolectricSdk)
    inputs.files(syncRobolectricSdk.map { it.outputs.files })
        .withPathSensitivity(PathSensitivity.NAME_ONLY)
    // Relative path keeps the build-cache key stable across worktrees.
    systemProperty("robolectric.dependency.dir", "build/robolectric-sdk")
}

// Same classes and settings as testDebugUnitTest, filtered to the picture tests; `test` still runs everything.
val testPictures = tasks.register<Test>("testPictures") {
    val unitTests = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTests.testClassesDirs
    classpath = unitTests.classpath
    jvmArgs(unitTests.jvmArgs)
    systemProperties(unitTests.systemProperties)
    // Merged resources, unit-test APK and manifest: a resource change alone must rerun the pictures.
    inputs.files(unitTests.inputs.files).withPropertyName("unitTestInputs")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    filter.includeTestsMatching("com.eno33.foulee.ui.pictures.*")
    // The tests write here (relative to the module); a stale PNG of a renamed picture must not survive.
    outputs.dir(layout.buildDirectory.dir("pictures"))
    doFirst { delete(layout.buildDirectory.dir("pictures")) }
}

// Renders the screens to PNG on the JVM (ADR 0010) and copies them to app/pictures/, next to design/screens/.
tasks.register<Copy>("recordPictures") {
    dependsOn(testPictures)
    from(layout.buildDirectory.dir("pictures"))
    into(layout.projectDirectory.dir("pictures"))
}

dependencies {
    robolectricSdk(libs.robolectric.android.all)
    implementation(project(":domain"))
    implementation(libs.health.connect)
    implementation(libs.core.ktx)
    implementation(libs.datastore.preferences)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
