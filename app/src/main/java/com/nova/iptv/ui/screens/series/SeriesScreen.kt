package com.nova.iptv.ui.screens.series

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
import com.nova.iptv.ui.viewmodel.SeriesViewModel
import com.nova.iptv.util.Resource

@Composable
fun SeriesScreen(navController: NavHostController) {
    val vm: SeriesViewModel = viewModel()
    val categories by vm.categories.collectAsState()
    val selected by vm.selectedCategory.collectAsState()
    val series by vm.series.collectAsState()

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
            when (val s = series) {
                is Resource.Loading -> LoadingBox()
                is Resource.Error -> ErrorBox(s.message, onRetry = { selected?.let { vm.selectCategory(it) } })
                is Resource.Success -> {
                    if (s.data.isEmpty()) {
                        EmptyBox("No hay series en esta categoría.")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 120.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(s.data, key = { it.id }) { item ->
                                PosterCard(
                                    title = item.name,
                                    imageUrl = item.poster,
                                    subtitle = item.year ?: item.genre,
                                    onClick = { navController.navigate(Routes.seriesDetail(item.id)) },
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
