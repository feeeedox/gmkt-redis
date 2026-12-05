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

val gmodKtVersion = "62afafb"

dependencies {
    compileOnly("com.github.feeeedox.gmod-kt:gmod-kt-api:$gmodKtVersion")
    implementation(files("/mnt/externe_ssd/Development/projects/backend/gmod-kt-core/gmod-kt-utils/build/libs/gmod-kt-utils.jar"))
    implementation("io.lettuce:lettuce-core:7.9.0.RELEASE")
}

kotlin {
    jvmToolchain(21)
}

tasks.jar {
    manifest.attributes("Gmod-Module-Class" to "ovh.fedox.redis.RedisModule")
}

tasks.shadowJar {
    archiveFileName.set("${project.name}.jar")
    dependencies {
        exclude(dependency("org.jetbrains.kotlin:kotlin-stdlib:.*"))
    }
}

tasks.register<Sync>("stageDemo") {
    group = "build"
    description = "Stage the gmod-kt examples for a Garry's Mod server"
    dependsOn(tasks.named("shadowJar"))
    into(layout.buildDirectory.dir("dist/garrysmod"))
    from(tasks.named("shadowJar")) { into("kotlin/modules") }
//    from("examples/gmod_kt_redis_thread_test.lua") { into("lua") }
}
