plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    // JDBC driver for PostgreSQL (used by UserDbRepository and FriendshipDbRepository)
    implementation("org.postgresql:postgresql:42.7.7")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    // Main is in the default package, as in the previous labs
    mainClass.set("Main")
}

tasks.named<JavaExec>("run") {
    // the console menu reads from System.in; the working directory (project root) holds config.properties and data/
    standardInput = System.`in`
}