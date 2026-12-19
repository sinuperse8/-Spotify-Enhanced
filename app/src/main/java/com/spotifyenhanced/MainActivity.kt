package com.spotifyenhanced

import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image

class MainActivity : ComponentActivity() {
    private val sessionManager by lazy { getSystemService(MediaSessionManager::class.java) }
    private val listenerComponent by lazy { ComponentName(this, SpotifyNotificationListener::class.java) }
    private var controller: MediaController? = null
    private var songTitle by mutableStateOf("Nothing playing")
    private var artist by mutableStateOf("Start playing something on Spotify")
    private var albumArt by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    private var isPlaying by mutableStateOf(false)
    private var hasAccess by mutableStateOf(false)

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { refreshSession() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("SPOTIFY ENHANCED", color = Color(0xFF1ED760), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Spacer(Modifier.height(30.dp))
                        AnimatedContent(targetState = albumArt, label = "album-art") { art ->
                            if (art != null) {
                                Image(bitmap = art, contentDescription = "Album artwork", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).height(300.dp))
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF101010)),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("♫", color = Color(0xFF1ED760), fontSize = 88.sp)
                                    Text("YOUR MUSIC, YOUR STYLE", color = Color.Gray, fontSize = 11.sp, letterSpacing = 2.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(28.dp))
                        AnimatedContent(targetState = songTitle, label = "song-title") { title ->
                            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
                        }
                        Text(artist, color = Color.LightGray, fontSize = 15.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(28.dp))
                        Slider(value = if (isPlaying) 0.62f else 0.35f, onValueChange = {}, enabled = false, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                            Button(onClick = { controller?.transportControls?.skipToPrevious() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF181818))) { Text("◀|", color = Color.White) }
                            Button(onClick = { controller?.transportControls?.let { if (isPlaying) it.pause() else it.play() } }, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1ED760)), modifier = Modifier.size(72.dp)) {
                                Text(if (isPlaying) "Ⅱ" else "▶", color = Color.Black, fontSize = 25.sp)
                            }
                            Button(onClick = { controller?.transportControls?.skipToNext() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF181818))) { Text("|▶", color = Color.White) }
                        }
                        Spacer(Modifier.height(28.dp))
                        if (!hasAccess) {
                            Text("Allow notification access to connect to Spotify.", color = Color.Gray, textAlign = TextAlign.Center, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            Button(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1ED760))) {
                                Text("Enable media access", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("MEDIA SESSION CONNECTED", color = Color(0xFF1ED760), fontSize = 11.sp, letterSpacing = 1.5.sp)
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("Companion app • Spotify must be installed", color = Color(0xFF666666), fontSize = 11.sp)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionListener, listenerComponent)
        } catch (_: SecurityException) { hasAccess = false }
        refreshSession()
    }

    override fun onStop() {
        try { sessionManager.removeOnActiveSessionsChangedListener(sessionListener) } catch (_: Exception) {}
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshSession()
    }

    private fun refreshSession() {
        try {
            val sessions = sessionManager.getActiveSessions(listenerComponent)
            hasAccess = true
            val token = sessions.firstOrNull { it.packageName == "com.spotify.music" }?.sessionToken
            if (token == null) {
                controller = null
                songTitle = "Nothing playing"
                artist = "Start playing something on Spotify"
                albumArt = null
                isPlaying = false
                return
            }
            controller = MediaController(this, token).also { media ->
                val metadata = media.metadata
                songTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown track"
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Spotify"
                val bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                albumArt = bitmap?.asImageBitmap()
                isPlaying = media.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
                media.registerCallback(object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        songTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown track"
                        artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Spotify"
                        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                        albumArt = art?.asImageBitmap()
                    }
                    override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) {
                        isPlaying = state?.state == android.media.session.PlaybackState.STATE_PLAYING
                    }
                })
            }
        } catch (_: SecurityException) {
            hasAccess = false
        } catch (_: Exception) {
            hasAccess = false
        }
    }
}
