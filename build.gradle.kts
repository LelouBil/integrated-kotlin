import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.2.0"
    id("com.google.devtools.ksp") version "2.2.0-2.0.2"
}

group = "net.leloubil"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    implementation(kotlin("reflect"))
    ksp(project(":ksp-shorthand"))
}

tasks.compileKotlin{
    dependsOn(tasks.named("kspKotlin"))
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
    compilerOptions{
        freeCompilerArgs.add("-Xcontext-parameters")
        freeCompilerArgs.add("-XXLanguage:+WhenGuards")
    }
}
