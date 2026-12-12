package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object OwnerPhotoStorage {
    private const val LOCAL_FILENAME = "owner_photo.jpg"

    suspend fun saveOwnerPhotoFromUri(context: Context, uri: Uri): Pair<Bitmap?, String?> =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null to null
                val rawBytes = inputStream.use { it.readBytes() }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: return@withContext null to null

                // Crop center square for crisp circular portrait in header and bills
                val side = min(decoded.width, decoded.height)
                val xOffset = (decoded.width - side) / 2
                val yOffset = (decoded.height - side) / 2
                val square = Bitmap.createBitmap(decoded, xOffset, yOffset, side, side)

                // High-res local copy (480x480) for sharp print/bill photos
                val localBitmap = Bitmap.createScaledBitmap(square, 480, 480, true)
                val localFile = File(context.filesDir, LOCAL_FILENAME)
                FileOutputStream(localFile).use { out ->
                    localBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }

                // Compact cloud copy (220x220, quality 75, ~15-30KB) for Firestore persistence across devices
                val cloudBitmap = Bitmap.createScaledBitmap(square, 220, 220, true)
                val baos = ByteArrayOutputStream()
                cloudBitmap.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

                if (square !== decoded) square.recycle()
                if (cloudBitmap !== square) cloudBitmap.recycle()

                localBitmap to base64
            } catch (_: Exception) {
                null to null
            }
        }

    fun loadLocalOrCloudOwnerPhoto(context: Context, cloudBase64: String?): Bitmap? {
        val localFile = File(context.filesDir, LOCAL_FILENAME)
        if (localFile.exists()) {
            val bmp = BitmapFactory.decodeFile(localFile.absolutePath)
            if (bmp != null) return bmp
        }
        if (!cloudBase64.isNullOrBlank()) {
            return try {
                val bytes = Base64.decode(cloudBase64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    FileOutputStream(localFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                }
                bmp
            } catch (_: Exception) {
                null
            }
        }
        return null
    }
}
