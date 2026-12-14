pluginManagement {
    repositories {
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

include(":app")
include(":core")
rootProject.name = "Photok"

if (file("pro/build.gradle.kts").exists()) {
    include(":pro")
}
