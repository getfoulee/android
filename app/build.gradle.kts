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

    buildFeatures {
        buildConfig = true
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
    // The shared cases are an input: a changed case reruns the tests.
    inputs.dir(rootProject.layout.projectDirectory.dir("contract")).withPathSensitivity(PathSensitivity.RELATIVE)
}

// Clears the directory the picture tests write to, so a removed or renamed picture leaves no PNG behind.
val cleanPictures = tasks.register<Delete>("cleanPictures") {
    delete(layout.buildDirectory.dir("pictures"))
}

// Same classes as testDebugUnitTest, filtered to the picture tests; `test` still runs everything, without writing PNGs.
val testPictures = tasks.register<Test>("testPictures") {
    group = "verification"
    description = "Renders the screens to PNG in build/pictures (ADR 0010)."
    val unitTests = tasks.named<Test>("testDebugUnitTest")
    // provider { } rather than Provider.map: map would carry testDebugUnitTest as a producer and run the whole suite first.
    testClassesDirs = files(provider { unitTests.get().testClassesDirs })
    classpath = files(provider { unitTests.get().classpath })
    // Merged resources, unit-test APK and manifest: a resource change alone must rerun the pictures.
    // The classpath and classes are already inputs of this task, so they are left out.
    inputs.files(provider { unitTests.get().let { it.inputs.files - it.classpath - it.testClassesDirs } })
        .withPropertyName("unitTestInputs")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    // Same JVM settings as testDebugUnitTest (AGP's --add-opens, java.awt.headless): pictures render as the tests do.
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        unitTests.get().let { it.jvmArgs.orEmpty() + it.systemProperties.map { (k, v) -> "-D$k=$v" } }
    })
    filter.includeTestsMatching("com.eno33.foulee.ui.pictures.*")
    // Relative to the module, like robolectric.dependency.dir. Only this task sets it: testDebugUnitTest writes no PNG.
    systemProperty("pictures.dir", "build/pictures")
    dependsOn(cleanPictures)
    outputs.dir(layout.buildDirectory.dir("pictures"))
}

// Renders the screens to PNG on the JVM (ADR 0010) and mirrors them into app/pictures/, next to design/screens/.
tasks.register<Sync>("recordPictures") {
    group = "verification"
    description = "Renders the screens and mirrors the PNGs into app/pictures/, dropping any that no test produces."
    from(layout.buildDirectory.dir("pictures"))
    dependsOn(testPictures)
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
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
