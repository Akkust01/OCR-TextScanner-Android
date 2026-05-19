package com.example.mlimageclassifier

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class ImageClassifier {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun recognizeText(bitmap: Bitmap, onResult: (String) -> Unit) {

        // 🔥 Улучшаем изображение
        val processedBitmap = preprocessBitmap(bitmap)
        val image = InputImage.fromBitmap(processedBitmap, 0)

        recognizer.process(image)
            .addOnSuccessListener { visionText ->

                // 🔥 Более точная сборка текста
                val originalText = visionText.textBlocks.joinToString("\n") { block ->
                    block.lines.joinToString("\n") { it.text }
                }

                val fixedText = fixRussianMistakes(originalText)

                val result = if (fixedText.isNotBlank()) {
                    buildString {
                        append("📝 РАСПОЗНАННЫЙ ТЕКСТ:\n")
                        append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
                        append(fixedText)
                        append("\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
                        append("\n📊 Информация:\n")
                        append("   • Символов: ${fixedText.length}\n")
                        append("   • Строк: ${fixedText.lines().size}\n")
                    }
                } else {
                    buildString {
                        append("❌ Текст не найден\n")
                        append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
                        append("Советы:\n")
                        append("• Чёткий текст\n")
                        append("• Хорошее освещение\n")
                        append("• Камера без наклона\n")
                    }
                }

                onResult(result)
            }
            .addOnFailureListener { e ->
                onResult("❌ Ошибка: ${e.message}")
            }
    }

    // 🔥 Улучшение изображения (увеличение + простая бинаризация)
    private fun preprocessBitmap(bitmap: Bitmap): Bitmap {
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            bitmap.width * 2,
            bitmap.height * 2,
            true
        )

        val result = Bitmap.createBitmap(
            scaled.width,
            scaled.height,
            Bitmap.Config.ARGB_8888
        )

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val gray = (r + g + b) / 3

                val newColor = if (gray > 150) Color.WHITE else Color.BLACK
                result.setPixel(x, y, newColor)
            }
        }

        return result
    }

    // 🔥 Умная коррекция (НЕ ломает английский)
    private fun fixRussianMistakes(text: String): String {

        val latinToCyrillic = mapOf(
            'A' to 'А', 'B' to 'В', 'C' to 'С', 'E' to 'Е', 'H' to 'Н',
            'K' to 'К', 'M' to 'М', 'O' to 'О', 'P' to 'Р', 'T' to 'Т',
            'X' to 'Х', 'Y' to 'У',
            'a' to 'а', 'c' to 'с', 'e' to 'е', 'o' to 'о', 'p' to 'р', 'x' to 'х', 'y' to 'у'
        )

        return text.split("\n").joinToString("\n") { line ->
            line.split(" ").joinToString(" ") { word ->

                // если есть кириллица — исправляем похожие латинские
                if (word.any { it in 'А'..'я' }) {
                    word.map { char ->
                        latinToCyrillic[char] ?: char
                    }.joinToString("")
                } else {
                    word
                }
            }
        }
    }

    fun close() {
        recognizer.close()
    }
}