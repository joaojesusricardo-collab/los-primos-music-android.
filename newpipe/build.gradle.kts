plugins {
    kotlin("jvm")
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        // NewPipeExtractor is built with a newer Kotlin than this project
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}

dependencies {
    implementation(projects.innertube)
    implementation(libs.ktor.client.okhttp) // brings okhttp
    // implementation (not api) keeps its newer Kotlin metadata away from the app's kapt/ksp
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.2") {
        // keep the project's Kotlin stdlib: stdlib 2.5 metadata breaks ksp/kapt in :app
        exclude(group = "org.jetbrains.kotlin")
    }
}
