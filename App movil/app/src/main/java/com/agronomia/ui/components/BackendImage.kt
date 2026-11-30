package com.agronomia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.agronomia.data.remote.NetworkModule
import com.agronomia.util.Constants
import okhttp3.Headers

/** Carga fotos privadas del usuario usando el token de su sesión activa. */
@Composable
fun BackendImage(
    imageRef: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val backendUrlPrefix = remember { Constants.BACKEND_BASE_URL.trimEnd('/') + "/" }
    val imageUrl = remember(imageRef) {
        when {
            imageRef.startsWith("http://") || imageRef.startsWith("https://") ||
                imageRef.startsWith("content://") || imageRef.startsWith("file://") -> imageRef
            else -> Constants.backendUrl(imageRef)
        }
    }
    val token = NetworkModule.currentUserToken()
    val request = remember(imageUrl, token) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .apply {
                if (!token.isNullOrBlank() && imageUrl.startsWith(backendUrlPrefix)) {
                    headers(Headers.Builder().add("Authorization", "Bearer $token").build())
                }
            }
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = EcoLeafIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    )
}
