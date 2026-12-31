import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.spotless)
}

// No network access or cloud credentials are needed to assemble an APK.
// Release always requires the verified production catalog unless explicitly
// built for offline use. Debug stays standalone by default.
val modelMode = providers.gradleProperty("isletsModels").orElse("auto").get()
require(modelMode in setOf("auto", "bundled", "cdn", "staged")) { "Invalid isletsModels value" }
require(modelMode != "staged" || project.hasProperty("isletsQa")) {
    "The staged model catalog is only for -PisletsQa=true :app:assembleDebug"
}
val publishedModels = layout.projectDirectory.file("model-cdn/mini-models-v1.tsv")
val packedModels = rootProject.layout.projectDirectory.file("build/model-cdn/catalog/mini-models-v1.tsv")
fun remoteModels(type: String) = when (modelMode) {
    "auto" -> type == "release"
    "bundled" -> false
    else -> true
}

abstract class PrepareModelIndex : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val models: DirectoryProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val catalog: RegularFileProperty
    @get:Input abstract val production: Property<Boolean>
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction fun generate() {
        val source = catalog.get().asFile
        val lines = source.readLines()
        val origins = listOf("https://static.willow-ai.cc/", "https://static-canary.willow-ai.cc/")
        check(origins.take(if (production.get()) 1 else 2).any { lines.first() == it + "releases/islets/models/v1/" })
        val files = models.get().asFile.listFiles()!!.filter { it.extension == "glb" }.sortedBy { it.name }
        val validName = Regex("(11[124568]_0|113_[0-3]|117_[0-4]|12[45]_0)\\.glb")
        check(files.size == 17 && lines.size == files.size + 1 &&
            files.all { validName.matches(it.name) && it.length() in 12..64L * 1024 * 1024 }) {
            "Incomplete or unsupported miniature catalog"
        }
        val buffer = ByteArray(128 * 1024)
        files.forEachIndexed { i, file ->
            val cells = lines[i + 1].split('\t')
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { stream ->
                while (true) {
                    val n = stream.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            check(cells.size == 5 && cells[0] == file.name && cells[1].toLong() == file.length()
                && cells[2] == hash && cells[3].toLong() in 1..file.length()
                && cells[4].matches(Regex("[a-f0-9]{64}"))) {
                "Repack and publish the modified model ${file.name}, or use -PisletsModels=bundled"
            }
        }
        source.copyTo(output.file("mini-models-v1.tsv").get().asFile, overwrite = true)
    }
}

android {
    namespace = "dev.goldpulse"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.goldpulse.vibelab"
        minSdk = 35
        targetSdk = 35
        versionCode = 31
        versionName = "4.5.0"
        if (project.hasProperty("isletsQa")) applicationId = "dev.goldpulse.qa"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        ndk { abiFilters.add("arm64-v8a") }
    }

    if (project.hasProperty("isletsQa")) {
        sourceSets.getByName("debug").apply {
            java.srcDir("src/qa/java")
            res.srcDir("src/qa/res")
            manifest.srcFile("src/qa/AndroidManifest.xml")
        }
    }

    buildTypes {
        configureEach {
            buildConfigField("boolean", "REMOTE_MODELS", remoteModels(name).toString())
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions { jvmTarget = "11" }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents.onVariants { variant ->
    val remote = remoteModels(variant.buildType.orEmpty())
    val suffix = variant.name.replaceFirstChar { it.uppercase() }
    // Force a fresh ZIP when switching modes. Incremental APK updates can
    // otherwise leave the removed bundled models' space in the signed file.
    tasks.matching { it.name == "package$suffix" }.configureEach {
        inputs.property("isletsRemoteModels", remote)
    }
    if (remote) {
        // Keep the small touch rigs, scene scripts and all preview art local.
        variant.androidResources.ignoreAssetsPatterns.add("<dir>models")
        val staged = modelMode == "staged" && variant.buildType == "debug"
        val prepare = tasks.register<PrepareModelIndex>("prepare${suffix}ModelIndex") {
            models.set(layout.projectDirectory.dir("src/main/assets/models"))
            catalog.set(if (staged) packedModels else publishedModels)
            production.set(!staged)
            output.set(layout.buildDirectory.dir("generated/model-index/${variant.name}"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(prepare, PrepareModelIndex::output)
    }
}

dependencies {
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.re2j:re2j:1.8")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.spatial.bom))
    implementation(libs.spatial.core)
    implementation(libs.spatial.tracking)
    implementation(libs.spatial.ui.platform)
    implementation(libs.spatial.ui.foundation)
    implementation(libs.spatial.ui.design)
    implementation(libs.androidx.annotation)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}

spotless {
    java {
        target("**/*.java")
        targetExclude("**/build/**/*.java", ".gradle/**", "**/.gradle/**")
        googleJavaFormat("1.17.0").aosp().reflowLongStrings()
    }
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**/*.kt", ".gradle/**", "**/.gradle/**")
        ktfmt("0.50").kotlinlangStyle()
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude(
            "**/build/**/*.gradle.kts",
            "**/build/**/*.gradle",
            ".gradle/**",
            "**/.gradle/**"
        )
        ktfmt("0.50").kotlinlangStyle()
    }
}







