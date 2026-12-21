plugins { java }

// Project Zomboid 42.23 loads Java 25 bytecode.
tasks.withType<JavaCompile>().configureEach { options.release = 25 }

val identity by lazy { BuildIdentity.read(providers) }
version = identity.version()
repositories { mavenCentral() }
dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
tasks.test { useJUnitPlatform() }

val main = sourceSets.main.get()
val game = providers.environmentVariable("PZ_JAVA").orNull?.let {
    files("$it/projectzomboid.jar", "$it/ZombieBuddy.jar")
}
// CI has no game installation. Only API doubles are needed before main compiles.
if (game == null) {
    val api = sourceSets.create("testApi") {
        java.srcDir("src/test/java")
        java.include("zombie/**", "me/zed_0xff/**")
    }
    main.compileClasspath += api.output
} else {
    main.compileClasspath += game
}

val replay = sourceSets.create("replay") {
    java.srcDir("src/test/replay")
    compileClasspath += main.output + (game ?: files())
}
tasks.register<JavaExec>("replaySave") {
    classpath = replay.output + files(tasks.jar) + (game ?: files())
    mainClass = "io.github.fopwoc.pzbasementsfix.Replay"
    systemProperty("user.home", layout.buildDirectory.dir("replay").get().asFile.absolutePath)
    doFirst {
        require(game != null) { "PZ_JAVA is required" }
        args(System.getenv("BASEMENT_SAVE") ?: error("Missing BASEMENT_SAVE"),
            System.getenv("EXPECTED_REPAIRS") ?: error("Missing EXPECTED_REPAIRS"))
    }
}

if (providers.environmentVariable("BASEMENT_SAVE").isPresent) {
    tasks.check { dependsOn("replaySave") }
}

val writeIdentity = tasks.register<WriteProperties>("writeIdentity") {
    destinationFile = layout.buildDirectory.file("metadata/identity")
    property("version", identity.version())
    property("build", identity.build())
    property("commit", identity.commit())
}
val modId = project.name
val binary = tasks.jar.flatMap { it.archiveFile }
val tested = providers.environmentVariable("TESTED_JAR").orNull?.let { file(it) }
val releaseFiles = tasks.register<Sync>("releaseFiles") {
    dependsOn(tasks.check)
    into(layout.buildDirectory.dir("payload"))
    from(binary) { rename { "$modId.jar" } }
    if (tested != null) {
        inputs.file(tested)
        val signature = file("$tested.zbs")
        inputs.file(signature)
        doFirst {
            check(tested.readBytes().contentEquals(binary.get().asFile.readBytes())) {
                "Signed JAR does not match this build"
            }
        }
        from(signature) { rename { "$modId.jar.zbs" } }
    }
}

// Only runtime files and the patch source belong in the game directory.
val mod = tasks.register<Sync>("stageMod") {
    into(layout.buildDirectory.dir("mod/$modId"))
    from("common") { into("common") }
    into("42") {
        from("42/mod.info") {
            val label = project.version.toString()
            inputs.property("modVersion", label)
            filter { line -> if (line == "id=$modId") "$line\nmodversion=$label" else line }
        }
        from(writeIdentity)
        from("COPYRIGHT", "LICENSE", "THIRD_PARTY.md")
        from(main.allJava) { into("src") }
        from(releaseFiles) { into("media/java") }
    }
}
val workshop = tasks.register<Sync>("stageWorkshop") {
    into(layout.buildDirectory.dir("workshop"))
    from(mod) { into("Contents/mods/$modId") }
    from("workshop.txt")
    from("common/poster.png") { rename { "preview.png" } }
}
val modZip = tasks.register<Zip>("modZip") {
    archiveClassifier = "mod"
    from(mod) { into(modId) }
}
val workshopZip = tasks.register<Zip>("workshopZip") {
    archiveClassifier = "workshop"
    from(workshop)
}
java.withSourcesJar()
tasks.assemble { dependsOn(modZip, workshopZip) }
