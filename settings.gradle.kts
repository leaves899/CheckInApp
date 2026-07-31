// 仓库解析策略：GitHub Actions（美区）下官方仓库优先，保证 CI 解析稳定；
// 本地开发保持阿里云镜像优先（中国友好）。FAIL_ON_PROJECT_REPOS 已开启，
// 不允许在模块级 build.gradle.kts 引入其它仓库。
pluginManagement {
    repositories {
        val isCi = System.getenv("GITHUB_ACTIONS") == "true"
        if (isCi) {
            google()
            mavenCentral()
            gradlePluginPortal()
        }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        if (!isCi) {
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
        }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        if (!isCi) {
            google()
            mavenCentral()
        }
    }
}

rootProject.name = "CheckInApp"
include(":app")
