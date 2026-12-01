package com.nova.iptv.ui.screens.movies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.nova.iptv.ui.components.ErrorBox
import com.nova.iptv.ui.components.LoadingBox
import com.nova.iptv.ui.navigation.Routes
import com.nova.iptv.ui.viewmodel.MoviesViewModel
import com.nova.iptv.util.Resource

@Composable
fun MovieDetailScreen(navController: NavHostController, movieId: String) {
    val vm: MoviesViewModel = viewModel()

    LaunchedEffect(movieId) { vm.openMovie(movieId) }

    val detail by vm.detail.collectAsState()
    when (val d = detail) {
        is Resource.Loading -> LoadingBox()
        is Resource.Error -> ErrorBox(d.message, onRetry = { vm.openMovie(movieId) })
        is Resource.Success -> {
            val movie = d.data
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AsyncImage(
                        model = movie.poster,
                        contentDescription = movie.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.height(200.dp).fillMaxWidth(0.4f).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(movie.name, style = MaterialTheme.typography.titleLarge)
                        movie.year?.let { Text("Año: $it", style = MaterialTheme.typography.bodyMedium) }
                        movie.genre?.let { Text("Género: $it", style = MaterialTheme.typography.bodyMedium) }
                        movie.rating?.let { Text("Rating: $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                Button(onClick = {
                    vm.prepare(movie)
                    navController.navigate(Routes.PLAYER)
                }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(" Reproducir")
                }
                movie.plot?.let {
                    Text("Sinopsis", style = MaterialTheme.typography.titleMedium)
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
