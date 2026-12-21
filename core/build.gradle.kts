plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("io.github.youndie.sborka.kmp")
    id("io.github.youndie.sborka.lint")
    // Mutation testing (kaputt, through sborka): nothing is instrumented until `mutationTest` is
    // named; then the lines changed since origin/main are. docs/README.md, «Mutation testing».
    id("io.github.youndie.sborka.mutation")
    id("io.github.youndie.sborka.publish")
}

kotlin {
    // The three that matter: `jvm` because the Gradle plugin runs there, and the two native ones
    // because the CLI ships as a binary and because a Mach-O fixture cannot be built anywhere else.
    jvm()
    linuxX64()
    macosArm64()

    sourceSets {
        commonMain.dependencies {
            // `api`, because the serialisation types are in this module's public surface whether or not
            // that was intended: every `@Serializable` class hands out a `KSerializer` through its
            // generated `serializer()`, and `ReportDocument.JSON` is a `Json` on purpose - a consumer
            // reading a report wants the configuration that wrote it. Declared as `implementation`,
            // all of that compiles, tests and publishes green, and fails in someone else's build with
            // "Cannot access class". proba said so of the second published version.
            api(libs.kotlinx.serialization.json)
        }
        // `kotlin-test` is not declared here: `io.github.youndie.sborka.kmp` puts it on commonTest,
        // version-managed by the Kotlin plugin, and a second constraint on the same module makes the
        // metadata compilation resolve neither.
    }
}

// The same repository the plugin publishes into, so a TestKit project can resolve razves by
// coordinate: the plugin's POM names `core` as a dependency, and a repository holding only the
// plugin would fail to resolve it.
publishing {
    repositories {
        maven {
            name = "testRepository"
            url =
                project(":gradle-plugin")
                    .layout.buildDirectory
                    .dir("test-repository")
                    .get()
                    .asFile
                    .toURI()
        }
    }
}

// The real-binary checks need a subject, and a subject is 15-40 MB and belongs to another
// repository, so it is named from the outside rather than committed. An environment variable does
// not reach a Gradle test JVM on its own - the daemon's environment is whatever started it, which
// is rarely the shell that typed the command - so both spellings are turned into system properties
// here:
//
//   ./gradlew :core:jvmTest -PRAZVES_ELF_SUBJECT=../shildik/.../shildik.kexe
//
// Absent, the tests skip themselves by name rather than passing quietly.
tasks.withType<Test>().configureEach {
    for (key in listOf("RAZVES_ELF_SUBJECT", "RAZVES_MACHO_SUBJECT", "RAZVES_KLIB_DIR")) {
        val value = providers.gradleProperty(key).orNull ?: providers.environmentVariable(key).orNull
        if (value != null) systemProperty(key, value)
    }
}
