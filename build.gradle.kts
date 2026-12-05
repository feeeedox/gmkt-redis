import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    kotlin("jvm") version "2.4.21"
    id("com.gradleup.shadow") version "9.6.1"
}

group = "ovh.fedox"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
    maven { url = uri("https://oss.sonatype.org/content/repositories/snapshots/") }
}

val gmodKtVersion = "0.4.0"

dependencies {
    compileOnly("com.github.feeeedox.gmod-kt:gmod-kt-api:$gmodKtVersion")

    implementation("com.github.feeeedox.gmod-kt:gmod-kt-utils:$gmodKtVersion")
    implementation("io.lettuce:lettuce-core:7.9.0.RELEASE")
}

kotlin {
    jvmToolchain(21)
}

tasks.jar {
    archiveFileName.set("${project.name}.jar")

    manifest.attributes(
        "Gmod-Module-Class" to "ovh.fedox.redis.RedisModule"
    )
}

tasks.shadowJar {
    enabled = false
}

val dependenciesJar = tasks.register<ShadowJar>("dependenciesJar") {
    group = "build"
    description = "Package runtime dependencies into a separate JAR"

    archiveFileName.set("dependencies.jar")

    configurations = project.configurations.runtimeClasspath.map {
        listOf(it)
    }

    dependencies {
        exclude(dependency("org.jetbrains.kotlin:kotlin-stdlib.*:.*"))
    }

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    filesMatching("META-INF/services/**") {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    mergeServiceFiles()

    filesMatching("META-INF/io.netty.versions.properties") {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    append("META-INF/io.netty.versions.properties")

    exclude(
        "META-INF/*.SF",
        "META-INF/*.DSA",
        "META-INF/*.RSA",
        "module-info.class",
        "META-INF/versions/**/module-info.class"
    )
}

val stageModule = tasks.register<Sync>("stageModule") {
    group = "build"
    description = "Stage the module and its runtime dependencies"

    into(layout.buildDirectory.dir("dist/garrysmod"))

    from(tasks.jar) {
        into("kotlin/modules")
    }

    from(dependenciesJar) {
        into("kotlin/modules/${project.name}/lib")
    }
}

val releaseZip = tasks.register<Zip>("releaseZip") {
    group = "distribution"
    description = "Package the module for distribution"

    archiveFileName.set("${project.name}.zip")
    destinationDirectory.set(layout.buildDirectory.dir("releases"))

    from(stageModule) {
        into("garrysmod")
    }

    from("INSTALL.txt")
}

tasks.build {
    dependsOn(stageModule)
}