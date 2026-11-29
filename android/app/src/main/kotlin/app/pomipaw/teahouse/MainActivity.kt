package app.pomipaw.teahouse

import android.Manifest
import android.app.Application
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class PomipawApplication : Application() {
    val studio by lazy { StudioStore(this) }
    val shop by lazy { PlusStore(this) }
}

class MainActivity : ComponentActivity() {
    private val studio get() = (application as PomipawApplication).studio
    private val shop get() = (application as PomipawApplication).shop
    private var active by mutableStateOf(false)
    private var audio: MediaPlayer? = null
    private var playing: Sound? = null
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) studio.change { it.copy(alerts = true) }
        else studio.notice = "Allow Pomipaw notifications in Settings to receive timer alerts."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            Teahouse(studio, shop, active, ::setAlerts, { shop.buy(this) }, ::play)
        }
    }

    override fun onResume() {
        super.onResume()
        active = true
        studio.settle(System.currentTimeMillis())
        TimerAlarm.schedule(this, studio.data)
        shop.refresh()
    }

    override fun onPause() {
        active = false
        play(Sound.Quiet)
        super.onPause()
    }

    private fun setAlerts(enable: Boolean) {
        if (!enable || TimerAlarm.allowed(this)) studio.change { it.copy(alerts = enable) }
        else if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else studio.notice = "Allow Pomipaw notifications in Settings to receive timer alerts."
    }

    private fun play(sound: Sound) {
        val selection = if (active) sound else Sound.Quiet
        if (selection == playing) return
        audio?.release()
        audio = selection.audio?.let { resource ->
            runCatching {
                MediaPlayer.create(this, resource)?.apply {
                    isLooping = true
                    setVolume(0.7f, 0.7f)
                    start()
                }
            }.getOrNull()
        }
        playing = selection
    }
}
