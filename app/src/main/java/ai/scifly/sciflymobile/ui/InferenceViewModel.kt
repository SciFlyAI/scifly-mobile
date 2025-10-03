package ai.scifly.sciflymobile.ui

import ai.scifly.sciflymobile.ml.service.Detection
import ai.scifly.sciflymobile.ml.service.OnnxInferenceService
import ai.scifly.sciflymobile.ml.service.runSlidingWindowInference
import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InferenceViewModel : ViewModel() {

    // Private mutable state for internal updates
    private val _imageBitmap = mutableStateOf<ImageBitmap?>(null)
    private val _detections = mutableStateOf<List<Detection>>(emptyList())
    private val _isLoading = mutableStateOf(false)
    private val _originalImageSize = mutableStateOf<Pair<Int, Int>?>(null)

    // Public, immutable state exposed to the UI
    val imageBitmap: State<ImageBitmap?> = _imageBitmap
    val detections: State<List<Detection>> = _detections
    val isLoading: State<Boolean> = _isLoading
    val originalImageSize: State<Pair<Int, Int>?> = _originalImageSize

    /**
     * The main function to trigger inference.
     * It's a coroutine that handles loading, inference, and state updates.
     */
    fun runInference(context: Context, @DrawableRes drawableId: Int, onnxService: OnnxInferenceService) {
        viewModelScope.launch(Dispatchers.IO) {
            // Set loading state to true on the main thread
            withContext(Dispatchers.Main) {
                _isLoading.value = true
                _detections.value = emptyList() // Clear previous detections
            }

            try {
                // 1. Load the full-resolution bitmap from resources
                val largeBitmap = BitmapFactory.decodeResource(context.resources, drawableId)
                _originalImageSize.value = Pair(largeBitmap.width, largeBitmap.height)


                // Update the UI with the image to be processed (on the main thread)
                withContext(Dispatchers.Main) {
                    _imageBitmap.value = largeBitmap.asImageBitmap()
                }

                // 2. Run the heavy sliding-window inference on the IO dispatcher
                val finalDetections = runSlidingWindowInference(largeBitmap, onnxService)

                // 3. Update the UI with the final detections (on the main thread)
                withContext(Dispatchers.Main) {
                    _detections.value = finalDetections
                }

            } catch (e: Exception) {
                // Handle any errors during the process
                e.printStackTrace()
            } finally {
                // Ensure loading state is turned off (on the main thread)
                withContext(Dispatchers.Main) {
                    _isLoading.value = false
                }
            }
        }
    }
}
