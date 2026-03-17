///////////////////////////////////////////////////////////////////////////////
//  GRADLE CONFIGURATION
///////////////////////////////////////////////////////////////////////////////
plugins {
    java
    id("com.diffplug.spotless") version "8.2.1"
    jacoco
    id("maven-publish")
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
dependencies {
    implementation("org.eclipse.keyple:keyple-common-java-api:2.0.2")
    implementation("org.eclipse.keyple:keyple-plugin-java-api:2.3.2")
    implementation("org.eclipse.keyple:keyple-util-java-lib:2.4.1")
    compileOnly("org.eclipse.keyple:keyple-plugin-pcsc-java-lib:2.6.2")
    implementation("org.slf4j:slf4j-api:1.7.32")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.11.0")
    testImplementation("org.assertj:assertj-core:3.25.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("org.slf4j:slf4j-simple:1.7.32")
}

val javaSourceLevel: String by project
val javaTargetLevel: String by project
java {
    sourceCompatibility = JavaVersion.toVersion(javaSourceLevel)
    targetCompatibility = JavaVersion.toVersion(javaTargetLevel)
    println("Compiling Java $sourceCompatibility to Java $targetCompatibility.")
    withJavadocJar()
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("paragonIdPlugin") {
            from(components["java"])
        }
    }
    repositories {
        mavenLocal()
    }
}

///////////////////////////////////////////////////////////////////////////////
//  TASKS CONFIGURATION
///////////////////////////////////////////////////////////////////////////////
spotless {
    java {
        target("src/**/*.java")
        licenseHeaderFile("${project.rootDir}/LICENSE_HEADER")
        importOrder("java", "javax", "org", "com", "")
        googleJavaFormat()
    }
}
tasks {
    test {
        useJUnitPlatform()
        finalizedBy(jacocoTestReport)
    }
    jacocoTestReport {
        dependsOn(test)
    }
    withType<Javadoc> {
        options.overview = "src/main/javadoc/overview.html"
        val dest = destinationDir
        doLast {
            copy {
                from("src/main/javadoc/stylesheet.css")
                into(dest!!)
            }
        }
    }
}
