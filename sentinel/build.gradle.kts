plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.dokka)
    `maven-publish`
    signing
}

group = property("GROUP").toString()
version = property("VERSION_NAME").toString()

kotlin {
    explicitApi()
    applyDefaultHierarchyTemplate()

    androidTarget {
        publishLibraryVariants("release")
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Sentinel"
            isStatic = true
        }
    }

    js(IR) {
        browser {
            commonWebpackConfig {
                cssSupport { enabled.set(true) }
            }
        }
        binaries.executable()
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(compose.runtime)
            implementation(compose.foundation) // For UI components if needed
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.lifecycle.runtime)
        }
    }
}

android {
    namespace = "in.sitharaj.sentinel"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// ==================== Publishing Configuration ====================

val javadocJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
    from(tasks.named("dokkaHtml"))
}

publishing {
    publications.withType<MavenPublication> {
        artifact(javadocJar)
        
        pom {
            name.set("Sentinel")
            description.set("Enterprise-grade Kotlin Multiplatform Permissions Library")
            url.set("https://github.com/sitharaj88/sentinel-kmp")
            
            licenses {
                license {
                    name.set("Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            
            developers {
                developer {
                    id.set("sitharaj88")
                    name.set("Sitharaj Seenivasan")
                    email.set("sitharaj88@gmail.com")
                }
            }
            
            scm {
                url.set("https://github.com/sitharaj88/sentinel-kmp")
                connection.set("scm:git:git://github.com/sitharaj88/sentinel-kmp.git")
                developerConnection.set("scm:git:ssh://github.com:sitharaj88/sentinel.git")
            }
        }
    }
    
    repositories {
        maven {
            name = "LocalStaging"
            url = uri(layout.buildDirectory.dir("staging-deploy"))
        }
    }
}

signing {
    // Uses GPG keys from gradle.properties or environment variables
    // Required properties: signing.keyId, signing.password, signing.secretKeyRingFile
    // OR environment: ORG_GRADLE_PROJECT_signingKeyId, ORG_GRADLE_PROJECT_signingPassword, ORG_GRADLE_PROJECT_signingKey
    val signingKeyId: String? by project
    val signingKey: String? by project
    val signingPassword: String? by project
    
    if (signingKeyId != null && signingKey != null && signingPassword != null) {
        useInMemoryPgpKeys(signingKeyId, signingKey, signingPassword)
    }
    
    sign(publishing.publications)
}

// Generate bundle zip for manual upload to central.sonatype.com
val zipBundle by tasks.registering(Zip::class) {
    dependsOn(tasks.withType<PublishToMavenRepository>().matching { it.name.contains("LocalStaging") })
    from(layout.buildDirectory.dir("staging-deploy"))
    archiveFileName.set("sentinel-bundle.zip")
    destinationDirectory.set(layout.buildDirectory.dir("bundle"))
}

tasks.withType<AbstractPublishToMaven>().configureEach {
    dependsOn(tasks.withType<Sign>())
}
