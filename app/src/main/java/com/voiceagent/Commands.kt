package com.voiceagent

/** Pure text logic, kept free of Android so it can be unit-tested on the PC. */
object Commands {
    const val WAKE = "sam"

    /**
     * Returns the command spoken after the wake word, "" if only the wake word was heard,
     * or null if this phrase isn't for us. When [armed] (wake word said a moment ago),
     * the whole phrase is the command.
     */
    fun extract(text: String, armed: Boolean): String? {
        val words = text.trim().split(" ").filter { it.isNotEmpty() }
        val i = words.indexOf(WAKE)
        return when {
            i >= 0 -> words.drop(i + 1).joinToString(" ")
            armed && words.isNotEmpty() -> words.joinToString(" ")
            else -> null
        }
    }

    /** Picks the app label closest to what was spoken ("whats up" -> "whatsapp"), or null. */
    fun bestApp(spoken: String, labels: Collection<String>): String? {
        val target = norm(spoken)
        if (target.isEmpty()) return null
        val best = labels.minByOrNull { lev(norm(it), target) } ?: return null
        return best.takeIf { lev(norm(it), target) <= maxOf(1, target.length / 3) }
    }

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun lev(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1).also { it[0] = i }
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
