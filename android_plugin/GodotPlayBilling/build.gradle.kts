plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.dokka)
}

android {
    namespace = "com.achyuta.godotplaybilling"
    compileSdk = 37

    defaultConfig {
        minSdk = 24

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")

        // Games are compiled with the SDK of their Godot version, which can be older than ours.
        // By default the AAR would refuse to build in those games.
        aarMetadata {
            minCompileSdk = 1
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // JSON samples shared with the GDScript tests.
    sourceSets.getByName("test").resources.directories += "../../tests/fixtures"

    testOptions {
        // Unit tests run without a device, so Android calls return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true

        // MockK attaches an agent to the running JVM, which newer Java versions warn about and
        // will block by default.
        unitTests.all { it.jvmArgs("-XX:+EnableDynamicAgentLoading") }
    }
}


dokka {
    dokkaPublications.configureEach {
        suppressInheritedMembers.set(true)
    }
}

dependencies {
    implementation(libs.godot)
    implementation(libs.play.billing)
    dokkaPlugin(libs.dokka.android)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    // The org.json classes in the Android SDK are empty stubs in unit tests.
    testImplementation(libs.json)
}

val addonDir = rootProject.layout.projectDirectory.dir("../addons/play_billing")

// The AAR does not bundle Play Billing: the addon's export script tells Godot which version to
// add to the game, so it must match the version this plugin is compiled against.
val checkBillingVersion = tasks.register("checkBillingVersion") {
    group = "verification"
    description = "Fails if the addon requests a different Play Billing version than this build."

    val exportScript = addonDir.file("play_billing_plugin.gd").asFile
    val dependency = libs.play.billing.get().toString()
    inputs.file(exportScript)
    inputs.property("dependency", dependency)

    doLast {
        if (!exportScript.readText().contains("\"$dependency\"")) {
            throw GradleException("$exportScript must request \"$dependency\" to match libs.versions.toml.")
        }
    }
}

tasks.named("preBuild") {
    dependsOn(checkBillingVersion)
}

tasks.register<Copy>("copyAars") {
    group = "build"
    description = "Builds the debug and release AARs and copies them into the Godot addon."

    dependsOn("assembleDebug", "assembleRelease")
    from(layout.buildDirectory.dir("outputs/aar")) {
        include("GodotPlayBilling-debug.aar", "GodotPlayBilling-release.aar")
    }
    into(addonDir.dir("aar"))
}
