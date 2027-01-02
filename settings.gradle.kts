pluginManagement {
    repositories {
        mavenLocal()
        maven("https://maven.wcpe.top/repository/maven-public/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        maven("https://repo.tabooproject.org/repository/releases/") {
            content {
                includeGroup("ink.ptms.core")
                includeGroup("ink.ptms")
                includeGroup("public")
                includeGroup("paper")
                includeGroup("org.betonquest")
                includeGroup("pl.betoncraft")
                includeGroup("net.citizensnpcs")
                includeGroup("com.ticxo")
            }
        }
        maven("https://libraries.minecraft.net/") { content { includeGroup("com.mojang") } }
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        maven("https://maven.wcpe.top/repository/maven-public/")
        maven("https://repo.spongepowered.org/maven")
        mavenCentral()
    }
}

rootProject.name = "Adyeshach"

include("plugin")
include("project:common")
include("project:common-impl")
include("project:common-impl-nms")
include("project:common-impl-nms19")
include("project:common-impl-nms21")
include("project:common-impl-nms19p")
include("project:common-impl-nms20p")
include("project:module-bukkit")
include("project:compat-beton-quest")
include("project:compat-germ-engine")
include("project:compat-model-engine-v2")
include("project:compat-model-engine-v4")
include("project:module-editor")
include("project:module-language")
include("project:module-legacy-api")
