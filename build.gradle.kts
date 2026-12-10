val isPortable = project.findProperty("portable")?.toString()?.toBoolean() ?: false

plugins {
    java
    application
    id("org.javamodularity.moduleplugin") version "1.8.15"
    id("org.openjfx.javafxplugin") version "0.0.13"
    id("org.beryx.jlink") version "3.2.1"
}
group = "johnseagull"
version = "2.1.0"

repositories {
    mavenCentral()
    mavenLocal()
}
val junitVersion = "5.12.1"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    mainModule.set("johnseagull.jif")
    mainClass.set("johnseagull.jif.JifApplication")
}

javafx {
    version = "21.0.6"
    modules = listOf("javafx.controls", "javafx.fxml","javafx.swing")
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter-api:${junitVersion}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${junitVersion}")
    implementation("johnseagull:figmanager:3.0")
    implementation("com.google.code.gson:gson:2.11.0")
}

tasks.withType<Test> {
    useJUnitPlatform()
}


jlink {
    imageZip.set(layout.buildDirectory.file("/distributions/app-${javafx.platform.classifier}.zip"))
    options.set(listOf("--strip-debug", "--compress", "zip-9", "--no-header-files", "--no-man-pages"))
    launcher {
        name = "app"
    }
    jpackage {
        imageName = "JIF"
        installerName = "JIF"
        appVersion = project.version.toString()
        installerType = "exe"
        skipInstaller = isPortable

        jvmArgs = if (isPortable) {
            listOf(
                "-Dapp.portable=true",
                "-Dapp.rootDir=\$ROOTDIR"
            )
        } else {
            listOf(
                "-Dapp.portable=false"
            )
        }

        installerOptions = listOf(
            "--win-menu",
            "--win-shortcut",
            "--win-dir-chooser",
            "--win-upgrade-uuid", "9b3ee8c1-43c6-47d7-a35f-0475f23f1271"
        )
    }
}