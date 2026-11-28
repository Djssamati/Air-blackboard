package com.camera.ta3bia

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Reads the recharge code from a photo with ML Kit (on-device) and hands the lines to [RechargeParser]. */
object Ocr {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /** [primary] = the crop inside the green frame, [fallback] = the full photo (used if the crop fails). */
    suspend fun read(primary: Bitmap, fallback: Bitmap? = null): RechargeParser.Result {
        val first = RechargeParser.parse(lines(primary))
        if (first.complete || fallback == null) return first
        val second = RechargeParser.parse(lines(fallback))
        if (second.complete) return second
        return listOf(first, second).firstOrNull { it.digits.isNotEmpty() } ?: first
    }

    private suspend fun lines(bitmap: Bitmap): List<String> =
        suspendCancellableCoroutine { cont ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { text ->
                    cont.resume(text.textBlocks.flatMap { block -> block.lines.map { it.text } })
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
}
