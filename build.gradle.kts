plugins {
    java
    id("com.azuredoom.hytale-tools") version "1.0.54"
}
group = providers.gradleProperty("group").get()
version = providers.gradleProperty("version").get()
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(providers.gradleProperty("java_version").get().toInt()))
}
hytaleTools {
    javaVersion = providers.gradleProperty("java_version").get().toInt()
    hytaleVersion = providers.gradleProperty("hytale_version").get()
    manifestServerVersion = providers.gradleProperty("manifestServerVersion").get()
    manifestGroup = providers.gradleProperty("manifest_group").get()
    modId = providers.gradleProperty("mod_id").get()
    modDescription = providers.gradleProperty("mod_description").get()
    modUrl = providers.gradleProperty("mod_url").get()
    mainClass = providers.gradleProperty("main_class").get()
    modCredits = providers.gradleProperty("mod_author").get()
    curseforgeId = providers.gradleProperty("curseforgeID").get()
    manifestDependencies = providers.gradleProperty("manifest_dependencies").get()
    manifestOptionalDependencies = providers.gradleProperty("manifest_opt_dependencies").get()
    disabledByDefault = providers.gradleProperty("disabled_by_default").get().toBoolean()
    includesPack = providers.gradleProperty("includes_pack").get().toBoolean()
    patchline = providers.gradleProperty("patchline").get()
    injectServerJavadocsIntoSources = providers.gradleProperty("injectServerJavadocsIntoSources").get().toBoolean()
    generateAssetsBinary = providers.gradleProperty("generateAssetsBinary").get().toBoolean()
}
repositories { mavenCentral() }
dependencies {
    implementation("com.google.code.gson:gson:2.13.2")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}
// The Hytale Gradle plugin supplies server APIs as compile-only dependencies.
configurations.testCompileClasspath {
    extendsFrom(configurations.compileOnly.get())
}
configurations.testRuntimeClasspath {
    extendsFrom(configurations.compileOnly.get())
}
tasks.withType<Test>().configureEach { useJUnitPlatform() }
tasks.withType<Jar>().configureEach {
    archiveBaseName.set(providers.gradleProperty("mod_name").get())
    archiveVersion.set(project.version.toString())
}
