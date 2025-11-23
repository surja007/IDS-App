plugins {
    kotlin("jvm")
    kotlin("plugin.serialization") version "1.9.20"
    application
}

group = "com.ids.backend"
version = "1.0.0"

application {
    mainClass.set("com.ids.backend.ApplicationKt")
}

dependencies {
    implementation(project(":shared"))
    
    // Ktor Server
    implementation("io.ktor:ktor-server-core:2.3.7")
    implementation("io.ktor:ktor-server-netty:2.3.7")
    implementation("io.ktor:ktor-server-content-negotiation:2.3.7")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.7")
    implementation("io.ktor:ktor-server-cors:2.3.7")
    implementation("io.ktor:ktor-server-call-logging:2.3.7")
    
    // Ktor Client (for external APIs)
    implementation("io.ktor:ktor-client-core:2.3.7")
    implementation("io.ktor:ktor-client-cio:2.3.7")
    implementation("io.ktor:ktor-client-content-negotiation:2.3.7")
    
    // ML Libraries
    implementation("com.github.haifengl:smile-core:3.0.2")
    implementation("com.github.haifengl:smile-kotlin:3.0.2")
    
    // Logging
    implementation("ch.qos.logback:logback-classic:1.4.14")
    
    // CSV Processing
    implementation("com.github.doyaaaaaken:kotlin-csv-jvm:1.9.2")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    
    // Testing
    testImplementation("io.ktor:ktor-server-tests:2.3.7")
    testImplementation("org.jetbrains.kotlin:kotlin-test:1.9.20")
}
