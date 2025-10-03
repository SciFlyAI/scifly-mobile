package ai.scifly.sciflymobile.ml.service

import android.graphics.Bitmap
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Represents a single tile (or crop) of a larger image.
 *
 * @param x1 The starting x-coordinate of the tile in the original image.
 * @param y1 The starting y-coordinate of the tile in the original image.
 * @param x2 The ending x-coordinate of the tile in the original image.
 * @param y2 The ending y-coordinate of the tile in the original image.
 */
data class Tile(
    val x1: Int,
    val y1: Int,
    val x2: Int,
    val y2: Int
) {
    val width: Int get() = x2 - x1
    val height: Int get() = y2 - y1
}

/**
 * Translates the sophisticated tiling logic from the provided Python implementation.
 *
 * This function calculates tile positions to ensure full coverage of a large image,
 * dynamically adjusting the stride between tiles to fit them perfectly. This prevents
 * edge cases where parts of the image might be missed.
 *
 * @param largeBitmap The high-resolution source image.
 * @param tileWidth The target width of each tile (e.g., 512).
 * @param tileHeight The target height of each tile (e.g., 512).
 * @return A list of Tile objects, each defining the coordinates for a crop.
 */
fun getTiles(largeBitmap: Bitmap, tileWidth: Int, tileHeight: Int): List<Tile> {
    val imageWidth = largeBitmap.width
    val imageHeight = largeBitmap.height

    // Pre-check to ensure the image is larger than the tile size.
    require(imageWidth >= tileWidth && imageHeight >= tileHeight) {
        "Image dimensions (${imageWidth}x${imageHeight}) must be larger than tile dimensions (${tileWidth}x${tileHeight})."
    }

    val tiles = mutableListOf<Tile>()

    // Calculate the number of patches/tiles needed in each dimension.
    // This is equivalent to Python's math.ceil(1 / (tile_size / image_size)).
    val numPatchesX = ceil(imageWidth.toDouble() / tileWidth).toInt()
    val numPatchesY = ceil(imageHeight.toDouble() / tileHeight).toInt()

    var offsetX = 0
    for (i in 0 until numPatchesX) {
        var offsetY = 0
        for (j in 0 until numPatchesY) {
            val x1 = offsetX
            val y1 = offsetY
            val x2 = offsetX + tileWidth
            val y2 = offsetY + tileHeight

            // Add the calculated tile to our list.
            tiles.add(Tile(x1, y1, x2, y2))

            // --- Dynamic Stride Calculation (Core Logic) ---
            // Calculate the next y-offset. This ensures the last tile aligns perfectly with the image edge.
            val remainingPatchesY = numPatchesY - j
            if (remainingPatchesY > 1) {
                val shiftY = ((remainingPatchesY - (imageHeight - offsetY).toDouble() / tileHeight) /
                        (remainingPatchesY - 1 + 1e-15))
                offsetY += (tileHeight - tileHeight * shiftY).roundToInt()
            }
        }
        // --- Dynamic Stride Calculation (Core Logic) ---
        // Calculate the next x-offset for the next column of tiles.
        val remainingPatchesX = numPatchesX - i
        if (remainingPatchesX > 1) {
            val shiftX = ((remainingPatchesX - (imageWidth - offsetX).toDouble() / tileWidth) /
                    (remainingPatchesX - 1 + 1e-15))
            offsetX += (tileWidth - tileWidth * shiftX).roundToInt()
        }
    }

    return tiles
}