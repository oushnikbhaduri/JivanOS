package com.oushnikbhaduri.jivanos.domain

/** Such as 1.3.0, or 1.0.0-rc.1, which comes before 1.0.0. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int, val candidate: Int? = null) :
    Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch }, { it.candidate ?: Int.MAX_VALUE })

    override fun toString() = "$major.$minor.$patch" + candidate?.let { "-rc.$it" }.orEmpty()

    companion object {
        private val pattern = Regex("""v?(\d{1,6})\.(\d{1,6})\.(\d{1,6})(?:-rc\.(\d{1,6}))?""")

        fun parse(text: String): AppVersion? = pattern.matchEntire(text.trim())?.destructured
            ?.let { (major, minor, patch, candidate) ->
                AppVersion(major.toInt(), minor.toInt(), patch.toInt(), candidate.toIntOrNull())
            }
    }
}

/** A published version with an installable file. */
data class Release(
    val version: AppVersion,
    val notes: List<String>,
    val url: String,
    val size: Long,
    /** The SHA-256 value of the file, in lower-case hexadecimal. */
    val sha256: String,
)

fun List<Release>.newerThan(installed: AppVersion): Release? =
    filter { it.version > installed }.maxByOrNull { it.version }

/** Turns release notes into short plain lines, without Markdown signs or links to pull requests. */
fun plainNotes(markdown: String): List<String> = markdown.lines().map(String::trim)
    .filter { it.isNotEmpty() && !it.startsWith("**Full Changelog**") && !it.startsWith("<!--") }
    .map { line ->
        val text = line.trimStart('#').trim().replace("**", "").replace("`", "")
            .replace(Regex(""" by @\S+ in https://\S+"""), "")
        if (text.startsWith("- ") || text.startsWith("* ")) "• ${text.drop(2).trim()}" else text
    }
