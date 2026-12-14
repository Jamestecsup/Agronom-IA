package com.agronomia.ui.auth

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.agronomia.data.remote.NetworkModule
import com.agronomia.ui.theme.AgronomIaTheme
import com.agronomia.ui.theme.ExpressiveCorners
import com.agronomia.ui.theme.LocalAccessibilityState

@Composable
fun AccountSettingsScreen(modifier: Modifier = Modifier) {
    val activity = LocalContext.current as? Activity
    val username = activity?.getSharedPreferences("agronom-ia-auth", 0)?.getString("username", null)
    val highContrast = LocalAccessibilityState.current.highContrast

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveCorners.ExtraLarge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (highContrast) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        }
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Cuenta",
                style = AgronomIaTheme.emphasizedTypography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tus nuevas identificaciones y conversaciones se guardan en la cuenta activa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (NetworkModule.currentUserToken() == null) "Sin sesión activa" else "${username ?: "Cuenta activa"} · sesión activa; preferencias y credenciales sincronizadas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            FilledTonalButton(
                onClick = {
                    activity?.getSharedPreferences("agronom-ia-auth", 0)
                        ?.edit()?.remove("token")?.remove("username")?.apply()
                    NetworkModule.setUserToken(null)
                    activity?.recreate()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = ExpressiveCorners.Full,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(
                    text = "Cerrar sesión",
                    style = AgronomIaTheme.emphasizedTypography.labelLarge
                )
            }
        }
    }
}
