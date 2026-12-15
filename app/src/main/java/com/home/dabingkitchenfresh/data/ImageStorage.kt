package com.home.dabingkitchenfresh.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.home.dabingkitchenfresh.model.IsoTime
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 本地高清实拍图存储管理器：
 * - 统一存放在 `filesDir/KitchenFreshImages/`
 * - 保存时自动按 EXIF 摆正方向、按最大边 2048px 缩放并编码为 JPEG 0.88
 * - 严格校验单级安全文件名（对齐 NAS 服务端 `^[A-Za-z0-9._-]{1,128}$` 防路径穿越）
 */
class ImageStorage(private val context: Context) {

    private val imagesDir: File = File(context.filesDir, "KitchenFreshImages").apply {
        if (!exists()) mkdirs()
    }

    private fun ensureDir() {
        if (!imagesDir.exists()) {
            imagesDir.mkdirs()
        }
    }

    /** 保存 Bitmap 为高清本地 JPEG（最长边 2048px，质量 88），返回生成的文件名 */
    fun saveImage(bitmap: Bitmap, maxDimension: Int = MAX_DIMENSION): String? {
        return runCatching {
            val prepared = scaleDownIfNeeded(bitmap, maxDimension)
            val baos = ByteArrayOutputStream()
            val ok = prepared.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
            if (prepared !== bitmap) {
                prepared.recycle()
            }
            if (!ok) return null
            val bytes = baos.toByteArray()
            if (bytes.isEmpty()) return null
            val filename = "${IsoTime.newUuid()}.jpg"
            if (writeImageBytes(bytes, filename)) filename else null
        }.getOrNull()
    }

    /** 从相册/相机 Uri 读取并纠正 EXIF 旋转后保存为高清本地 JPEG */
    fun saveImageFromUri(uri: Uri, maxDimension: Int = MAX_DIMENSION): String? {
        val decoded = decodeBitmapFromUri(uri, maxDimension) ?: return null
        return try {
            saveImage(decoded, maxDimension)
        } finally {
            decoded.recycle()
        }
    }

    /** 从 Uri 解码并按 EXIF 摆正方向（供拍照识菜等需要直接获取 Bitmap 的场景复用） */
    fun decodeBitmapFromUri(uri: Uri, maxDimension: Int = MAX_DIMENSION): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            // 1. 先探测原始尺寸计算采样率，避免小米 18 Pro 高像素相机 OOM
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var inSampleSize = 1
            val longest = max(origW, origH)
            while (longest / (inSampleSize * 2) >= maxDimension) {
                inSampleSize *= 2
            }

            // 2. 读取 EXIF 方向信息
            val orientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            // 3. 正式解码
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            // 4. 应用 EXIF 旋转与缩放
            val rotated = applyExifOrientation(rawBitmap, orientation)
            if (rotated !== rawBitmap) {
                rawBitmap.recycle()
            }
            val scaled = scaleDownIfNeeded(rotated, maxDimension)
            if (scaled !== rotated) {
                rotated.recycle()
            }
            scaled
        }.getOrNull()
    }

    /** 获取安全文件名对应的本地可读文件（供 Coil 直接加载渲染） */
    fun getImageFile(filename: String?): File? {
        if (filename.isNullOrBlank() || !isSafeFilename(filename)) return null
        val file = File(imagesDir, filename)
        return if (file.exists() && file.isFile && file.length() > 0L) file else null
    }

    /** 判断图片是否真实存在且可读 */
    fun hasImage(filename: String?): Boolean = getImageFile(filename) != null

    /** 返回本地图片目录中所有安全文件名的实拍图列表（已排序） */
    fun allImageFilenames(): List<String> {
        ensureDir()
        val files = imagesDir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.length() > 0L && isSafeFilename(it.name) }
            .map { it.name }
            .sorted()
    }

    /** 按安全文件名读取图片原始二进制数据（用于上传同步到极空间） */
    fun readImageBytes(filename: String): ByteArray? {
        val file = getImageFile(filename) ?: return null
        return runCatching { file.readBytes() }.getOrNull()
    }

    /** 原子写入图片二进制数据（先写同目录临时文件再 rename 覆盖，防止断电/竞态半截文件） */
    fun writeImageBytes(bytes: ByteArray, filename: String): Boolean {
        if (bytes.isEmpty() || !isSafeFilename(filename)) return false
        ensureDir()
        val target = File(imagesDir, filename)
        val tmp = File(imagesDir, ".$filename.${System.nanoTime()}.tmp")
        return try {
            FileOutputStream(tmp).use { fos ->
                fos.write(bytes)
                fos.fd.sync()
            }
            if (target.exists()) {
                target.delete()
            }
            val renamed = tmp.renameTo(target)
            if (!renamed) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            true
        } catch (_: Throwable) {
            runCatching { tmp.delete() }
            false
        }
    }

    /** 删除不再引用的本地实拍图 */
    fun deleteImage(filename: String?) {
        if (filename.isNullOrBlank() || !isSafeFilename(filename)) return
        val file = File(imagesDir, filename)
        if (file.exists()) {
            runCatching { file.delete() }
        }
    }

    /** 清理磁盘中未被当前菜谱或食材引用的孤儿图片 */
    fun cleanupOrphanedImages(referenced: Set<String>) {
        ensureDir()
        val files = imagesDir.listFiles() ?: return
        for (file in files) {
            if (!file.isFile) continue
            if (file.name.startsWith(".") && file.name.endsWith(".tmp")) continue
            if (file.name !in referenced) {
                runCatching { file.delete() }
            }
        }
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxDimension || longest <= 0) return source
        val scale = maxDimension.toFloat() / longest.toFloat()
        val newW = max(1, (w * scale).roundToInt())
        val newH = max(1, (h * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val MAX_DIMENSION = 2048
        private const val JPEG_QUALITY = 88
        private val SAFE_NAME_REGEX = Regex("^[A-Za-z0-9._-]{1,128}$")
        private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

        /** 校验文件名是否为安全的单级图片文件名，与极空间服务端与 iOS 端完全一致 */
        fun isSafeFilename(filename: String): Boolean {
            val trimmed = filename.trim()
            if (trimmed.isEmpty() || trimmed != filename) return false
            if (trimmed.startsWith(".") || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
                return false
            }
            if (!SAFE_NAME_REGEX.matches(trimmed)) return false
            val ext = trimmed.substringAfterLast('.', "").lowercase()
            return ext in ALLOWED_EXTENSIONS
        }
    }
}
