plugins {
    id("net.fabricmc.fabric-loom") version "1.15.5"
    java
}

group = providers.gradleProperty("mod_group").get()
version = "${providers.gradleProperty("mod_version").get()}+bta-${providers.gradleProperty("bta_version").get()}"
base.archivesName = providers.gradleProperty("mod_name")

loom {
    customMinecraftMetadata.set(
        "https://downloads.betterthanadventure.net/bta-client/release/v${providers.gradleProperty("bta_version").get()}/manifest.json"
    )
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.thesignalumproject.net/infrastructure")
    maven("https://maven.thesignalumproject.net/releases")
}

dependencies {
    minecraft("::${providers.gradleProperty("bta_version").get()}")
    implementation(files("../e4steam-main/e4bta/libs/fabric-loader-${providers.gradleProperty("fabric_loader_version").get()}.jar"))
    val e4btaJar = files("../e4steam-main/e4bta/build/libs/e4BTA-${providers.gradleProperty("e4bta_version").get()}+bta-${providers.gradleProperty("bta_version").get()}.jar")
    compileOnly(e4btaJar)
    localRuntime(e4btaJar)
    val halplibeJar = files("../../bta-example-mod-8.0/libs/halplibe-${providers.gradleProperty("halplibe_version").get()}+8.0.jar")
    compileOnly(halplibeJar)
    localRuntime(halplibeJar)
    compileOnly(files("../bta-example-mod-8.0/libs/legacy-lwjgl3-bta-1.0.6.jar"))
    compileOnly("com.code-disaster.steamworks4j:steamworks4j:1.10.0") { isTransitive = false }

    compileOnly("org.lwjgl:lwjgl:3.3.3")
    compileOnly("org.lwjgl:lwjgl-openal:3.3.3")

    localRuntime(platform("org.lwjgl:lwjgl-bom:3.3.3"))
    localRuntime("org.lwjgl:lwjgl::natives-windows")
    localRuntime("org.lwjgl:lwjgl-glfw::natives-windows")
    localRuntime("org.lwjgl:lwjgl-openal::natives-windows")
    localRuntime("org.lwjgl:lwjgl-opengl::natives-windows")
    localRuntime("org.lwjgl:lwjgl-stb::natives-windows")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

configurations.configureEach {
    exclude(group = "org.lwjgl.lwjgl")
    exclude(group = "net.java.jutils")
    exclude(group = "net.java.jinput")
    exclude(group = "net.sf.jopt-simple")
    exclude(group = "net.minecraft", module = "launchwrapper")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 17
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    from("LICENSE") {
        rename { "LICENSE-e4BTA-Voice" }
    }
}

tasks.processResources {
    val values = mapOf(
        "version" to project.version,
        "fabricloader" to providers.gradleProperty("fabric_loader_version").get(),
        "e4bta" to providers.gradleProperty("e4bta_version").get(),
        "halplibe" to providers.gradleProperty("halplibe_version").get()
    )
    inputs.properties(values)
    filesMatching("fabric.mod.json") { expand(values) }
}
