package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import com.example.ai.CloudRenderService
import com.example.ai.RenderPromptBundle
import com.example.model.SceneAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

data class CompletedRender(
    val record: RenderRecord,
    val inputBitmap: Bitmap,
    val outputBitmap: Bitmap
)

class RenderRepository(
    private val context: Context,
    private val cloudRenderService: CloudRenderService = CloudRenderService(),
    private val database: RenderDatabase = RenderDatabase.getInstance(context)
) {
    private val dao = database.renderHistoryDao()

    private val rendersDir: File
        get() = File(context.filesDir, "renders").apply { if (!exists()) mkdirs() }

    val renderHistory: Flow<List<RenderRecord>> = dao.observeAll()

    suspend fun loadBitmapFromUri(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw IllegalStateException("Tidak dapat membuka file gambar yang dipilih.")

        val longest = max(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (longest / sampleSize > 2048) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Gagal membaca piksel gambar dasar.")

        val orientation = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        applyExifOrientation(rawBitmap, orientation)
    }

    suspend fun loadBitmapFromDrawable(@DrawableRes drawableRes: Int): Bitmap =
        withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(context.resources, drawableRes)
                ?: throw IllegalStateException("Gagal memuat model contoh 3D.")
        }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun analyzeScene(baseBitmap: Bitmap): SceneAnalysisResult {
        return cloudRenderService.analyzeBaseImage(baseBitmap)
    }

    suspend fun renderAndSave(
        baseBitmap: Bitmap,
        sourceLabel: String,
        bundle: RenderPromptBundle
    ): CompletedRender {
        val startMs = System.currentTimeMillis()
        val renderedBitmap = cloudRenderService.renderToPhotorealistic(baseBitmap, bundle)
        val durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

        val record = withContext(Dispatchers.IO) {
            val token = UUID.randomUUID().toString().take(8)
            val timestamp = System.currentTimeMillis()
            val inputFile = File(rendersDir, "base_${timestamp}_$token.jpg")
            val outputFile = File(rendersDir, "render_${timestamp}_$token.png")

            FileOutputStream(inputFile).use { out ->
                baseBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            FileOutputStream(outputFile).use { out ->
                renderedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val draft = RenderRecord(
                createdAt = timestamp,
                sourceLabel = sourceLabel,
                styleId = bundle.style.id,
                styleLabel = bundle.style.label,
                lightingId = bundle.lighting.id,
                lightingLabel = bundle.lighting.label,
                materialId = bundle.material.id,
                materialLabel = bundle.material.label,
                modelTierId = bundle.modelTier.id,
                modelTierLabel = bundle.modelTier.label,
                aspectRatioId = bundle.aspectRatio.id,
                resolutionId = bundle.resolution.id,
                customPrompt = bundle.customPrompt,
                inputImagePath = inputFile.absolutePath,
                outputImagePath = outputFile.absolutePath,
                durationMs = durationMs
            )
            val newId = dao.insert(draft)
            draft.copy(id = newId)
        }

        return CompletedRender(
            record = record,
            inputBitmap = baseBitmap,
            outputBitmap = renderedBitmap
        )
    }

    suspend fun deleteRecord(record: RenderRecord) = withContext(Dispatchers.IO) {
        runCatching { File(record.inputImagePath).delete() }
        runCatching { File(record.outputImagePath).delete() }
        dao.deleteById(record.id)
    }

    suspend fun saveBitmapToDeviceGallery(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "Forma3D_$stamp.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Forma3D")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gagal membuat entri MediaStore di galeri.")

            try {
                resolver.openOutputStream(itemUri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("Gagal menulis gambar ke galeri.")
                    }
                } ?: throw IllegalStateException("Gagal membuka stream penyimpanan galeri.")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                "Pictures/Forma3D/$filename"
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        } else {
            val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir
            val exportDir = File(picturesDir, "Forma3D").apply { if (!exists()) mkdirs() }
            val outFile = File(exportDir, filename)
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            outFile.absolutePath
        }
    }

    suspend fun createShareUri(bitmap: Bitmap): Uri = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "shared_renders").apply { if (!exists()) mkdirs() }
        val outFile = File(shareDir, "forma3d_share_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
