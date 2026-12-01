package com.nova.iptv.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel

/**
 * Retains nothing heavy; the ExoPlayer instance is owned by the PlayerScreen
 * composable. Exists so the player destination has a stable ViewModel owner.
 */
class PlayerViewModel(app: Application) : AndroidViewModel(app)
