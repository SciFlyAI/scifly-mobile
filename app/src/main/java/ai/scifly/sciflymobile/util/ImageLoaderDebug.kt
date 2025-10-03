package ai.scifly.sciflymobile.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import ai.scifly.sciflymobile.R

object ImageLoaderDebug {
    /**
     * Loads a test image from drawable resources.
     * Note: In the final app, the ViewModel loads the image directly. This function
     * can be used for isolated debugging.
     */
    fun loadTestImageAsBitmap(context: Context): Bitmap {
        return BitmapFactory.decodeResource(
            context.resources,
            R.drawable.dji_0020 // Ensure this resource name is all lowercase
        )
    }

    /**
     * Converts a Bitmap to a FloatArray suitable for a model expecting NCHW input.
     *
     * This function normalizes pixel values to the [0, 1] range and arranges them
     * in a planar format (all R values, then all G values, then all B values).
     *
     * @param bitmap The input Bitmap (e.g., a 512x512 tile).
     * @return A FloatArray of the correct size (3 * width * height) with the image data.
     */
    fun bitmapToFloatArray(bitmap: Bitmap): FloatArray {
        val width = bitmap.width
        val height = bitmap.height

        // 1. Get all pixel data at once. Each Int contains ARGB values.
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // 2. Allocate a FloatArray with the correct size for 3 channels (R, G, B).
        val floatArray = FloatArray(3 * height * width)

        // 3. Iterate through each pixel and place its channel values into the correct planes.
        for (i in 0 until width * height) {
            val pixel = pixels[i]
            // Extract and normalize R, G, B values to [0, 1].
            val r = ((pixel shr 16) and 0xFF) / 255.0f
            val g = ((pixel shr 8) and 0xFF) / 255.0f
            val b = (pixel and 0xFF) / 255.0f

            // Place the R, G, and B values into their respective channel "planes".
            // Plane 1: Red channel data
            floatArray[i] = r
            // Plane 2: Green channel data (offset by the size of one full channel)
            floatArray[i + width * height] = g
            // Plane 3: Blue channel data (offset by the size of two full channels)
            floatArray[i + 2 * width * height] = b
        }

        return floatArray
    }
}
