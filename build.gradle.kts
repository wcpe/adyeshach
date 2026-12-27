import io.izzel.taboolib.gradle.*
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    java
    id("top.wcpe.taboolib") version "3.0.0-SNAPSHOT" apply false
    id("org.jetbrains.kotlin.jvm") version "2.3.21" apply false
}

val taboolibRuntimeVersion = providers.gradleProperty("taboolibVersion")
    .orElse("6.4.0")
    .get()

subprojects {
    apply<JavaPlugin>()
    apply(plugin = "top.wcpe.taboolib")
    apply(plugin = "org.jetbrains.kotlin.jvm")

    configure<TabooLibExtension> {
        subproject = true
        env {
            install(Basic, Database, Kether, Metrics, XSeries, CommandHelper)
            install(Bukkit, BukkitUI, BukkitNavigation, BukkitUtil, BukkitHook)
            install(BukkitNMSUtil)
            install(MinecraftEffect, MinecraftChat)
            install(BukkitNMSDataSerializer)
            repoTabooLib = "https://maven.wcpe.top/repository/maven-public/"
        }
        version {
            taboolib = taboolibRuntimeVersion
            coroutines = "1.8.1"
        }
    }
    repositories {
        mavenLocal()
        maven { url = uri("https://repo.spongepowered.org/maven") }
        mavenCentral()
    }
    dependencies {
        compileOnly(kotlin("stdlib"))
        // server
        compileOnly("ink.ptms.core:v11604:11604")
        compileOnly("ink.ptms:nms-all:1.0.0")
        compileOnly("com.google.code.gson:gson:2.8.5")
        compileOnly("com.google.guava:guava:21.0")
        // include
        compileOnly("com.eatthepath:fast-uuid:0.2.0")
        compileOnly("org.spongepowered:math:2.0.1")
        // download
        compileOnly("com.github.ben-manes.caffeine:caffeine:2.9.3")
    }
    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
    }
    tasks.withType<KotlinJvmCompile> {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_1_8)
            freeCompilerArgs.addAll("-Xjvm-default=all", "-Xextended-compiler-checks")
        }
    }
    configure<JavaPluginConvention> {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

gradle.buildFinished {
    buildDir.deleteRecursively()
}
