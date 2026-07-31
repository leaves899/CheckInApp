// Repository strategy:
// - GitHub Actions (GITHUB_ACTIONS=true): official repos only. Aliyun mirrors are
//   unreliable or poison plugin metadata for US runners, which caused
//   UnknownPluginException for KSP even when Google/Maven Central were listed after.
// - Local development: Aliyun mirrors first (China-friendly), then official fallbacks.
// FAIL_ON_PROJECT_REPOS is enabled; do not add repositories in module build files.
pluginManagement {
    repositories {
        val isCi = System.getenv("GITHUB_ACTIONS") == "true"
        if (isCi) {
            google()
            mavenCentral()
            gradlePluginPortal()
        } else {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
            maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
            google()
            mavenCentral()
            gradlePluginPortal()
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val isCi = System.getenv("GITHUB_ACTIONS") == "true"
        if (isCi) {
            google()
            mavenCentral()
        } else {
            maven { url = uri("https://maven.aliyun.com/repository/google") }
            maven { url = uri("https://maven.aliyun.com/repository/central") }
            maven { url = uri("https://maven.aliyun.com/repository/public") }
            google()
            mavenCentral()
        }
    }
}

rootProject.name = "CheckInApp"
include(":app")
