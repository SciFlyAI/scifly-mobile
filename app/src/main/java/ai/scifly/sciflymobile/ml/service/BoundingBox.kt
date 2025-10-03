package ai.scifly.sciflymobile.ml.service

// Represents a bounding box in (left, top, right, bottom) format
data class BoundingBox(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
)