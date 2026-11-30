package com.agronomia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.components.EcoLeafIcon
import com.agronomia.ui.navigation.AppNavigation
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NetworkModule.setUserToken(
            getSharedPreferences("agronom-ia-auth", MODE_PRIVATE).getString("token", null)
        )
        enableEdgeToEdge()
        setContent {
            AgronomIaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    var showStartup by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(900)
                        showStartup = false
                    }
                    if (showStartup) {
                        StartupScreen()
                    } else {
                        AppNavigation()
                    }
                }
            }
        }
    }
}

@Composable
private fun StartupScreen() {
    val highContrast = LocalAccessibilityState.current.highContrast
    val heroShape = RoundedCornerShape(
        topStart = ExpressiveCorners.ExtraLargeIncreased,
        topEnd = ExpressiveCorners.Medium,
        bottomEnd = ExpressiveCorners.ExtraLargeIncreased,
        bottomStart = ExpressiveCorners.LargeIncreased
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(heroShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .then(
                        if (highContrast) {
                            Modifier.border(2.dp, MaterialTheme.colorScheme.outline, heroShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = "Agronom-IA",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Agronom-IA",
                    style = AgronomIaTheme.emphasizedTypography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Preparando tu espacio de cultivo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .width(140.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                strokeCap = StrokeCap.Round
            )
        }
            }
}
