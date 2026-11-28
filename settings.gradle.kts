pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        // 阿里云镜像作回退（直连官方仓库不可用时兜底）
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 官方仓库优先（CI 上稳定；阿里云镜像曾对部分 POM 返回解析失败的响应）
        google()
        mavenCentral()
        // 阿里云镜像作回退（直连 Maven Central 被限流 429 的网络环境兜底）
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
    }
}

rootProject.name = "GitCove"
include(":app")
