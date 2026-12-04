package io.github.tbahsan.tauncher.data

/**
 * Component-name handling for icon-pack matching. Pure string logic, zero
 * Android imports, so the JVM golden tests verify it without a device
 * (PROJECT.md section 12, G6 discipline).
 *
 * The ecosystem format (ADW/Nova appfilter.xml) maps a ComponentInfo string
 * holding "package/class" to one of the pack's drawables. Two quirks:
 *  - the class may be relative (leading dot) or fully qualified;
 *  - tools/make_appfilter.py emits entries with an EMPTY class, meaning
 *    "any activity of this package" (a package-level wildcard).
 *
 * NOTE: Kotlin block comments nest (unlike Java). Never write a literal
 * slash-star sequence inside a comment — it opens a phantom nested comment
 * that silently swallows the rest of the file. (Learned the hard way.)
 */
object ComponentNames {

    /** Wildcard class marker for package-level appfilter entries. */
    const val WILDCARD_CLASS = "*"

    /** Qualifies a relative class name against its package; absolute passes through. */
    fun fullyQualified(pkg: String, cls: String): String =
        if (cls.startsWith(".")) pkg + cls else cls

    /** Canonical lookup key: package, slash, fully-qualified class. */
    fun key(pkg: String, cls: String): String = pkg + "/" + fullyQualified(pkg, cls)

    /** Package-level wildcard key: package, slash, wildcard marker. */
    fun wildcardKey(pkg: String): String = pkg + "/" + WILDCARD_CLASS

    /**
     * Parses one appfilter component attribute: ComponentInfo with braces
     * holding "pkg/class" becomes the exact key; an empty class becomes the
     * wildcard key. Malformed input gives null.
     */
    fun parseComponentInfo(raw: String): String? {
        val open = raw.indexOf('{')
        val close = raw.lastIndexOf('}')
        if (open < 0 || close <= open) return null
        val body = raw.substring(open + 1, close)
        val slash = body.indexOf('/')
        if (slash <= 0) return null // no package part (or missing separator)
        val pkg = body.substring(0, slash)
        val cls = body.substring(slash + 1)
        return if (cls.isEmpty()) wildcardKey(pkg) else key(pkg, cls)
    }
}
