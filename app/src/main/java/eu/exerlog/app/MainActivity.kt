package eu.exerlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import eu.exerlog.app.ui.navigation.ExerLogNavGraph
import eu.exerlog.app.ui.theme.ExerLogTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExerLogTheme {
                ExerLogNavGraph()
            }
        }
    }
}
