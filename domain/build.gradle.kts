plugins {
    alias(libs.plugins.kotlin.jvm)
    jacoco
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xjdk-release=17")
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
}

tasks.test {
    // The shared cases are an input: a changed case reruns the tests.
    val contract = rootProject.layout.projectDirectory.dir("contract")
    inputs.dir(contract).withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports { csv.required = true }
}

tasks.withType<JavaCompile>().configureEach { options.release = 17 }
