package ai.scifly.sciflymobile.ui

import ai.scifly.sciflymobile.MainActivity
import ai.scifly.sciflymobile.R
import ai.scifly.sciflymobile.ml.service.Detection
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun InferenceScreen(viewModel: InferenceViewModel) {
    // Get the current context, needed to load drawables
    val context = LocalContext.current

    // Observe the state from the ViewModel
    val imageBitmap by viewModel.imageBitmap
    val detections by viewModel.detections
    val isLoading by viewModel.isLoading
    val originalImageSize by viewModel.originalImageSize

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- Buttons Section ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // ASSUMPTION: You have three images named test_image_1, test_image_2, test_image_3
            Button(onClick = { viewModel.runInference(context, R.drawable.dji_0014, (context as MainActivity).onnxService) }, enabled = !isLoading) {
                Text("Image 1")
            }
            Button(onClick = { viewModel.runInference(context, R.drawable.dji_0020, (context as MainActivity).onnxService) }, enabled = !isLoading) {
                Text("Image 2")
            }
            Button(onClick = { viewModel.runInference(context, R.drawable.dji_0418_00000002, (context as MainActivity).onnxService) }, enabled = !isLoading) {
                Text("Image 3")
            }
        }

        // --- Canvas and Loading Indicator Section ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            imageBitmap?.let { bitmap ->
                DetectionCanvas(
                    bitmap = bitmap,
                    detections = detections,
                    originalWidth = originalImageSize?.first ?: 1,
                    originalHeight = originalImageSize?.second ?: 1
                )
            }
            if (isLoading) {
                CircularProgressIndicator()
            }
        }
    }
}


@Composable
fun DetectionCanvas(
    bitmap: ImageBitmap,
    detections: List<Detection>,
    originalWidth: Int,
    originalHeight: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // --- 1. Draw the Image ---
        // Calculate the destination size to draw the image, maintaining aspect ratio
        val canvasWidth = size.width
        val canvasHeight = size.height
        val imageAspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val canvasAspectRatio = canvasWidth / canvasHeight

        val dstSize = if (imageAspectRatio > canvasAspectRatio) {
            IntSize((canvasWidth).toInt(), (canvasWidth / imageAspectRatio).toInt())
        } else {
            IntSize((canvasHeight * imageAspectRatio).toInt(), (canvasHeight).toInt())
        }

        // Center the image on the canvas
        val dstOffset = IntOffset(
            ((canvasWidth - dstSize.width) / 2).toInt(),
            ((canvasHeight - dstSize.height) / 2).toInt()
        )

        drawImage(
            image = bitmap,
            dstOffset = dstOffset,
            dstSize = dstSize
        )

        // --- 2. Draw Bounding Boxes ---
        // Calculate the scaling factor between the original image and the displayed image
        val scaleX = dstSize.width.toFloat() / originalWidth
        val scaleY = dstSize.height.toFloat() / originalHeight

        detections.forEach { detection ->
            val box = detection.box
            drawRect(
                color = Color.Green,
                topLeft = Offset(
                    x = (box.x1 * scaleX) + dstOffset.x,
                    y = (box.y1 * scaleY) + dstOffset.y
                ),
                size = Size(
                    width = (box.x2 - box.x1) * scaleX,
                    height = (box.y2 - box.y1) * scaleY
                ),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
