package ai.scifly.sciflymobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.activity.viewModels

import ai.scifly.sciflymobile.ml.service.OnnxInferenceService
import ai.scifly.sciflymobile.ui.InferenceScreen
import ai.scifly.sciflymobile.ui.InferenceViewModel
import ai.scifly.sciflymobile.ui.theme.SciFlyMobileTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface

class MainActivity : ComponentActivity() {
//    private val onnxService = OnnxInferenceService(this)
    lateinit var onnxService: OnnxInferenceService
        private set

    // Use the delegate to get a reference to the ViewModel
    private val viewModel: InferenceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onnxService = OnnxInferenceService(this)  // ONNX instance

        enableEdgeToEdge()
        setContent {
            SciFlyMobileTheme {
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//                    Greeting(
//                        name = "SciFly Mobile",
//                        modifier = Modifier.padding(innerPadding)
//                    )
//                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Display our main screen, passing the ViewModel instance
                    InferenceScreen(viewModel = viewModel)
                }

            }
        }
    }
}

//@Composable
//fun Greeting(name: String, modifier: Modifier = Modifier) {
//    Text(
//        text = "Mobile $name!",
//        modifier = modifier
//    )
//}
//
//@Preview(showBackground = true)
//@Composable
//fun GreetingPreview() {
//    SciFlyMobileTheme {
//        Greeting("SciFly")
//    }
//}