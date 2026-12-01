package com.nova.iptv.ui.screens.series

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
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
import com.nova.iptv.data.model.domain.Episode
import com.nova.iptv.ui.components.ErrorBox
import com.nova.iptv.ui.components.LoadingBox
import com.nova.iptv.ui.components.PosterImage
import com.nova.iptv.ui.navigation.Routes
import com.nova.iptv.ui.viewmodel.SeriesViewModel
import com.nova.iptv.util.Resource

@Composable
fun SeriesDetailScreen(navController: NavHostController, seriesId: String) {
    val vm: SeriesViewModel = viewModel()

    LaunchedEffect(seriesId) { vm.openSeries(seriesId) }

    val detail by vm.detail.collectAsState()
    when (val d = detail) {
        is Resource.Loading -> LoadingBox()
        is Resource.Error -> ErrorBox(d.message, onRetry = { vm.openSeries(seriesId) })
        is Resource.Success -> {
            val series = d.data
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AsyncImage(
                        model = series.info.poster,
                        contentDescription = series.info.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.height(200.dp).fillMaxWidth(0.4f).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(series.info.name, style = MaterialTheme.typography.titleLarge)
                        series.info.year?.let { Text("Año: $it", style = MaterialTheme.typography.bodyMedium) }
                        series.info.genre?.let { Text("Género: $it", style = MaterialTheme.typography.bodyMedium) }
                        series.info.rating?.let { Text("Rating: $it", style = MaterialTheme.typography.bodyMedium) }
                    }
                }
                series.info.plot?.let {
                    Text("Sinopsis", style = MaterialTheme.typography.titleMedium)
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (series.seasons.isEmpty()) {
                    Text("Esta serie no tiene episodios disponibles.", style = MaterialTheme.typography.bodyMedium)
                }

                series.seasons.toSortedMap().forEach { (seasonNum, episodes) ->
                    Text("Temporada $seasonNum", style = MaterialTheme.typography.titleMedium)
                    episodes.forEach { ep ->
                        EpisodeRow(episode = ep) {
                            vm.prepare(ep)
                            navController.navigate(Routes.PLAYER)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PosterImage(
                url = episode.poster,
                contentDescription = episode.title,
                modifier = Modifier.height(56.dp).fillMaxWidth(0.22f).clip(RoundedCornerShape(8.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                val label = buildString {
                    episode.episodeNum?.let { append("E$it · ") }
                    append(episode.title ?: "Episodio")
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                episode.plot?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
