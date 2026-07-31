package com.checkin.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Structural checks for release packaging files that must ship with the module.
 * Drives real on-disk artifacts referenced by [app/build.gradle.kts] release config.
 */
class PackagingConfigTest {

    @Test
    fun proguardRulesFileExistsAndIsNonEmpty() {
        val candidates = listOf(
            File("proguard-rules.pro"),
            File("app/proguard-rules.pro"),
            File("../proguard-rules.pro")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("proguard-rules.pro not found; tried: ${candidates.map { it.absolutePath }}")

        assertTrue("proguard-rules.pro must not be empty", file.length() > 0L)
        val text = file.readText()
        assertTrue(
            "expected Room keep rule for release minify readiness",
            text.contains("androidx.room") || text.contains("RoomDatabase")
        )
    }

    @Test
    fun launcherIdentityResourcesExist() {
        val moduleRoots = listOf(
            File("src/main"),
            File("app/src/main"),
            File("../src/main")
        )
        val main = moduleRoots.firstOrNull { it.isDirectory }
            ?: error("src/main not found")

        val strings = File(main, "res/values/strings.xml")
        assertTrue("strings.xml missing at ${strings.absolutePath}", strings.isFile)
        assertTrue(
            "app_name string required for launcher label",
            strings.readText().contains("app_name")
        )

        val icon = File(main, "res/drawable/ic_launcher.xml")
        assertTrue("launcher icon missing at ${icon.absolutePath}", icon.isFile)

        val manifest = File(main, "AndroidManifest.xml")
        assertTrue("AndroidManifest.xml missing", manifest.isFile)
        val manifestText = manifest.readText()
        assertTrue(manifestText.contains("@string/app_name"))
        assertTrue(manifestText.contains("@drawable/ic_launcher"))
    }
}
