package studio.codex.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import studio.codex.ai.navigation.CodeXRoot
import studio.codex.ai.ui.theme.CodeXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CodeXTheme {
                CodeXRoot()
            }
        }
    }
}
