package ai.scifly.sciflymobile.util

import android.graphics.Bitmap

// Data class to split an image into tiles
data class ImageTile(val bitmap: Bitmap, val originX: Int, val originY: Int)

/**
 * Creates a series of overlapping tiles from a large bitmap.
 *
 * @param largeBitmap The high-resolution source image.
 * @param windowSize The width and height of each tile (e.g., 512).
 * @param stride The distance to move the window for the next tile. A smaller stride means more overlap.
 * @return A list of ImageTile objects.
 */
fun createTiles(largeBitmap: Bitmap, windowSize: Int, stride: Int): List<ImageTile> {
    val tiles = mutableListOf<ImageTile>()
    val largeWidth = largeBitmap.width
    val largeHeight = largeBitmap.height

    for (y in 0..largeHeight - windowSize step stride) {
        for (x in 0..largeWidth - windowSize step stride) {
            // Crop the original bitmap to create the tile
            val tileBitmap = Bitmap.createBitmap(largeBitmap, x, y, windowSize, windowSize)
            tiles.add(ImageTile(tileBitmap, x, y))
        }
    }
    return tiles
}
