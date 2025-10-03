package ai.scifly.sciflymobile.ml.service

// Represents a single detection from the model
data class Detection(
    val box: BoundingBox,
    val score: Float,
    val classId: Int
)