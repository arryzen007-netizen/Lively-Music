/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
            srcDir("../app/src/main/kotlin")
            include(
                "com/ryzen/livelymusic/desktop/**",
                "com/ryzen/livelymusic/data/model/**",
                "com/ryzen/livelymusic/data/network/**",
                "com/ryzen/livelymusic/data/source/HqCatalogSource.kt",
                "com/ryzen/livelymusic/data/source/OnlineMusicSource.kt",
                "com/ryzen/livelymusic/data/source/SpotifyImportRepository.kt",
                "com/ryzen/livelymusic/data/source/LyricsRepository.kt",
                "com/ryzen/livelymusic/data/source/UpdateChecker.kt",
            )
        }
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)

    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.newpipeextractor)

    implementation(libs.haze)
    implementation(libs.haze.blur)

    implementation(libs.vlcj)
    implementation(libs.vlcj.natives)
}

compose.desktop {
    application {
        mainClass = "com.ryzen.livelymusic.desktop.MainDesktopKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.AppImage)
            packageName = "Lively Music"
            packageVersion = "2.1.1"
            vendor = "ryzen"
            description = "App created by ryzen"
            copyright = "App created by ryzen"
            includeAllModules = true
            windows {
                perUserInstall = true
                menu = true
                shortcut = true
                menuGroup = "Lively Music"
                upgradeUuid = "8f4b2c19-7a3e-4d1f-9b0a-2e6c8a1f5d70"
                iconFile.set(project.file("src/main/resources/lively_logo.ico"))
            }
        }
    }
}
