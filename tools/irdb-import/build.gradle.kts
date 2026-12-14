import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

application {
    mainClass.set("com.taylan.evkumanda.tools.irdb.MainKt")
}

tasks.named<JavaExec>("run") {
    // --args içindeki göreli yollar proje köküne göre çözülsün
    workingDir = rootProject.projectDir
}

dependencies {
    implementation(project(":ir-core"))
    implementation(libs.sqlite.jdbc)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
