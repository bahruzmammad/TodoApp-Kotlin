plugins {
    kotlin("jvm")
    application
    alias(libs.plugins.jetbrains.kotlin.plugin.serialization)
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.example.backend.ApplicationKt")
}

dependencies {
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.logback.classic)
}
