package app.pomipaw.teahouse

import java.util.UUID

enum class SessionMode(val label: String) { Focus("Focus"), Rest("Break") }
enum class Tea(val label: String, val art: Int) {
    Chamomile("Honey chamomile", R.drawable.chamomile),
    Strawberry("Strawberry cream", R.drawable.strawberry),
    Citrus("Citrus sunshine", R.drawable.citrus),
    Lavender("Lavender hush", R.drawable.lavender),
    Blueberry("Blueberry mist", R.drawable.blueberry),
    Cocoa("Starlight cocoa", R.drawable.cocoa)
}
enum class Light(val label: String) { Sun("Sunbeam"), Dusk("Peach twilight"), Night("Moonlit") }
enum class Sound(val label: String, val audio: Int? = null) {
    Quiet("Quiet"), Rain("Rain", R.raw.rain), Forest("Forest", R.raw.forest), Hearth("Hearth", R.raw.hearth)
}

data class Run(
    val id: String = UUID.randomUUID().toString(),
    val mode: SessionMode,
    val tea: Tea,
    val target: Long?,
    val elapsed: Long = 0,
    val began: Long?
) {
    fun duration(now: Long): Long = elapsed + (began?.let { (now - it).coerceAtLeast(0) } ?: 0)
    val deadline: Long? get() = if (target != null && began != null) began + target - elapsed else null
}

data class Brew(val id: String, val tea: Tea, val millis: Long, val ended: Long) {
    val minutes: Int get() = (millis / 60_000).toInt()
}

data class Studio(
    val mode: SessionMode = SessionMode.Focus,
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val countUp: Boolean = false,
    val tea: Tea = Tea.Chamomile,
    val light: Light = Light.Sun,
    val sound: Sound = Sound.Quiet,
    val alerts: Boolean = false,
    val run: Run? = null,
    val brews: List<Brew> = emptyList(),
    val leaves: Int = 0,
    val owned: Set<Tea> = emptySet(),
    val display: Tea? = null,
    val reward: Brew? = null
) {
    val openEnded: Boolean get() = mode == SessionMode.Focus && countUp
    val minutes: Int get() = if (mode == SessionMode.Focus) focusMinutes else breakMinutes

    fun timer(now: Long): Long {
        val current = run ?: return if (openEnded) 0 else minutes * 60L
        val elapsed = current.duration(now)
        return current.target?.let { ((it - elapsed).coerceAtLeast(0) + 999) / 1000 }
            ?: (elapsed / 1000)
    }

    fun toggle(now: Long): Studio {
        val current = run
        return copy(run = when {
            current == null -> Run(mode = mode, tea = tea, target = if (openEnded) null else minutes * 60_000L, began = now)
            current.began == null -> current.copy(began = now)
            else -> current.copy(began = null, elapsed = current.duration(now))
        })
    }

    fun finish(now: Long, manual: Boolean = false): Studio {
        val current = run ?: return this
        val elapsed = current.duration(now)
        val expired = current.target?.let { elapsed >= it } == true
        if (!manual && !expired) return this
        if (current.mode == SessionMode.Rest) return copy(run = null, mode = SessionMode.Focus)
        if (!expired && !(current.target == null && elapsed >= 60_000)) return copy(run = null)
        val brew = Brew(current.id, current.tea, current.target ?: elapsed, current.deadline ?: now)
        return copy(run = null, brews = listOf(brew) + brews, leaves = leaves + brew.minutes, reward = brew)
    }
}
