plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

dependencies {
    // JDBC driver for PostgreSQL (used by the *DbRepository classes)
    implementation("org.postgresql:postgresql:42.7.7")
}

javafx {
    version = "21.0.5"
    modules = listOf("javafx.controls", "javafx.fxml")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    // the module declared in src/main/java/module-info.java and the class with main
    mainModule.set("lab7map")
    mainClass.set("app.StartApplication")
}