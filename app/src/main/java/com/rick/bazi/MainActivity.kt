package com.rick.bazi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.rick.bazi.ui.theme.BaziTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BaziTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    BaziApp(
//                        name = "Rick",
//                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
