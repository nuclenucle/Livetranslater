package com.example.livetranslator

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AutoKoreanTranslator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val languageIdentifier = LanguageIdentification.getClient()
    private val translators = ConcurrentHashMap<String, Translator>()

    private var debounceJob: Job? = null
    private var lastQueuedText = ""

    fun translateDebounced(
        text: String,
        debounceMs: Long = 450L,
        onResult: (original: String, korean: String, detectedLang: String) -> Unit,
        onError: (Throwable) -> Unit = {}
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || cleaned == lastQueuedText) return
        lastQueuedText = cleaned

        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceMs)
            try {
                val (detected, koText) = translateToKorean(cleaned)
                withContext(Dispatchers.Main) {
                    onResult(cleaned, koText, detected)
                }
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e)
                }
            }
        }
    }

    suspend fun translateToKorean(text: String): Pair<String, String> {
        val detected = suspendCancellableCoroutine<String> { cont ->
            languageIdentifier.identifyLanguage(text)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        if (detected == "ko" || detected == "und") {
            return detected to text
        }

        val sourceLang = TranslateLanguage.fromLanguageTag(detected) ?: return detected to text
        val translator = translators.computeIfAbsent(sourceLang) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(sourceLang)
                    .setTargetLanguage(TranslateLanguage.KOREAN)
                    .build()
            )
        }

        suspendCancellableCoroutine<Unit> { cont ->
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        val translated = suspendCancellableCoroutine<String> { cont ->
            translator.translate(text)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        return detected to translated
    }

    fun close() {
        debounceJob?.cancel()
        languageIdentifier.close()
        translators.values.forEach { it.close() }
        translators.clear()
    }
}
