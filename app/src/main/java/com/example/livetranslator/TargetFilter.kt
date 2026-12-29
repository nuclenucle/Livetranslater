package com.example.livetranslator

object TargetFilter {
    fun isAllowedTarget(sourceHint: String?): Boolean {
        val s = sourceHint?.lowercase().orEmpty()
        if (s.contains("youtube") || s.contains("youtu.be") || s.contains("com.google.android.youtube")) {
            return false
        }
        return s.contains("stripchat")
    }
}
