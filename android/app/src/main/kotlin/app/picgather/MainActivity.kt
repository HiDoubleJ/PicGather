package app.picgather

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.picgather.core.designsystem.PgTheme
import app.picgather.core.designsystem.PicGatherTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PicGatherTheme {
                HomePlaceholder()
            }
        }
    }
}

@Composable
private fun HomePlaceholder() {
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(PgTheme.spacing.md),
            contentAlignment = Alignment.Center
        ) {
            Text(text = stringResource(R.string.home_placeholder))
        }
    }
}
