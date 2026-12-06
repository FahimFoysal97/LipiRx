package com.snehonir.lipirx.domain.update

/**
 * Semantic Versioning model (major.minor.patch) supporting version string parsing and comparison.
 *
 * @property major Major version increment (breaking API/schema changes).
 * @property minor Minor version increment (backwards-compatible feature additions).
 * @property patch Patch version increment (backwards-compatible bug fixes).
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (this.major != other.major) return this.major.compareTo(other.major)
        if (this.minor != other.minor) return this.minor.compareTo(other.minor)
        return this.patch.compareTo(other.patch)
    }

    companion object {
        /**
         * Parses a version string into a [SemVer] instance.
         *
         * Strips leading "v"/"V" prefixes and trailing build metadata before splitting digit components.
         *
         * @param versionString Version string (e.g. "v0.6.7", "1.2.0-beta").
         * @return Parsed [SemVer] object.
         */
        fun parse(versionString: String): SemVer {
            val clean = versionString.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .substringBefore("+")
            val parts = clean.split(".")
            val major = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
            return SemVer(major, minor, patch)
        }
    }
}
