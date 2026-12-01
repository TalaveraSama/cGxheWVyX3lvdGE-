package com.nova.iptv.ui.screens.movies

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.nova.iptv.ui.components.CategoryChips
import com.nova.iptv.ui.components.EmptyBox
import com.nova.iptv.ui.components.ErrorBox
import com.nova.iptv.ui.components.LoadingBox
import com.nova.iptv.ui.components.PosterCard
import com.nova.iptv.ui.navigation.Routes
import com.nova.iptv.ui.viewmodel.MoviesViewModel
import com.nova.iptv.util.Resource

@Composable
fun MoviesScreen(navController: NavHostController) {
    val vm: MoviesViewModel = viewModel()
    val categories by vm.categories.collectAsState()
    val selected by vm.selectedCategory.collectAsState()
    val movies by vm.movies.collectAsState()

    Box(Modifier.fillMaxSize().padding(16.dp)) {
        if (categories is Resource.Success && selected != null) {
            CategoryChips(
                categories = (categories as Resource.Success).data,
                selectedId = selected?.id,
                onSelect = { vm.selectCategory(it) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Box(Modifier.fillMaxSize().padding(top = 56.dp)) {
            when (val m = movies) {
                is Resource.Loading -> LoadingBox()
                is Resource.Error -> ErrorBox(m.message, onRetry = { selected?.let { vm.selectCategory(it) } })
                is Resource.Success -> {
                    if (m.data.isEmpty()) {
                        EmptyBox("No hay películas en esta categoría.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 120.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(m.data, key = { it.id }) { movie ->
                                PosterCard(
                                    title = movie.name,
                                    imageUrl = movie.poster,
                                    subtitle = movie.year ?: movie.genre,
                                    onClick = { navController.navigate(Routes.movieDetail(movie.id)) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
