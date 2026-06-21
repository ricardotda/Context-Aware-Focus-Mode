plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(libs.versions.jvmTarget.get().toInt())
}

application {
    mainClass.set("tech.kissolutions.ricardo.focusmode.mockapi.MockApiServerKt")
}

dependencies {
    implementation(libs.gson)
    implementation(libs.okhttp.mockwebserver)
}
