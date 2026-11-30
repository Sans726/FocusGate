package com.cherry.focusgate.presentation.profile.avatar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.max

internal data class AvatarCropViewport(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val canvasWidth: Float = 1f,
    val canvasHeight: Float = 1f
) {
    fun resized(width: Float, height: Float, bitmapWidth: Float, bitmapHeight: Float): AvatarCropViewport =
        constrained(
            bitmapWidth,
            bitmapHeight,
            newCanvasWidth = width.coerceAtLeast(1f),
            newCanvasHeight = height.coerceAtLeast(1f)
        )

    fun transformed(panX: Float, panY: Float, zoom: Float, bitmapWidth: Float, bitmapHeight: Float): AvatarCropViewport =
        copy(scale = scale * zoom, offsetX = offsetX + panX, offsetY = offsetY + panY)
            .constrained(bitmapWidth, bitmapHeight)

    fun withScale(value: Float, bitmapWidth: Float, bitmapHeight: Float): AvatarCropViewport =
        copy(scale = value).constrained(bitmapWidth, bitmapHeight)

    fun reset(bitmapWidth: Float, bitmapHeight: Float): AvatarCropViewport =
        copy(scale = 1f, offsetX = 0f, offsetY = 0f)
            .constrained(bitmapWidth, bitmapHeight)

    fun minimumScale(): Float = MIN_SCALE

    private fun constrained(
        bitmapWidth: Float,
        bitmapHeight: Float,
        newCanvasWidth: Float = canvasWidth,
        newCanvasHeight: Float = canvasHeight
    ): AvatarCropViewport {
        val base = copy(canvasWidth = newCanvasWidth, canvasHeight = newCanvasHeight)
        val safeScale = base.scale.coerceIn(MIN_SCALE, MAX_SCALE)
        val fit = min(newCanvasWidth / bitmapWidth, newCanvasHeight / bitmapHeight)
        val cropDiameter = min(newCanvasWidth, newCanvasHeight) * CROP_RADIUS_RATIO * 2f
        val maxX = ((bitmapWidth * fit * safeScale) - cropDiameter).coerceAtLeast(0f) / 2f
        val maxY = ((bitmapHeight * fit * safeScale) - cropDiameter).coerceAtLeast(0f) / 2f
        return base.copy(
            scale = safeScale,
            offsetX = base.offsetX.coerceIn(-maxX, maxX),
            offsetY = base.offsetY.coerceIn(-maxY, maxY)
        )
    }

    private companion object {
        const val MIN_SCALE = 0.2f
        const val MAX_SCALE = 5f
    }
}

internal data class AvatarCropTransform(
    val bitmapCenterX: Float,
    val bitmapCenterY: Float,
    val renderedScale: Float,
    val outputOffsetX: Float,
    val outputOffsetY: Float
)

internal fun calculateAvatarCropTransform(
    bitmapWidth: Float,
    bitmapHeight: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    outputSize: Int = AVATAR_OUTPUT_SIZE
): AvatarCropTransform {
    val fitScale = min(canvasWidth / bitmapWidth, canvasHeight / bitmapHeight)
    val cropRadiusOnCanvas = min(canvasWidth, canvasHeight) * CROP_RADIUS_RATIO
    val outputToCropScale = outputSize / (cropRadiusOnCanvas * 2f)

    return AvatarCropTransform(
        bitmapCenterX = bitmapWidth / 2f,
        bitmapCenterY = bitmapHeight / 2f,
        renderedScale = fitScale * scale * outputToCropScale,
        outputOffsetX = outputSize / 2f + offsetX * outputToCropScale,
        outputOffsetY = outputSize / 2f + offsetY * outputToCropScale
    )
}

internal fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? =
    try {
        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
        val decoded = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
            ?: return null
        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { postScale(-1f, 1f); postRotate(270f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { postScale(-1f, 1f); postRotate(90f) }
            }
        }
        if (matrix.isIdentity) decoded else Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, matrix, true
        ).also { rotated -> if (rotated !== decoded) decoded.recycle() }
    } catch (_: Exception) {
        null
    }

internal fun cropAvatarBytesFullscreen(
    bitmap: Bitmap,
    canvasW: Float,
    canvasH: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): ByteArray {
    val output = cropAvatarBitmapFullscreen(bitmap, canvasW, canvasH, scale, offsetX, offsetY)
    return ByteArrayOutputStream().use { outputBytes ->
        output.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputBytes)
        output.recycle()
        outputBytes.toByteArray()
    }
}

internal fun cropAvatarBitmapFullscreen(
    bitmap: Bitmap,
    canvasW: Float,
    canvasH: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float
): Bitmap {
    val transform = calculateAvatarCropTransform(
        bitmapWidth = bitmap.width.toFloat(),
        bitmapHeight = bitmap.height.toFloat(),
        canvasWidth = canvasW,
        canvasHeight = canvasH,
        scale = scale,
        offsetX = offsetX,
        offsetY = offsetY
    )
    val output = Bitmap.createBitmap(
        AVATAR_OUTPUT_SIZE,
        AVATAR_OUTPUT_SIZE,
        Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(output)
    val backdropScale = max(
        AVATAR_OUTPUT_SIZE / bitmap.width.toFloat(),
        AVATAR_OUTPUT_SIZE / bitmap.height.toFloat()
    )
    val backdropMatrix = Matrix().apply {
        postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
        postScale(backdropScale, backdropScale)
        postTranslate(AVATAR_OUTPUT_SIZE / 2f, AVATAR_OUTPUT_SIZE / 2f)
    }
    val matrix = Matrix().apply {
        postTranslate(-transform.bitmapCenterX, -transform.bitmapCenterY)
        postScale(transform.renderedScale, transform.renderedScale)
        postTranslate(transform.outputOffsetX, transform.outputOffsetY)
    }

    canvas.drawBitmap(bitmap, backdropMatrix, null)
    canvas.drawColor(android.graphics.Color.argb(150, 15, 23, 32))
    canvas.drawBitmap(bitmap, matrix, null)

    return output
}

private const val AVATAR_OUTPUT_SIZE = 768
private const val JPEG_QUALITY = 92
internal const val CROP_RADIUS_RATIO = 0.36f
