import java.awt.Color
import java.awt.image.BufferedImage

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

// Generate the eight crystal-colour texture/icon pairs from the single authored pixel-art source.
// This keeps the star and rune artwork pixel-identical while tinting only the non-black material.
val generatedCrystalResources = layout.buildDirectory.dir("generated/crystal-container-resources")
val generateCrystalContainerVariants = tasks.register("generateCrystalContainerVariants") {
    val sourceTexture = file("src/main/resources/Common/BlockTextures/FrontierIndustries/Crystal_Container.png")
    val sourceIcon = file("src/main/resources/Common/Icons/ItemsGenerated/Crystal_Container.png")
    inputs.files(sourceTexture, sourceIcon)
    outputs.dir(generatedCrystalResources)

    doLast {
        val texture = javax.imageio.ImageIO.read(sourceTexture)
        val icon = javax.imageio.ImageIO.read(sourceIcon)
        require(texture.width == 256 && texture.height == 128) {
            "Crystal Container source texture must be 256x128"
        }
        require(icon.width == 64 && icon.height == 64) {
            "Crystal Container source icon must be 64x64"
        }

        val variants = listOf(
            Triple("Blue", 0.60f, 0.76f),
            Triple("Cyan", 0.52f, 0.70f),
            Triple("Green", 0.32f, 0.68f),
            Triple("Pink", 0.91f, 0.62f),
            Triple("Purple", 0.76f, 0.68f),
            Triple("Red", 0.99f, 0.70f),
            Triple("White", 0.0f, 0.10f),
            Triple("Yellow", 0.15f, 0.72f)
        )

        fun recolor(source: java.awt.image.BufferedImage, hue: Float, saturation: Float): java.awt.image.BufferedImage {
            val result = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
            for (y in 0 until source.height) {
                for (x in 0 until source.width) {
                    val argb = source.getRGB(x, y)
                    val alpha: Int = argb ushr 24
                    if (alpha == 0) {
                        result.setRGB(x, y, argb)
                        continue
                    }
                    val red = (argb ushr 16) and 0xff
                    val green = (argb ushr 8) and 0xff
                    val blue = argb and 0xff
                    val hsb: FloatArray = Color.RGBtoHSB(red, green, blue, null)
                    if (hsb[2] <= 0.20f) {
                        result.setRGB(x, y, argb)
                    } else {
                        val adjustedSaturation = if (saturation < 0.2f) saturation
                            else (saturation * (0.65f + hsb[1] * 0.35f)).coerceIn(0.0f, 1.0f)
                        val rgb: Int = Color.HSBtoRGB(hue, adjustedSaturation, hsb[2]) and 0x00ffffff
                        result.setRGB(x, y, (alpha shl 24) or rgb)
                    }
                }
            }
            return result
        }

        val outputRoot = generatedCrystalResources.get().asFile
        for ((name, hue, saturation) in variants) {
            val textureFile = outputRoot.resolve("Common/BlockTextures/FrontierIndustries/Crystal_Container_\${name}.png")
            val iconFile = outputRoot.resolve("Common/Icons/ItemsGenerated/Crystal_Container_\${name}.png")
            textureFile.parentFile.mkdirs()
            iconFile.parentFile.mkdirs()
            check(javax.imageio.ImageIO.write(recolor(texture, hue, saturation), "png", textureFile))
            check(javax.imageio.ImageIO.write(recolor(icon, hue, saturation), "png", iconFile))
        }
    }
}
sourceSets.main {
    resources.srcDir(generatedCrystalResources)
}
tasks.named("processResources") {
    dependsOn(generateCrystalContainerVariants)
}
tasks.named("jar") {
    dependsOn(generateCrystalContainerVariants)
}
