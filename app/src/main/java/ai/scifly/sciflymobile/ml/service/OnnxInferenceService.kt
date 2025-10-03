package ai.scifly.sciflymobile.ml.service

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OnnxValue
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
//import javax.inject.Inject
//import javax.inject.Singleton
import java.nio.FloatBuffer
import java.util.Optional


import ai.scifly.sciflymobile.util.ImageLoaderDebug
import ai.scifly.sciflymobile.R
import android.graphics.Bitmap
import kotlin.math.min
import kotlin.random.Random

//@Singleton
//class OnnxInferenceService @Inject constructor(
//    private val context: Context
//) {}
class OnnxInferenceService(private val context: Context) {
    private val environment = OrtEnvironment.getEnvironment()
//    private val allocator = environment.allocator
    private var session: OrtSession? = null

    suspend fun initializeModel(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (session == null) {
                // Load model from raw resources
                val modelBytes = context.resources.openRawResource(
                    R.raw.yolov5s_nonms_20220707_last
                ).use { it.readBytes() }
                session = environment.createSession(modelBytes)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Debug method: Run inference on hardcoded test image
     */
    suspend fun debugRunInference(): Result<List<Detection>> = withContext(Dispatchers.IO) {
        try {
            // Ensure model is loaded
            if (session == null) {
                initializeModel().getOrThrow()
            }

            // Input dimensions
            val batchSize = 1L
            val channels = 3L // For an RGB image
            val height = 512L
            val width = 512L

            // Load debug image
            val testBitmap = ImageLoaderDebug.loadTestImageAsBitmap(
                context
            )
            val inputArray = ImageLoaderDebug.bitmapToFloatArray(testBitmap)

            // Run inference
            // The shape of the input tensor
            val inputShape = longArrayOf(batchSize, channels, height, width)

            // Create a FloatBuffer and put the inputArray into it
            val inputBuffer = FloatBuffer.wrap(inputArray)

            // Create the OnnxTensor from the FloatBuffer
            val tensor = OnnxTensor.createTensor(environment, inputBuffer, inputShape)

            // Run inference
            val outputs = session!!.run(mapOf("images" to tensor))

            // 1. Get the output value by name. This returns an Optional<OnnxValue>.
            val optionalOutput: Optional<OnnxValue> = outputs.get("output")

            // 2. Safely extract the OnnxTensor from the Optional.
            if (optionalOutput.isPresent) {
                val outputTensor = optionalOutput.get() as OnnxTensor
                // TODO: use floatBuffer
                // val outputBuffer = outputTensor.floatBuffer
                // val shape = outputTensor.info.shape
                // val detections = parseModelOutput(outputBuffer, shape[1].toInt(), shape[2].toInt())
                val resultMatrix = outputTensor.value as Array<Array<FloatArray>>

                // Parse the raw output into a list of detections
                val detections = parseModelOutput(resultMatrix[0]) // Pass the [16128, 6] matrix

                Result.success(detections)
            } else {
                // This is a critical error: the model didn't produce the expected output.
                Result.failure(Exception("Model did not produce an output named 'output'"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Production method: Run inference on provided input
     */
    suspend fun runInference(inputArray: FloatArray): Result<List<Detection>> = withContext(Dispatchers.IO) {
        return@withContext try {
            // Ensure model is loaded
            if (session == null) {
                initializeModel().getOrThrow()
            }

            // Input dimensions
            val batchSize = 1L
            val channels = 3L // For an RGB image
            val height = 512L
            val width = 512L

            // The shape of the input tensor
            val inputShape = longArrayOf(batchSize, channels, height, width)

            // Create a FloatBuffer and put the inputArray into it
            val inputBuffer = FloatBuffer.wrap(inputArray)

            // Create the OnnxTensor from the FloatBuffer
            val tensor = OnnxTensor.createTensor(environment, inputBuffer, inputShape)

            // Run inference
            val outputs = session!!.run(mapOf("images" to tensor))

            // 1. Get the output value by name. This returns an Optional<OnnxValue>.
            val optionalOutput: Optional<OnnxValue> = outputs.get("output")

            // 2. Safely extract the OnnxTensor from the Optional.
            if (optionalOutput.isPresent) {
                val outputTensor = optionalOutput.get() as OnnxTensor
                // TODO: use floatBuffer
                val resultMatrix = outputTensor.value as Array<Array<FloatArray>>

                // Parse the raw output into a list of detections
                val detections = parseModelOutput(resultMatrix[0]) // Pass the [16128, 6] matrix

                Result.success(detections)
                // Result.success(outputTensor)
            } else {
                // This is a critical error: the model didn't produce the expected output.
                Result.failure(Exception("Model did not produce an output named 'output'"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

suspend fun runSlidingWindowInference(
    largeBitmap: Bitmap,
    onnxService: OnnxInferenceService // Pass the service as a dependency
): List<Detection> {
    // TODO: test this function
    val inputWidth = 512
    val inputHeight = 512
    val allDetections = mutableListOf<Detection>()

    // 1. Generate all the image tiles
    val tiles = getTiles(largeBitmap, inputWidth, inputHeight)

    // 2. Run inference on each tile
    for (tile in tiles) {
        // Create the cropped bitmap for the current tile on the fly.
        val tileBitmap = Bitmap.createBitmap(
            largeBitmap,
            tile.x1,
            tile.y1,
            tile.width,
            tile.height
        )
        // Preprocess the tile bitmap into a float array
        val inputArray = ImageLoaderDebug.bitmapToFloatArray(tileBitmap)

        // Run inference
        val detections = onnxService.runInference(inputArray)

        detections.onSuccess { listDetections ->
            // Adjust coordinates to the original image's space
            listDetections.forEach { detection ->
                val newBox = BoundingBox(
                    x1 = detection.box.x1 + tile.x1,
                    y1 = detection.box.y1 + tile.y1,
                    x2 = detection.box.x2 + tile.x1,
                    y2 = detection.box.y2 + tile.y1
                )
                allDetections.add(detection.copy(box = newBox))
            }
        }.onFailure {
            // Handle or log the error for the specific tile
            println("Inference failed for tile at (${tile.x1}, ${tile.y1}): ${it.message}")
        }
    }

    // 3. Apply NMS/WBF to the aggregated detections
    // You will need to find or implement NMS/WBF algorithms in Kotlin.
    val finalDetections = applyNms(allDetections, iouThreshold = 0.25f)
    // val finalDetections = applyWbf(allDetections, ...)

    return finalDetections
}

/**
 * Parses the raw [16128, 6] float matrix from the ONNX model into a list of detections.
 *
 * It filters detections by a confidence threshold and converts bounding boxes from
 * [center_x, center_y, width, height] to [x1, y1, x2, y2] format.
 *
 * @param outputMatrix The [16128, 6] float matrix from the model output.
 * @return A list of structured Detection objects.
 */
fun parseModelOutput(outputMatrix: Array<FloatArray>): List<Detection> {
    val detections = mutableListOf<Detection>()
    val scoreThreshold = 0.45f // default threshold (higher means fewer, but more confident, detections)

    // The matrix has a shape of [16128, 6]. We iterate through each of the 16,128 potential detections.
    for (row in outputMatrix) {
        // ASSUMPTION: The 6 values are [xc, yc, w, h, score, class_id]
        val score = row[4]

        // Only process detections that are confident enough.
        if (score >= scoreThreshold) {
            val xc = row[0]
            val yc = row[1]
            val w = row[2]
            val h = row[3]
            val classId = row[5].toInt()

            // Convert from [center_x, center_y, width, height] to [x1, y1, x2, y2]
            val box = BoundingBox(
                x1 = xc - w / 2,
                y1 = yc - h / 2,
                x2 = xc + w / 2,
                y2 = yc + h / 2
            )

            detections.add(Detection(box, score, classId))
        }
    }
    return detections
}

/**
 * Placeholder for a Non-Maximum Suppression implementation.
 */
fun applyNms(detections: List<Detection>, iouThreshold: Float): List<Detection> {
    // --- TODO: IMPLEMENT THIS ---
    // NMS logic involves:
    // 1. Sorting detections by score.
    // 2. Iterating and discarding boxes that have a high IoU (Intersection over Union) with a higher-scoring box.
    println("Applying NMS to ${detections.size} detections...")
    // --- STUB: random sampling ---
    // return detections // Return filtered list
    // If there are no detections, return an empty list right away.
    if (detections.isEmpty()) {
        return emptyList()
    }

    // --- Random Sampling Logic ---
    // 1. Define how many detections we want to keep.
    //    Let's aim for 20% of the original number, but no more than 100, for example.
    val desiredCount = (detections.size * 0.2).toInt()
    val sampleSize = min(desiredCount, 100).coerceAtLeast(1) // Ensure we take at least 1 if the list is not empty.


    // 2. Shuffle the list to randomize the order of detections.
    //    We pass a Random instance for better reproducibility if needed.
    val shuffledDetections = detections.shuffled(Random.Default)

    // 3. Take the first 'sampleSize' detections from the shuffled list.
    val sampledList = shuffledDetections.take(sampleSize)

    // Log a message to the console so you know the stub is being used.
    println("--- STUB: NMS [ACTIVE] ---")
    println("Randomly sampled ${sampledList.size} detections from an input of ${detections.size}.")

    return sampledList
}
