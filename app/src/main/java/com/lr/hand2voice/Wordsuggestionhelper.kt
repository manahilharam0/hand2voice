package com.lr.hand2voice

import android.content.Context
import android.util.Log

/**
 * Offline Urdu Word Suggestion Helper
 * - Dictionary assets/urdu_dictionary.txt se load hoti hai
 * - Har harf type hone par live prefix match karta hai
 * - Koi internet nahi chahiye
 */
class WordSuggestionHelper(context: Context) {

    private val wordList: List<String>

    init {
        wordList = loadDictionary(context)
        Log.d("SUGGESTIONS", "Dictionary loaded: ${wordList.size} words")
    }

    // ============ Dictionary Load ============
    private fun loadDictionary(context: Context): List<String> {
        return try {
            context.assets.open("urdu_dictionary.txt")
                .bufferedReader()
                .readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.e("SUGGESTIONS", "Dictionary load failed: ${e.message}")
            emptyList()
        }
    }

    // ============ Get Suggestions ============
    /**
     * currentWord: jo user ne abhi tak type kiya hai (Urdu script)
     * maxResults: kitne suggestions chahiye (default 4)
     *
     * Returns: list of matching words, prefix se start honay waly
     */
    fun getSuggestions(currentWord: String, maxResults: Int = 4): List<String> {
        if (currentWord.isEmpty()) return emptyList()

        // Prefix match — jo words currentWord se shuru hon
        val matches = wordList.filter { word ->
            word.startsWith(currentWord) && word != currentWord
        }

        // Agar kam results hain to partial match bhi try karo
        // (last 2 characters se match)
        val results = if (matches.size >= maxResults) {
            matches.take(maxResults)
        } else {
            val extra = if (currentWord.length >= 2) {
                val suffix = currentWord.takeLast(2)
                wordList.filter { word ->
                    word.contains(suffix) &&
                            !matches.contains(word) &&
                            word != currentWord
                }
            } else emptyList()
            (matches + extra).distinct().take(maxResults)
        }

        Log.d("SUGGESTIONS", "Query='$currentWord' → ${results.size} results: $results")
        return results
    }
}