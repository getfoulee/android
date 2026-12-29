package com.eno33.foulee.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eno33.foulee.R
import com.eno33.foulee.ui.theme.FouleeTheme

/** Privacy rationale that Health Connect opens from its permission screen. */
class PrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FouleeTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ScreenColumn(R.string.privacy_title) {
                        listOf(
                            R.string.privacy_read,
                            R.string.privacy_why,
                            R.string.privacy_local,
                            R.string.privacy_write,
                            R.string.privacy_remove,
                        ).forEach {
                            Text(
                                stringResource(it),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
