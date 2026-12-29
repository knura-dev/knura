// Crypto and NTAG 424 DNA logic. No third-party runtime dependencies: JDK only.
// Published to Maven Central as io.knura:knura-core (see docs/publishing.md).
plugins {
    `java-library`
    // FakeNtag424, a simulated tag, shared with the other modules' tests.
    `java-test-fixtures`
    id("com.vanniktech.maven.publish") version "0.37.0"
}

dependencies {
    // Test only: reads back the QR codes QrCode draws.
    testImplementation("com.google.zxing:core:3.6.0")
}

// The simulated tag is for Knura's own tests: keep it out of the published library.
val javaComponent = components["java"] as AdhocComponentWithVariants
javaComponent.withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
javaComponent.withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }
afterEvaluate {
    configurations.findByName("testFixturesSourcesElements")?.let { javaComponent.withVariantsFromConfiguration(it) { skip() } }
}

mavenPublishing {
    // Uploads to the Central Portal and waits there: a person presses Publish at
    // central.sonatype.com, because a version on Maven Central can never be changed or removed.
    publishToMavenCentral(automaticRelease = false)
    // Signs only when a key is given (CI secrets), so publishToMavenLocal works without one.
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }
    coordinates("io.knura", "knura-core", version.toString())
    pom {
        name.set("knura-core")
        description.set("Verify NTAG 424 DNA taps (SUN/SDM), manage per-tag keys and set up tags. JDK only, no dependencies.")
        inceptionYear.set("2026")
        url.set("https://knura.io")
        licenses {
            license {
                name.set("Apache-2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("knura-dev")
                name.set("Knura")
                url.set("https://github.com/knura-dev")
            }
        }
        scm {
            url.set("https://github.com/knura-dev/knura")
            connection.set("scm:git:https://github.com/knura-dev/knura.git")
            developerConnection.set("scm:git:ssh://git@github.com/knura-dev/knura.git")
        }
    }
}
