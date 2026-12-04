package org.utl.cloishop.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import org.utl.cloishop.R
import java.io.File
import java.util.UUID

// Copias privadas: la foto sigue disponible al cambiar de cuenta o reiniciar la app.
class ProductPhotos(private val context: Context) {
    private val directory get() = File(context.filesDir, "prendas").apply { mkdirs() }

    fun captureUri(): Uri {
        val folder = File(context.cacheDir, "camera").apply { mkdirs() }
        val output = File.createTempFile("prenda-", ".jpg", folder)
        return FileProvider.getUriForFile(context, context.packageName + ".photos", output)
    }

    fun discardCapture(uri: Uri) {
        val name = uri.lastPathSegment.orEmpty()
        if (uri.authority == context.packageName + ".photos" && Regex("prenda-[a-zA-Z0-9-]+\\.jpg").matches(name)) {
            File(File(context.cacheDir, "camera"), name).delete()
        }
    }

    fun file(name: String): File? = if (Regex("[a-f0-9-]{36}\\.jpg").matches(name))
        File(directory, name).takeIf { it.isFile } else null

    fun load(name: String): Bitmap? = file(name)?.let { source ->
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 800) sample *= 2
        BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    fun importPhoto(uri: Uri): String {
        val input = File.createTempFile("importar-", ".img", context.cacheDir)
        var bitmap: Bitmap? = null
        var rotated: Bitmap? = null
        var flattened: Bitmap? = null
        var target: File? = null
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: throw ShopValidationException(R.string.err_photo)
            stream.use { source -> input.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0
                while (true) {
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    validar(total <= 20 * 1024 * 1024) { R.string.photo_too_large }
                    output.write(buffer, 0, count)
                }
            } }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(input.path, bounds)
            validar(bounds.outWidth > 0 && bounds.outHeight > 0) { R.string.err_photo }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            val decoded = BitmapFactory.decodeFile(input.path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: throw ShopValidationException(R.string.err_photo)
            bitmap = decoded
            val orientation = runCatching { ExifInterface(input.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
            val matrix = Matrix().apply {
                when (orientation) {
                    2 -> setScale(-1f, 1f)
                    3 -> setRotate(180f)
                    4 -> setScale(1f, -1f)
                    5 -> { setRotate(90f); postScale(-1f, 1f) }
                    6 -> setRotate(90f)
                    7 -> { setRotate(270f); postScale(-1f, 1f) }
                    8 -> setRotate(270f)
                }
            }
            val corrected = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            rotated = corrected
            val result = createBitmap(corrected.width, corrected.height, Bitmap.Config.RGB_565)
            flattened = result
            Canvas(result).apply { drawColor(Color.WHITE); drawBitmap(corrected, 0f, 0f, null) }
            val name = UUID.randomUUID().toString() + ".jpg"
            target = File(directory, name)
            target.outputStream().use { validar(result.compress(Bitmap.CompressFormat.JPEG, 88, it)) { R.string.err_photo } }
            return name
        } catch (e: Exception) {
            target?.delete()
            throw if (e is ShopValidationException) e else ShopValidationException(R.string.err_photo)
        } finally {
            if (rotated !== bitmap) rotated?.recycle()
            bitmap?.recycle()
            flattened?.recycle()
            input.delete()
            discardCapture(uri)
        }
    }
}
