import java.net.URI
import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// 从环境变量或未入库的 local.properties 读取可选自建同步地址与密钥（严禁硬编码真实地址或密钥进源码）
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

fun readLocalOrEnv(key: String): String = (
    System.getenv(key)
        ?: localProps.getProperty(key)
        ?: ""
    ).trim()

fun escapeBuildConfigString(raw: String): String = raw
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

/**
 * 从 KF_LAN_URL 提取需在 personal 风味中放行局域网明文 HTTP 的主机名或 IP：
 * - 未配置、已使用 https://、或为本机回环地址时返回空串；
 * - 校验主机字符集，防止畸形输入破坏生成的 XML 结构。
 */
fun extractCleartextLanHost(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return ""
    val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
    val uri = runCatching { URI(withScheme) }.getOrNull() ?: return ""
    if (uri.scheme.equals("https", ignoreCase = true)) return ""
    val host = uri.host?.trim()?.removePrefix("[")?.removeSuffix("]").orEmpty()
    if (host.isEmpty() || host.equals("localhost", ignoreCase = true) || host == "127.0.0.1" || host == "::1") {
        return ""
    }
    return if (Regex("^[A-Za-z0-9.:_-]+$").matches(host)) host else ""
}

abstract class GeneratePersonalNetSecConfigTask : DefaultTask() {
    @get:Input
    abstract val lanHost: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val xmlDir = outputDir.get().asFile.resolve("xml")
        xmlDir.mkdirs()
        val host = lanHost.get().trim()
        val extraDomainLine = if (host.isNotEmpty()) {
            "        <domain includeSubdomains=\"false\">$host</domain>\n"
        } else {
            ""
        }
        val content = """
            |<?xml version="1.0" encoding="utf-8"?>
            |<network-security-config>
            |    <!-- 家庭自用版：默认强制 HTTPS，仅放行 local.properties 配置的局域网主机与本机回环地址 -->
            |    <base-config cleartextTrafficPermitted="false">
            |        <trust-anchors>
            |            <certificates src="system" />
            |        </trust-anchors>
            |    </base-config>
            |
            |    <domain-config cleartextTrafficPermitted="true">
            |${extraDomainLine}        <domain includeSubdomains="false">localhost</domain>
            |        <domain includeSubdomains="false">127.0.0.1</domain>
            |    </domain-config>
            |</network-security-config>
            |""".trimMargin()
        xmlDir.resolve("network_security_config.xml").writeText(content, Charsets.UTF_8)
    }
}

val rawLanUrl = readLocalOrEnv("KF_LAN_URL")
val rawIpv6Url = readLocalOrEnv("KF_IPV6_URL")
val rawSyncToken = readLocalOrEnv("KF_SYNC_TOKEN")

val injectedLanUrl = escapeBuildConfigString(rawLanUrl)
val injectedIpv6Url = escapeBuildConfigString(rawIpv6Url)
val injectedSyncToken = escapeBuildConfigString(rawSyncToken)
val extractedPersonalLanHost = extractCleartextLanHost(rawLanUrl)

android {
    namespace = "com.home.dabingkitchenfresh"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.home.dabingkitchenfresh"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        buildConfigField("String", "ICP_FILING_NUMBER", "\"\"")
    }

    flavorDimensions += "edition"
    productFlavors {
        create("store") {
            dimension = "edition"
            // 独立包名，防止上架小米应用商店后误将自用版覆盖为无极空间同步的公开版
            applicationId = "com.dabing.kitchenfresh"
            buildConfigField("boolean", "IS_STORE_EDITION", "true")
            buildConfigField("boolean", "ENABLE_NAS_SYNC", "false")
            buildConfigField("boolean", "ENABLE_SELF_UPDATE", "false")
            buildConfigField("String", "DEFAULT_LAN_URL", "\"\"")
            buildConfigField("String", "DEFAULT_IPV6_URL", "\"\"")
            buildConfigField("String", "DEFAULT_SYNC_TOKEN", "\"\"")
        }
        create("personal") {
            dimension = "edition"
            // 严禁改动自用版包名，保障现有手机与 iPad 同步数据无缝覆盖升级
            applicationId = "com.home.dabingkitchenfresh"
            buildConfigField("boolean", "IS_STORE_EDITION", "false")
            buildConfigField("boolean", "ENABLE_NAS_SYNC", "true")
            buildConfigField("boolean", "ENABLE_SELF_UPDATE", "true")
            buildConfigField("String", "DEFAULT_LAN_URL", "\"$injectedLanUrl\"")
            buildConfigField("String", "DEFAULT_IPV6_URL", "\"$injectedIpv6Url\"")
            buildConfigField("String", "DEFAULT_SYNC_TOKEN", "\"$injectedSyncToken\"")
        }
    }

    androidResources {
        // 保证 store 版内嵌的端侧量化 TFLite 模型可直接通过 AssetFileDescriptor 零拷贝内存映射加载
        noCompress += listOf("tflite")
    }

    val releaseKeystoreFile = System.getenv("KS_FILE")
        ?.takeIf { it.isNotBlank() }
        ?.let(::file)
        ?: rootProject.file("release.keystore")
    val ksPass = System.getenv("KS_PASS")
        ?: localProps.getProperty("KS_PASS")
        ?: ""
    val ksAlias = System.getenv("KS_ALIAS")
        ?: localProps.getProperty("KS_ALIAS")
        ?: "kitchenfresh"
    signingConfigs {
        create("release") {
            if (releaseKeystoreFile.exists() && ksPass.isNotBlank()) {
                storeFile = releaseKeystoreFile
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = ksPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (releaseKeystoreFile.exists() && ksPass.isNotBlank()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

androidComponents {
    // 统一通过 AGP Variant API 为 personal 风味动态生成网络安全配置，避免静态私网 IP 残留与重复资源冲突
    onVariants(selector().withFlavor("edition" to "personal")) { variant ->
        val capName = variant.name.replaceFirstChar { it.uppercase() }
        val taskProvider = tasks.register<GeneratePersonalNetSecConfigTask>(
            "generate${capName}NetworkSecurityConfig"
        ) {
            lanHost.set(extractedPersonalLanHost)
        }
        variant.sources.res?.addGeneratedSourceDirectory(
            taskProvider,
            GeneratePersonalNetSecConfigTask::outputDir
        )
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // 仅商店版打包端侧纯离线推理引擎（零 GMS / 零遥测 SDK）
    "storeImplementation"("org.tensorflow:tensorflow-lite:2.16.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
