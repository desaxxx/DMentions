plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenCentral()
    maven("https://desaxxx.github.io/maven/") // loom and xconfig
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.tcoded.com/releases")
    maven("https://repo.essentialsx.net/releases/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("net.luckperms:api:5.4")
    compileOnly("net.essentialsx:EssentialsX:2.21.2") {
        isTransitive = false
    }
    implementation("org.bstats:bstats-bukkit:3.2.1")
    implementation("com.tcoded:FoliaLib:0.5.1")
    implementation("com.zaxxer:HikariCP:7.1.0") {
        exclude("org.slf4j") // use Papers
    }

    implementation("dev.dash:loom:0.3.1")
    implementation("dev.yoshi:xconfig:0.7.1")

    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3")
    testRuntimeOnly("org.xerial:sqlite-jdbc:3.54.1.0")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter:2.0.5")
    testImplementation("org.testcontainers:testcontainers-mysql:2.0.5")
    testImplementation("org.testcontainers:testcontainers-mariadb:2.0.5")
    testRuntimeOnly("com.mysql:mysql-connector-j:26.10.0")
    testRuntimeOnly("org.mariadb.jdbc:mariadb-java-client:3.5.11")
    testImplementation(platform("org.junit:junit-bom:6.0.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks.shadowJar {
    archiveClassifier.set("")
    relocate("org.bstats", "dev.dash.dmentions.lib.bstats")
    relocate("com.tcoded.folialib", "dev.dash.dmentions.lib.folialib")
    relocate("com.zaxxer.hikari", "dev.dash.dmentions.lib.hikari")

    relocate("dev.dash.loom", "dev.dash.dmentions.lib.loom")
    // loom's own dependencies, so another plugin's copy cannot clash with ours
    relocate("dev.dash.itemstack", "dev.dash.dmentions.lib.itemstack")
    relocate("dev.dash.common", "dev.dash.dmentions.lib.common")
    relocate("dev.yoshi.xconfig", "dev.dash.dmentions.lib.xconfig")
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    test {
        useJUnitPlatform()
        // keep the test suite off the network: every plugin load would ask Modrinth otherwise
        systemProperty("dmentions.skipUpdateCheck", "true")
        // tests run on the plain classes; the shadow jar relocates bStats
        systemProperty("bstats.relocatecheck", "false")
    }

    // the license travels inside every jar, so a jar shared on its own still carries it
    withType<Jar>().configureEach {
        from(layout.projectDirectory) {
            include("COPYING", "COPYING.LESSER")
            into("META-INF")
        }
    }

    // DefaultFilesGeneratorTest fails when the committed files fall behind the keys
    register<JavaExec>("generateDefaultFiles") {
        group = "dmentions"
        description = "Writes config.yml and lang/en-US.yml into src/main/resources from the XConfig keys."
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass = "dev.dash.dmentions.tools.DefaultFilesGenerator"
        args(layout.projectDirectory.dir("src/main/resources").asFile.path)
    }

    processResources {
        val props = mapOf("version" to version)
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
