import org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25

plugins {
	alias(libs.plugins.kotlin.jvm)
	alias(libs.plugins.kotlin.serialization)
	application

	id("io.github.ben-manes.versions") version "0.67.0"
	id("nl.littlerobots.version-catalog-update") version "1.1.2"
}

repositories {
	mavenCentral()
}

dependencies {
	implementation(libs.guava)
	implementation(libs.kotlinx.serialization.json)
	implementation(libs.gson)
	implementation(libs.json)
	implementation(libs.kotlin.reflect)
	implementation(libs.flyway.core)
	implementation(libs.flyway.database.postgresql)
	implementation(libs.postgresql)

	testImplementation(libs.kotlin.test)
	testImplementation(libs.junit.jupiter.api)
}

java {
	toolchain {
		languageVersion.set(JavaLanguageVersion.of(25))
	}
}

kotlin {
	compilerOptions {
		jvmTarget.set(JVM_25)
	}
}

application {
	mainClass.set("us.mavelo.AppKt")
}
