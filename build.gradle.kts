import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    java
    application
    alias(libs.plugins.kotlin.jvm)
}

repositories {
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
        freeCompilerArgs.add("-Xjspecify-annotations=strict")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
    options.encoding = "UTF-8"
}

dependencies {
    implementation(libs.jspecify)
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.jdk8)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

application {
    mainClass.set("ua.kpi.comsys.java.HybridApp")
}

tasks.test {
    useJUnitPlatform()
}
