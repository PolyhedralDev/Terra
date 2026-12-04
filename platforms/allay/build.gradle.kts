import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

repositories {
    maven("https://www.jetbrains.com/intellij-repository/releases/") {
        content {
            includeGroup("com.jetbrains.intellij.java")
        }
    }
    maven("https://repo.opencollab.dev/maven-releases/")
    maven("https://repo.opencollab.dev/maven-snapshots/")
    maven("https://storehouse.okaeri.eu/repository/maven-public/") {
        content {
            includeGroup("eu.okaeri")
        }
    }
    ivy {
        url = uri("https://github.com/")
        patternLayout {
            artifact("[organisation]/[module]/releases/download/[revision]/[artifact].[ext]")
        }
        metadataSources {
            artifact()
        }
        content {
            includeGroup("GeyserMC")
        }
    }
    ivy {
        url = uri("https://raw.githubusercontent.com/")
        patternLayout {
            artifact("[organisation]/[revision]/[artifact].([ext])")
            setM2compatible(true)
        }
        metadataSources {
            artifact()
        }
        content {
            includeGroup("misode.mcmeta")
        }
    }
}

val geyserMappings = configurations.register("geyserMappings") {
    isCanBeConsumed = false
}

val mcmeta = configurations.register("mcmeta") {
    isCanBeConsumed = false
}

val allayServer = configurations.register("allayServer") {
    isCanBeConsumed = false
}

dependencies {
    shadedApi(project(":common:implementation:base"))

    implementation("com.google.code.gson:gson:${Versions.Allay.gson}")

    compileOnly("org.allaymc.allay:api:${Versions.Allay.api}")
    allayServer("org.allaymc.allay:server:${Versions.Allay.server}")

    geyserMappings("GeyserMC:mappings-generator:${Versions.Allay.mappingsGeneratorRelease}") {
        artifact {
            name = "mappings-v${Versions.Allay.mappingsGeneratorVersion}-full"
            type = "zip"
            extension = "zip"
        }
    }

    mcmeta("misode.mcmeta:blocks/data:${Versions.Allay.mcmeta}@json")
}

tasks.processResources {
    from(geyserMappings.map { conf ->
        zipTree(conf.singleFile).matching {
            include("mappings/biomes.json", "mappings/items.json", "data/blocks_debug.json")
        }
    }) {
        eachFile {
            path = when (name) {
                "biomes.json" -> "mapping/biomes.json"
                "items.json" -> "mapping/items.json"
                "blocks_debug.json" -> "mapping/blocks.json"
                else -> path
            }
        }
        includeEmptyDirs = false
    }
    from(mcmeta) {
        rename("data-(.*)\\.json", "je_blocks.json")
    }
}

val runServer = tasks.register<JavaExec>("runServer") {
    group = "allay"
    description = "Runs an Allay server with the Terra plugin installed."
    dependsOn("shadowJar")

    val runDir = layout.projectDirectory.dir("run").asFile
    workingDir = runDir
    classpath(allayServer)
    mainClass.set("org.allaymc.server.Allay")
    standardInput = System.`in`
    jvmArgs("-Dfile.encoding=UTF-8", "-Xms8G", "-Xmx8G", "-XX:+UseZGC")
}

gradle.projectsEvaluated {
    val shadowJarFile = tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    runServer.configure {
        val runDir = layout.projectDirectory.dir("run").asFile
        doFirst {
            val pluginsDir = runDir.resolve("plugins")
            pluginsDir.mkdirs()
            pluginsDir.listFiles { file ->
                file.name.startsWith("Terra-allay-") && file.name.endsWith(".jar")
            }?.forEach { it.delete() }
            val jarFile = shadowJarFile.get().asFile
            jarFile.copyTo(pluginsDir.resolve(jarFile.name), overwrite = true)
        }
    }
}
