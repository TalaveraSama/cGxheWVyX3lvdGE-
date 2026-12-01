package com.nova.iptv.ui.screens.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.nova.iptv.ui.components.CategoryChips
import com.nova.iptv.ui.components.ChannelRowItem
import com.nova.iptv.ui.components.EmptyBox
import com.nova.iptv.ui.components.ErrorBox
import com.nova.iptv.ui.components.LoadingBox
import com.nova.iptv.ui.navigation.Routes
import com.nova.iptv.ui.viewmodel.LiveViewModel
import com.nova.iptv.util.Resource

@Composable
fun LiveScreen(navController: NavHostController) {
    val vm: LiveViewModel = viewModel()
    val categories by vm.categories.collectAsState()
    val selected by vm.selectedCategory.collectAsState()
    val channels by vm.channels.collectAsState()
    val epg by vm.epg.collectAsState()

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
            when (val c = channels) {
                is Resource.Loading -> LoadingBox()
                is Resource.Error -> ErrorBox(c.message, onRetry = { selected?.let { vm.selectCategory(it) } })
                is Resource.Success -> {
                    if (c.data.isEmpty()) {
                        EmptyBox("No hay canales en esta categoría.")
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            items(c.data, key = { it.id }) { channel ->
                                ChannelRowItem(
                                    channel = channel,
                                    epg = epg[channel.id],
                                    selected = false,
                                    onPlay = {
                                        vm.loadEpg(channel)
                                        vm.prepare(channel)
                                        navController.navigate(Routes.PLAYER)
                                    },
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
