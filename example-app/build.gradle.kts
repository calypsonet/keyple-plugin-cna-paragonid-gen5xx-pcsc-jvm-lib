///////////////////////////////////////////////////////////////////////////////
//  GRADLE CONFIGURATION
///////////////////////////////////////////////////////////////////////////////
plugins {
  java
  application
  id("com.diffplug.spotless") version "8.2.1"
}

///////////////////////////////////////////////////////////////////////////////
//  APP CONFIGURATION
///////////////////////////////////////////////////////////////////////////////
repositories {
  mavenLocal()
  maven(url = "https://repo.eclipse.org/service/local/repositories/maven_central/content")
  mavenCentral()
  maven(url = "https://oss.sonatype.org/content/repositories/snapshots")
}

spotless {
  java {
    target("src/**/*.java")
    licenseHeaderFile("${project.projectDir}/../LICENSE_HEADER")
    importOrder("java", "javax", "org", "com", "")
    googleJavaFormat()
  }
}

dependencies {
  // Keyple BOM – manages versions of all Keyple / Keypop artifacts
  implementation(platform("org.eclipse.keyple:keyple-java-bom:2026.03.16"))

  // Keypop APIs
  implementation("org.eclipse.keypop:keypop-reader-java-api")
  implementation("org.eclipse.keypop:keypop-calypso-card-java-api")
  implementation("org.eclipse.keypop:keypop-calypso-crypto-legacysam-java-api")
  implementation("org.eclipse.keypop:keypop-genericcard-jvm-api")

  // Keyple core
  implementation("org.eclipse.keyple:keyple-common-java-api")
  implementation("org.eclipse.keyple:keyple-util-java-lib")
  implementation("org.eclipse.keyple:keyple-service-java-lib")

  // Calypso card extension
  implementation("org.eclipse.keyple:keyple-card-calypso-java-lib")
  implementation("org.eclipse.keyple:keyple-card-calypso-crypto-legacysam-java-lib")

  // Generic card extension – allows sending raw APDUs without the Calypso layer
  implementation("org.eclipse.keyple:keyple-card-generic-java-lib")

  // Standard PC/SC plugin – manages the contactless interface of the Gen5xx reader
  implementation("org.eclipse.keyple:keyple-plugin-pcsc-java-lib")

  // Paragon ID Gen5xx plugin – manages the SAM slots of the Gen5xx reader
  // Prerequisites: run `./gradlew publishToMavenLocal` in the parent project first
  implementation(
      "org.calypsonet.keyple:keyple-plugin-cna-paragonid-gen5xx-pcsc-jvm-lib:1.0.0-SNAPSHOT") {
        isChanging = true
      }

  // Logging
  implementation("org.slf4j:slf4j-simple:1.7.32")
}

val javaSourceLevel: String by project
val javaTargetLevel: String by project

java {
  sourceCompatibility = JavaVersion.toVersion(javaSourceLevel)
  targetCompatibility = JavaVersion.toVersion(javaTargetLevel)
  println("Compiling Java $sourceCompatibility to Java $targetCompatibility.")
}

application {
  mainClass.set(
      "org.calypsonet.keyple.example.card.calypso.paragonidgen5xx.Main_CardAuthentication_ParagonIDGen5xx")
}

tasks.register<JavaExec>("runRawTest") {
  group = "application"
  description = "Send raw SAM APDUs while NFC channel is open (SEM_TIMEOUT reproduction test)"
  classpath = sourceSets["main"].runtimeClasspath
  mainClass.set(
      "org.calypsonet.keyple.example.card.calypso.paragonidgen5xx.Main_RawSamApdu_ParagonIDGen5xx")
}

tasks.register<JavaExec>("runHotPlug") {
  group = "application"
  description =
      "Observe PC/SC reader connections/disconnections and refresh the Paragon ID plugin accordingly"
  classpath = sourceSets["main"].runtimeClasspath
  mainClass.set(
      "org.calypsonet.keyple.example.card.calypso.paragonidgen5xx.Main_HotPlug_ParagonIDGen5xx")
  standardInput = System.`in`
}
