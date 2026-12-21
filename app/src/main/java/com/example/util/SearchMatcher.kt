package com.example.util

/**
 * Pure-Kotlin typo-tolerant fuzzy search matcher and suggestion engine.
 * - Substring and word-prefix matches score 0 (exact match).
 * - Alphabetic tokens allow bounded Damerau-Levenshtein distance:
 *   <= 1 edit for 3..5 char tokens, <= 2 edits for 6+ char tokens,
 *   plus phonetic/repeated-vowel normalization for Indian food & customer spellings (e.g. "ladu" -> "ladoo").
 * - Numeric/digit tokens (phone numbers, invoice codes) stay strict substring/prefix matches.
 */
object SearchMatcher {
    private val whitespaceRegex = Regex("\\s+")
    private val wordSplitRegex = Regex("[^a-z0-9]+")
    private val digitCollapseRegex = Regex("[\\s\\-()+]+")

    fun matchesFuzzy(query: String, vararg fields: String): Boolean =
        matchesFuzzy(query, fields.asList())

    fun matchesFuzzy(query: String, fields: Iterable<String>): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true

        val fieldLowers = fields
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (fieldLowers.isEmpty()) return false

        // Fast path: direct substring hit in any field
        if (fieldLowers.any { it.contains(q) }) return true

        // Digit-collapsed check (so "9876543210" matches "+91 98765-43210")
        val qDigits = q.replace(digitCollapseRegex, "")
        if (qDigits.isNotEmpty() && qDigits.all { it.isDigit() }) {
            return fieldLowers.any { f ->
                f.replace(digitCollapseRegex, "").contains(qDigits)
            }
        }

        val queryTokens = q.split(whitespaceRegex).filter { it.isNotBlank() }
        if (queryTokens.isEmpty()) return true

        val candidateWords = fieldLowers
            .flatMap { it.split(wordSplitRegex) }
            .filter { it.isNotBlank() }
            .distinct()

        return queryTokens.all { qToken ->
            tokenMatchesRecord(qToken, fieldLowers, candidateWords)
        }
    }

    fun suggestClosestTerm(query: String, candidates: List<String>): String? {
        val q = query.trim().lowercase()
        if (q.length < 3 || q.any { it.isDigit() }) return null

        val distinctCandidates = candidates
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals(q, ignoreCase = true) }
            .distinctBy { it.lowercase() }
        if (distinctCandidates.isEmpty()) return null

        val qNorm = normalizePhonetic(q)
        var bestCandidate: String? = null
        var bestScore = Int.MAX_VALUE

        for (candidate in distinctCandidates) {
            val candLower = candidate.lowercase()
            if (candLower.any { it.isDigit() } && !candLower.contains(q)) continue

            val score = computeSuggestionScore(q, qNorm, candLower)
            if (score != null && score < bestScore) {
                bestScore = score
                bestCandidate = candidate
            }
        }
        return bestCandidate
    }

    private fun tokenMatchesRecord(
        qToken: String,
        fieldLowers: List<String>,
        candidateWords: List<String>
    ): Boolean {
        if (fieldLowers.any { it.contains(qToken) }) return true

        // Keep phone numbers, invoice numbers, and alphanumeric codes strict
        if (qToken.any { it.isDigit() }) {
            val digitsOnly = qToken.filter { it.isDigit() }
            if (digitsOnly.isNotEmpty()) {
                return fieldLowers.any { it.replace(digitCollapseRegex, "").contains(digitsOnly) }
            }
            return false
        }

        val maxEdits = allowedEdits(qToken.length)
        if (maxEdits <= 0) return false

        val qNorm = normalizePhonetic(qToken)
        for (word in candidateWords) {
            if (word.any { it.isDigit() }) continue
            if (word.startsWith(qToken)) return true

            val rawDist = damerauLevenshteinBounded(qToken, word, maxEdits)
            if (rawDist <= maxEdits) return true

            if (qToken.length >= 4 && word.length >= 4) {
                val wNorm = normalizePhonetic(word)
                if (qNorm == wNorm) return true
                val normAllowed = if (qNorm.length >= 6) 1 else 0
                if (normAllowed > 0 && damerauLevenshteinBounded(qNorm, wNorm, normAllowed) <= normAllowed) {
                    return true
                }
            }
        }
        return false
    }

    private fun computeSuggestionScore(q: String, qNorm: String, candLower: String): Int? {
        if (candLower.contains(q)) return 0

        val qWords = q.split(wordSplitRegex).filter { it.isNotBlank() }
        val candWords = candLower.split(wordSplitRegex).filter { it.isNotBlank() }
        if (qWords.isEmpty() || candWords.isEmpty()) return null

        val maxSuggestEdits = maxOf(2, (q.length / 3).coerceAtMost(3))
        val phraseDist = damerauLevenshteinBounded(q, candLower, maxSuggestEdits)
        if (phraseDist <= maxSuggestEdits && similarityOk(q.length, candLower.length, phraseDist)) {
            return phraseDist * 2
        }

        val candNorm = normalizePhonetic(candLower)
        val normDist = damerauLevenshteinBounded(qNorm, candNorm, 2)
        if (normDist <= 2 && similarityOk(qNorm.length, candNorm.length, normDist)) {
            return normDist * 2 + 1
        }

        // Single-word fallback inside multi-word candidate (e.g. query "rameshh" -> candidate "Ramesh Patil")
        if (qWords.size == 1) {
            val single = qWords.first()
            val singleNorm = normalizePhonetic(single)
            var bestWordScore: Int? = null
            for (cw in candWords) {
                val wd = damerauLevenshteinBounded(single, cw, maxSuggestEdits)
                if (wd <= maxSuggestEdits && similarityOk(single.length, cw.length, wd)) {
                    val s = wd * 2 + 2
                    if (bestWordScore == null || s < bestWordScore) bestWordScore = s
                } else if (single.length >= 4 && cw.length >= 4) {
                    val cwn = normalizePhonetic(cw)
                    val wnd = damerauLevenshteinBounded(singleNorm, cwn, 1)
                    if (wnd <= 1 && similarityOk(singleNorm.length, cwn.length, wnd)) {
                        val s = wnd * 2 + 3
                        if (bestWordScore == null || s < bestWordScore) bestWordScore = s
                    }
                }
            }
            return bestWordScore
        }

        return null
    }

    private fun similarityOk(aLen: Int, bLen: Int, dist: Int): Boolean {
        val maxLen = maxOf(aLen, bLen)
        if (maxLen <= 0) return false
        val similarity = 1f - (dist.toFloat() / maxLen.toFloat())
        return similarity >= 0.5f
    }

    private fun allowedEdits(tokenLength: Int): Int = when {
        tokenLength <= 2 -> 0
        tokenLength <= 5 -> 1
        else -> 2
    }

    /**
     * Collapses common doubled vowels/consonants (e.g. "ladoo" -> "ladu", "sneekers" -> "snikers")
     * for Indian dish and customer spelling variations without altering word structure.
     */
    internal fun normalizePhonetic(token: String): String {
        if (token.isEmpty()) return token
        val sb = StringBuilder(token.length)
        var i = 0
        while (i < token.length) {
            val ch = token[i]
            val next = if (i + 1 < token.length) token[i + 1] else '\u0000'
            when {
                ch == 'o' && next == 'o' -> {
                    sb.append('u')
                    i += 2
                }
                ch == 'e' && next == 'e' -> {
                    sb.append('i')
                    i += 2
                }
                ch == next && ch in 'a'..'z' -> {
                    sb.append(ch)
                    i += 2
                }
                else -> {
                    sb.append(ch)
                    i += 1
                }
            }
        }
        return sb.toString()
    }

    /**
     * Optimal String Alignment (restricted Damerau-Levenshtein) supporting insertions, deletions,
     * substitutions, and adjacent transpositions, bounded early at [maxLimit] + 1.
     */
    internal fun damerauLevenshteinBounded(a: String, b: String, maxLimit: Int): Int {
        val n = a.length
        val m = b.length
        if (kotlin.math.abs(n - m) > maxLimit) return maxLimit + 1
        if (n == 0) return m
        if (m == 0) return n

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j

        for (i in 1..n) {
            var rowMin = Int.MAX_VALUE
            val ca = a[i - 1]
            for (j in 1..m) {
                val cb = b[j - 1]
                val cost = if (ca == cb) 0 else 1
                var v = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                    v = minOf(v, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxLimit && i < n) {
                // Note: later transpositions/deletions cannot reduce below rowMin - (n - i)
                if (rowMin - (n - i) > maxLimit) return maxLimit + 1
            }
        }
        return dp[n][m]
    }
}
