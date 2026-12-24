package com.oushnikbhaduri.jivanos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdatesTest {
    private fun version(text: String) = AppVersion.parse(text)!!
    private fun release(text: String) = Release(version(text), emptyList(), "", 1, "")

    @Test
    fun `versions compare as numbers and a candidate comes before its release`() {
        val ordered = listOf("0.7.0", "1.0.0-rc.1", "1.0.0-rc.2", "1.0.0", "1.2.0", "1.10.0", "2.0.0")
        assertEquals(ordered, ordered.shuffled().map(::version).sorted().map { it.toString() })
        assertEquals(version("1.3.0"), version("v1.3.0"))
        listOf("", "1.3", "1.3.0-trial", "v1.3.0.1", "latest", "99999999999.0.0").forEach { assertNull(it, AppVersion.parse(it)) }
    }

    @Test
    fun `only a newer release is offered and the newest one wins`() {
        val releases = listOf("1.3.1", "1.10.0", "1.4.0", "1.0.0-rc.1").map(::release)
        assertEquals("1.10.0", releases.newerThan(version("1.3.0"))?.version.toString())
        assertNull(releases.newerThan(version("1.10.0")))
        assertNull(emptyList<Release>().newerThan(version("1.0.0")))
    }

    @Test
    fun `notes become plain lines`() {
        val notes = "## New\n\n- **Faster** `search`\n* fix: icon by @someone in https://github.com/x/y/pull/1\n\n**Full Changelog**: https://x"
        assertEquals(listOf("New", "• Faster search", "• fix: icon"), plainNotes(notes))
    }
}
