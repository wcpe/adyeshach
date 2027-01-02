import io.izzel.taboolib.gradle.*
import java.util.jar.JarFile
import org.gradle.api.attributes.java.TargetJvmVersion

plugins {
    `maven-publish`
}

// 装配时允许加载 NMS 1.21 的 Java 17 变体。其余适配模块仍保留原 Java 8 字节码。
configurations.matching { it.name.endsWith("Classpath") }.configureEach {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 17)
}

taboolib {
    plugin {
        name = rootProject.name
        authors("IzzelAliz", "坏黑", "Arasple", "zhanshi123")
        dependencies {
            optional("Zaphkiel", "Citizens", "ServerNPC", "ModelEngine", "BetonQuest")
        }
    }
    embedProjects(
        ":project:common",
        ":project:common-impl",
        ":project:common-impl-nms",
        ":project:common-impl-nms19",
        ":project:common-impl-nms21",
        ":project:common-impl-nms19p",
        ":project:common-impl-nms20p",
        ":project:module-bukkit",
        ":project:compat-beton-quest",
        ":project:compat-germ-engine",
        ":project:compat-model-engine-v2",
        ":project:compat-model-engine-v4",
        ":project:module-editor",
        ":project:module-language",
        ":project:module-legacy-api",
    )
    packaging(PackagingMode.SHARED, PackagingMode.EMBEDDED)
    artifacts {
        shared { classifier = "shared" }
        embedded { classifier = "embedded" }
    }
    // asm
    relocate("org.objectweb.asm.", "org.objectweb.asm9.")
    // include
    relocate("com.eatthepath.uuid.", "ink.ptms.adyeshach.taboolib.library.uuid.")
    relocate("org.spongepowered.math.", "ink.ptms.adyeshach.taboolib.library.math.")
    // download
    // relocate("org.mongodb.", "org.mongodb_3_12_11.")
    relocate("com.github.benmanes.caffeine.", "com.github.benmanes.caffeine_2_9_3.")
}

dependencies {
    taboo("com.eatthepath:fast-uuid:0.2.0")
    taboo("org.spongepowered:math:2.0.1")
}

tasks.jar { archiveBaseName.set(rootProject.name) }

val allSources = tasks.register<Jar>("allSources") {
    archiveBaseName.set(rootProject.name)
    archiveClassifier.set("sources")
    rootProject.subprojects.forEach { from(it.sourceSets["main"].allSource) }
}

publishing {
    repositories {
        mavenLocal()
        maven {
            name = "wcpe"
            val repo = if (project.version.toString().endsWith("-SNAPSHOT")) "maven-snapshots" else "maven-releases"
            url = uri("https://maven.wcpe.top/repository/$repo/")
            credentials(PasswordCredentials::class)
            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }
    publications {
        // API 发布配置
        create<MavenPublication>("api") {
            groupId = "ink.ptms.adyeshach"
            artifactId = "api"
            artifact(tasks.jar) { classifier = null }
            // 添加 sources jar
            artifact(allSources) {
                classifier = "sources"
            }
        }
    }
}

// 两种制品均须携带完整业务模块。即使描述文件与框架入口正确，空壳插件也必须阻断发布。
tasks.named<VerifyTabooLibPackaging>("verifyTabooLibPackaging") {
    doLast {
        val verification = this as VerifyTabooLibPackaging
        val required = listOf(
            "core/entity/EntityInstance",
            "impl/DefaultAdyeshachEntityTypeRegistry",
            "impl/nms/DefaultMinecraftHelper",
            "impl/nms/specific/NMS19Impl",
            "impl/nms/specific/NMS19pImpl",
            "impl/nms/specific/NMS20pImpl",
            "impl/nms/specific/NMS21Impl",
            "compat/betonquest/BetonQuest",
            "compat/germengine/ActionGermEngine",
            "compat/modelengine2/DefaultModelEngine",
            "compat/modelengine4/DefaultModelEngine",
            "module/bukkit/AdyeshachPlugin",
            "module/editor/EditPanel",
            "module/lang/DefaultAdyeshachLanguage",
            "common/util/serializer/Serializer",
        )
        for (archive in listOf(verification.sharedJar, verification.embeddedJar)) {
            JarFile(archive.get().asFile).use { jar ->
                required.forEach { name ->
                    checkNotNull(jar.getJarEntry("ink/ptms/adyeshach/$name.class")) {
                        "Adyeshach 缺少模块入口 $name"
                    }
                }
            }
        }
    }
}
