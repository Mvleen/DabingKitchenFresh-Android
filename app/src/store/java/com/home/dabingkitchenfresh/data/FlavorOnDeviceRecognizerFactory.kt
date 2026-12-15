package com.home.dabingkitchenfresh.data

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * 小米应用商店版端侧纯离线识图实现：
 * - 基于 TensorFlow Lite 运行内置量化 MobileNetV2（3.4MB，零 GMS、零联网、零隐私上传）；
 * - 结合中心主体 HSV 特征融合，毫秒级映射至 153 种中式常见食材词库。
 */
object FlavorOnDeviceRecognizerFactory {
    fun create(context: Context): OnDeviceVegetableRecognizer =
        TfliteVegetableRecognizer(context.applicationContext)
}

private class TfliteVegetableRecognizer(
    private val appContext: Context
) : OnDeviceVegetableRecognizer {

    companion object {
        private const val MODEL_ASSET = "mobilenet_v2_quant.tflite"
        private const val LABELS_ASSET = "imagenet_labels.txt"
        private const val INPUT_SIZE = 224
    }

    override val engineDisplayName: String = "本机免费离线识图"

    private val lock = Any()
    private var interpreter: Interpreter? = null
    private var labels: List<String> = emptyList()
    private var initAttempted: Boolean = false

    private fun ensureLoaded() {
        if (initAttempted) return
        synchronized(lock) {
            if (initAttempted) return
            initAttempted = true
            runCatching {
                val modelBuffer = loadModelFile(MODEL_ASSET)
                val options = Interpreter.Options().apply {
                    setNumThreads(2)
                }
                interpreter = Interpreter(modelBuffer, options)
                labels = appContext.assets.open(LABELS_ASSET).bufferedReader().useLines { lines ->
                    lines.map { it.trim() }.toList()
                }
            }
        }
    }

    private fun loadModelFile(assetName: String): MappedByteBuffer {
        appContext.assets.openFd(assetName).use { fd ->
            FileInputStream(fd.fileDescriptor).use { input ->
                val channel = input.channel
                return channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }
        }
    }

    override fun recognize(bitmap: Bitmap): VegetableRecognitionResult {
        val colorProfile = LocalVegetableMapper.analyzeCenterColorProfile(bitmap)
        ensureLoaded()

        val activeInterpreter = interpreter
        if (activeInterpreter == null || labels.isEmpty()) {
            return LocalVegetableMapper.mapToChineseIngredients(
                labelScores = emptyList(),
                colorProfile = colorProfile,
                engineLabel = "本机离线色彩识图"
            )
        }

        val topLabels = runCatching {
            val scaled = LocalVegetableMapper.centerCropScaledBitmap(bitmap, INPUT_SIZE)
            val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
            scaled.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
            if (scaled !== bitmap) scaled.recycle()

            val inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3).apply {
                order(ByteOrder.nativeOrder())
            }
            for (pixel in pixels) {
                inputBuffer.put(((pixel shr 16) and 0xFF).toByte())
                inputBuffer.put(((pixel shr 8) and 0xFF).toByte())
                inputBuffer.put((pixel and 0xFF).toByte())
            }
            inputBuffer.rewind()

            val outputShape = activeInterpreter.getOutputTensor(0).shape()
            val numClasses = outputShape.lastOrNull()?.coerceAtLeast(1) ?: labels.size
            val output = Array(1) { ByteArray(numClasses) }

            synchronized(lock) {
                activeInterpreter.run(inputBuffer, output)
            }

            val probs = output[0]
            val scored = ArrayList<Pair<String, Float>>(numClasses)
            val limit = minOf(numClasses, labels.size)
            for (i in 1 until limit) {
                val p = (probs[i].toInt() and 0xFF) / 255.0f
                if (p >= 0.03f) {
                    scored.add(labels[i] to p)
                }
            }
            scored.sortedByDescending { it.second }.take(10)
        }.getOrDefault(emptyList())

        return LocalVegetableMapper.mapToChineseIngredients(
            labelScores = topLabels,
            colorProfile = colorProfile,
            engineLabel = engineDisplayName
        )
    }
}
