package com.spotifyenhanced

import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.max

private val Accent = Color(0xFF1ED760)
private val Background = Color(0xFF050706)
private val Muted = Color(0xFF929A94)

class MainActivity : ComponentActivity() {
    private val sessionManager by lazy { getSystemService(MediaSessionManager::class.java) }
    private val listenerComponent by lazy { ComponentName(this, SpotifyNotificationListener::class.java) }
    private var controller: MediaController? = null
    private var songTitle by mutableStateOf("Nothing playing")
    private var artist by mutableStateOf("Start playing something on Spotify")
    private var albumArt by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    private var isPlaying by mutableStateOf(false)
    private var hasAccess by mutableStateOf(false)
    private var durationMs by mutableLongStateOf(0L)
    private var positionMs by mutableLongStateOf(0L)
    private var positionAnchor by mutableLongStateOf(0L)
    private var isSeeking by mutableStateOf(false)
    private var seekPreview by mutableFloatStateOf(0f)

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateMetadata(metadata)
        }

        override fun onPlaybackStateChanged(state: android.media.session.PlaybackState?) {
            updatePlaybackState(state)
        }
    }

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { refreshSession() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val duration = durationMs.coerceAtLeast(1L)
            var livePosition by remember { mutableLongStateOf(positionMs) }
            LaunchedEffect(isPlaying, positionMs, positionAnchor, durationMs, isSeeking) {
                if (!isSeeking) {
                    while (true) {
                        val elapsed = if (isPlaying) (SystemClock.elapsedRealtime() - positionAnchor).coerceAtLeast(0L) else 0L
                        livePosition = (positionMs + elapsed).coerceIn(0L, duration)
                        delay(200)
                    }
                }
            }
            val actualProgress = (livePosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            val shownProgress = if (isSeeking) seekPreview else actualProgress
            val animatedProgress by animateFloatAsState(
                targetValue = shownProgress,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "playback-progress"
            )
            val shimmer = rememberInfiniteTransition(label = "progress-shimmer")
            val shimmerPosition by shimmer.animateFloat(
                initialValue = -0.25f,
                targetValue = 1.25f,
                animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Restart),
                label = "shimmer-position"
            )

            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Background) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF17251B), Background, Color.Black),
                                    startY = 0f,
                                    endY = 1500f
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("NOW PLAYING", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.8.sp)
                                    Text("SPOTIFY ENHANCED", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                }
                                Box(
                                    modifier = Modifier.size(38.dp).clip(CircleShape)
                                        .background(Color(0x3320D866))
                                        .border(1.dp, Color(0x5548E879), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("♫", color = Accent, fontSize = 22.sp)
                                }
                            }

                            Spacer(Modifier.height(30.dp))
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                                    .shadow(30.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x5520D866))
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF1D2B21), Color(0xFF0D110E))))
                                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(28.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(targetState = albumArt, label = "album-art") { art ->
                                    if (art != null) {
                                        Image(
                                            bitmap = art,
                                            contentDescription = "Album artwork",
                                            modifier = Modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(28.dp))
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().height(330.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text("♫", color = Accent, fontSize = 100.sp)
                                            Text("YOUR MUSIC. YOUR MOMENT.", color = Color(0xFF9BA99E), fontSize = 10.sp, letterSpacing = 2.2.sp)
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(30.dp))
                            AnimatedContent(targetState = songTitle, label = "song-title") { title ->
                                Text(
                                    title,
                                    color = Color.White,
                                    fontSize = 25.sp,
                                    lineHeight = 31.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(artist, color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center, maxLines = 1)

                            Spacer(Modifier.height(22.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                                Slider(
                                    value = animatedProgress,
                                    onValueChange = {
                                        isSeeking = true
                                        seekPreview = it
                                    },
                                    onValueChangeFinished = {
                                        controller?.transportControls?.seekTo((seekPreview * duration).toLong())
                                        positionMs = (seekPreview * duration).toLong()
                                        positionAnchor = SystemClock.elapsedRealtime()
                                        isSeeking = false
                                    },
                                    valueRange = 0f..1f,
                                    enabled = controller != null && durationMs > 0L,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Accent,
                                        inactiveTrackColor = Color(0xFF39423C),
                                        disabledThumbColor = Color(0xFF657168),
                                        disabledActiveTrackColor = Color(0xFF657168),
                                        disabledInactiveTrackColor = Color(0xFF29302B)
                                    )
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val sweep = shimmerPosition
                                    if (animatedProgress > 0.02f && sweep in 0f..1f) {
                                        val x = size.width * animatedProgress * sweep
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.72f),
                                            radius = 2.2.dp.toPx(),
                                            center = Offset(x, size.height / 2f)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTime(if (isSeeking) (seekPreview * duration).toLong() else livePosition), color = Muted, fontSize = 11.sp)
                                Text("-${formatTime((duration - if (isSeeking) (seekPreview * duration).toLong() else livePosition).coerceAtLeast(0L))}", color = Muted, fontSize = 11.sp)
                            }

                            Spacer(Modifier.height(23.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(25.dp)
                            ) {
                                Button(
                                    onClick = { controller?.transportControls?.skipToPrevious() },
                                    modifier = Modifier.size(54.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF172019)),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) { Text("|◀", color = Color.White, fontSize = 19.sp) }
                                Button(
                                    onClick = { controller?.transportControls?.let { if (isPlaying) it.pause() else it.play() } },
                                    modifier = Modifier.size(76.dp).shadow(18.dp, CircleShape, ambientColor = Accent),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) {
                                    Text(if (isPlaying) "Ⅱ" else "▶", color = Color.Black, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { controller?.transportControls?.skipToNext() },
                                    modifier = Modifier.size(54.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF172019)),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                ) { Text("▶|", color = Color.White, fontSize = 19.sp) }
                            }

                            Spacer(Modifier.height(25.dp))
                            if (!hasAccess) {
                                Text("Connect Spotify to unlock your player.", color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                                ) { Text("CONNECT SPOTIFY", color = Color.Black, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Accent))
                                    Spacer(Modifier.width(8.dp))
                                    Text("CONNECTED TO SPOTIFY", color = Color(0xFF8BA992), fontSize = 10.sp, letterSpacing = 1.6.sp)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("A LITTLE MORE YOU IN EVERY BEAT", color = Color(0xFF58635B), fontSize = 9.sp, letterSpacing = 1.5.sp)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionListener, listenerComponent)
        } catch (_: SecurityException) {
            hasAccess = false
        }
        refreshSession()
    }

    override fun onStop() {
        try {
            sessionManager.removeOnActiveSessionsChangedListener(sessionListener)
        } catch (_: Exception) {}
        controller?.unregisterCallback(mediaCallback)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshSession()
    }

    private fun updateMetadata(metadata: MediaMetadata?) {
        songTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Unknown track"
        artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Spotify"
        val bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        albumArt = bitmap?.asImageBitmap()
        durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    }

    private fun updatePlaybackState(state: android.media.session.PlaybackState?) {
        isPlaying = state?.state == android.media.session.PlaybackState.STATE_PLAYING
        positionMs = state?.position?.coerceAtLeast(0L) ?: 0L
        positionAnchor = state?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
    }

    private fun refreshSession() {
        try {
            val sessions = sessionManager.getActiveSessions(listenerComponent)
            hasAccess = true
            val token = sessions.firstOrNull { it.packageName == "com.spotify.music" }?.sessionToken
            if (token == null) {
                controller?.unregisterCallback(mediaCallback)
                controller = null
                songTitle = "Nothing playing"
                artist = "Start playing something on Spotify"
                albumArt = null
                isPlaying = false
                durationMs = 0L
                positionMs = 0L
                return
            }
            controller?.unregisterCallback(mediaCallback)
            controller = MediaController(this, token).also { media ->
                updateMetadata(media.metadata)
                updatePlaybackState(media.playbackState)
                media.registerCallback(mediaCallback)
            }
        } catch (_: SecurityException) {
            hasAccess = false
        } catch (_: Exception) {
            hasAccess = false
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}
