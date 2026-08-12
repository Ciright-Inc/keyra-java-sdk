plugins {
    `java-library`
    `maven-publish`
    signing
}

import java.net.HttpURLConnection
import java.net.URI
import java.util.Base64

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(11))
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
}

repositories {
    mavenCentral()
}

val jacksonVersion = "2.18.2"

dependencies {
    api("com.fasterxml.jackson.core:jackson-databind:$jacksonVersion")
    api("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:$jacksonVersion")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.wiremock:wiremock-standalone:3.10.0")
    testImplementation("org.assertj:assertj-core:3.27.3")
}

tasks.test {
    useJUnitPlatform()
}

tasks.javadoc {
    options {
        (this as StandardJavadocDocletOptions).apply {
            addStringOption("Xdoclint:none", "-quiet")
            encoding = "UTF-8"
            charSet = "UTF-8"
        }
    }
}

tasks.jar {
    manifest {
        attributes(
            "Implementation-Title" to "Keyra Java SDK",
            "Implementation-Version" to project.version,
        )
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = project.group.toString()
            artifactId = rootProject.name
            from(components["java"])
            pom {
                name.set("Keyra Java SDK")
                description.set("Server-side JVM client for Keyra authorize/verify APIs.")
                url.set("https://github.com/Ciright-Inc/keyra-java-sdk")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        name.set("Keyra")
                        organization.set("Ciright")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/Ciright-Inc/keyra-java-sdk.git")
                    developerConnection.set("scm:git:ssh://github.com:Ciright-Inc/keyra-java-sdk.git")
                    url.set("https://github.com/Ciright-Inc/keyra-java-sdk")
                }
            }
        }
    }
    repositories {
        maven {
            name = "sonatype"
            val releasesUrl = uri("https://ossrh-staging-api.central.sonatype.com/service/local/staging/deploy/maven2/")
            val snapshotsUrl = uri("https://central.sonatype.com/repository/maven-snapshots/")
            url = if (version.toString().endsWith("SNAPSHOT")) snapshotsUrl else releasesUrl
            credentials {
                username = findProperty("sonatypeUsername") as String? ?: System.getenv("SONATYPE_USERNAME")
                password = findProperty("sonatypePassword") as String? ?: System.getenv("SONATYPE_PASSWORD")
            }
        }
    }
}

signing {
    val signingKey = findProperty("signingKey") as String? ?: System.getenv("SIGNING_KEY")
    val signingPassword = findProperty("signingPassword") as String? ?: System.getenv("SIGNING_PASSWORD")
    if (signingKey != null && signingPassword != null) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(publishing.publications["maven"])
    }
}

// Gradle maven-publish only PUTs files; Central Portal needs a follow-up POST to show deployments.
// https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/
tasks.register("finalizeSonatypeDeployment") {
    onlyIf { !version.toString().endsWith("SNAPSHOT") }
    doLast {
        val username =
            findProperty("sonatypeUsername") as String?
                ?: System.getenv("SONATYPE_USERNAME")
                ?: error("Sonatype credentials required (sonatypeUsername / SONATYPE_USERNAME)")
        val password =
            findProperty("sonatypePassword") as String?
                ?: System.getenv("SONATYPE_PASSWORD")
                ?: error("Sonatype credentials required (sonatypePassword / SONATYPE_PASSWORD)")
        val namespace = project.group.toString()
        val token = Base64.getEncoder().encodeToString("$username:$password".toByteArray(Charsets.UTF_8))
        val url =
            URI("https://ossrh-staging-api.central.sonatype.com/manual/upload/defaultRepository/$namespace")
                .toURL()
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = 60_000
        conn.readTimeout = 120_000
        val code = conn.responseCode
        if (code !in 200..299) {
            val body =
                (conn.errorStream ?: conn.inputStream)?.bufferedReader()?.readText().orEmpty()
            error("finalizeSonatypeDeployment failed: HTTP $code — $body")
        }
        logger.lifecycle(
            "Sonatype deployment finalized for namespace $namespace — open https://central.sonatype.com/publishing/deployments")
    }
}

tasks.named("publishMavenPublicationToSonatypeRepository") {
    finalizedBy("finalizeSonatypeDeployment")
}
