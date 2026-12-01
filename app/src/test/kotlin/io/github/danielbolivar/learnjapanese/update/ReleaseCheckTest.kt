package io.github.danielbolivar.learnjapanese.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseCheckTest {
    private fun asset(name: String) = ReleaseAsset(name, "https://github.com/danielbolivar/LearnJapanese/releases/download/x/$name")

    @Test
    fun `a release with a higher version code is offered`() {
        val update = newerApk(currentVersionCode = 41, assets = listOf(asset("learnjapanese-42.apk")))

        assertEquals(Update(versionCode = 42, url = asset("learnjapanese-42.apk").url), update)
    }

    @Test
    fun `the same or an older version is not offered`() {
        assertNull(newerApk(currentVersionCode = 42, assets = listOf(asset("learnjapanese-42.apk"))))
        assertNull(newerApk(currentVersionCode = 42, assets = listOf(asset("learnjapanese-7.apk"))))
    }

    @Test
    fun `files that are not app packages are ignored`() {
        val assets = listOf(asset("notes.txt"), asset("learnjapanese-debug.apk"), asset("other-50.apk"))

        assertNull(newerApk(currentVersionCode = 1, assets = assets))
    }

    @Test
    fun `the newest package wins when a release has several`() {
        val assets = listOf(asset("learnjapanese-43.apk"), asset("learnjapanese-45.apk"), asset("learnjapanese-44.apk"))

        assertEquals(45, newerApk(currentVersionCode = 41, assets = assets)?.versionCode)
    }
}
