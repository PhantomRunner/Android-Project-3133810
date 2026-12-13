package com.example.cyberpunktcg.ui.scanner

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

// Use ML Kit to read one photo at a time outside the screen.
internal class ScannerTextRecognizer {
    private val recognitionMutex = Mutex()

    // Load the JPEG and turn it upright before sending it to ML Kit.
    suspend fun recognize(photo: File): String = recognitionMutex.withLock {
        withContext(Dispatchers.IO) {
            val bitmap = decodeScannerPhoto(photo, maxSide = 2048)
            try {
                ensureActive()
                val image = InputImage.fromBitmap(bitmap, 0)
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { recognizer ->
                    // ML Kit may still be reading after the scan is cancelled.
                    // Wait for it before closing the reader and freeing the bitmap.
                    withContext(NonCancellable) { recognizer.process(image).await().text }
                }
            } finally {
                bitmap.recycle()
            }
        }
    }
}
