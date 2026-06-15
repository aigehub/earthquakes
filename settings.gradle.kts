pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("${rootProject.projectDir}/local-maven-repo") }
        maven { url = uri("https://maven.baidu.com/repository/baidu-map/") }
    }
}

rootProject.name = "Earthquakes"
include(":app")