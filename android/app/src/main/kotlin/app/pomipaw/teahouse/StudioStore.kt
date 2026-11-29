package app.pomipaw.teahouse

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class StudioDisk(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "studio-v1.json"))

    fun read(): Studio {
        val source = try {
            JSONObject(file.readFully().decodeToString())
        } catch (_: java.io.FileNotFoundException) {
            return Studio()
        }
        return Studio(
            mode = enumValueOf(source.getString("mode")),
            focusMinutes = source.optInt("focusMinutes", 25).coerceIn(1, 180),
            breakMinutes = source.optInt("breakMinutes", 5).coerceIn(1, 180),
            countUp = source.optBoolean("countUp"),
            tea = enumValueOf(source.getString("tea")),
            light = enumValueOf(source.optString("light", Light.Sun.name)),
            sound = enumValueOf(source.optString("sound", Sound.Quiet.name)),
            alerts = source.optBoolean("alerts"),
            run = source.optJSONObject("run")?.let {
                Run(it.getString("id"), enumValueOf(it.getString("mode")), enumValueOf(it.getString("tea")),
                    it.nullableLong("target"), it.optLong("elapsed"), it.nullableLong("began"))
            },
            brews = source.optJSONArray("brews")?.let { list -> List(list.length()) { list.getJSONObject(it).brew() } }.orEmpty(),
            leaves = source.optInt("leaves"),
            owned = source.optJSONArray("owned")?.let { list -> List(list.length()) { Tea.valueOf(list.getString(it)) }.toSet() }.orEmpty(),
            display = source.optString("display").takeIf(String::isNotEmpty)?.let(Tea::valueOf),
            reward = source.optJSONObject("reward")?.brew()
        )
    }

    fun write(studio: Studio) {
        val json = JSONObject().apply {
            put("mode", studio.mode.name)
            put("focusMinutes", studio.focusMinutes)
            put("breakMinutes", studio.breakMinutes)
            put("countUp", studio.countUp)
            put("tea", studio.tea.name)
            put("light", studio.light.name)
            put("sound", studio.sound.name)
            put("alerts", studio.alerts)
            put("run", studio.run?.let { run ->
                JSONObject().put("id", run.id).put("mode", run.mode.name).put("tea", run.tea.name)
                    .put("target", run.target).put("elapsed", run.elapsed).put("began", run.began)
            })
            put("brews", JSONArray(studio.brews.map(Brew::json)))
            put("leaves", studio.leaves)
            put("owned", JSONArray(studio.owned.map { it.name }))
            put("display", studio.display?.name)
            put("reward", studio.reward?.json())
        }
        val stream = file.startWrite()
        try {
            stream.write(json.toString().encodeToByteArray())
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}

private fun JSONObject.nullableLong(key: String): Long? = if (isNull(key)) null else getLong(key)
private fun JSONObject.brew() = Brew(getString("id"), Tea.valueOf(getString("tea")), getLong("millis"), getLong("ended"))
private fun Brew.json() = JSONObject().put("id", id).put("tea", tea.name).put("millis", millis).put("ended", ended)

class StudioStore(context: Context) {
    private val appContext = context.applicationContext
    private val disk = StudioDisk(appContext)
    var notice by mutableStateOf<String?>(null)
    var data by mutableStateOf(try { disk.read() } catch (_: Exception) {
        notice = "Saved progress could not be opened."
        Studio()
    })
        private set

    fun change(update: (Studio) -> Studio) {
        val next = update(data)
        if (next == data) return
        try {
            disk.write(next)
            val oldRun = data.run
            val oldAlerts = data.alerts
            data = next
            if (oldRun != next.run || oldAlerts != next.alerts) TimerAlarm.schedule(appContext, next)
        } catch (_: Exception) {
            notice = "Progress could not be saved. Check available storage and try again."
        }
    }

    fun settle(now: Long) {
        if (data.run?.deadline?.let { it <= now } == true) change { it.finish(now) }
    }

    fun toggle() {
        val now = System.currentTimeMillis()
        settle(now)
        if (data.reward == null) change { it.toggle(now) }
    }

    fun collect(takeBreak: Boolean) {
        change {
            val next = it.copy(reward = null)
            if (takeBreak) next.copy(mode = SessionMode.Rest).toggle(System.currentTimeMillis()) else next
        }
    }
}
