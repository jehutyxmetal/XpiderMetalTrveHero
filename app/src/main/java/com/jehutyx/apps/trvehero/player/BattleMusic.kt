package com.jehutyx.apps.trvehero.player

import android.content.Context
import android.net.Uri
import com.jehutyx.apps.trvehero.core.battle.BattleTheme
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** The music of the battles, with the player of the songs for the calibration to be right for it too. */
class BattleMusic @Inject constructor(
    @ApplicationContext private val context: Context, private val player: GamePlayer, private val settings: GameSettingsRepository
) {
    private var isReady = false
    private var isSeen = true
    private var delayMs = 0

    /** Where it is heard, which is later than the player says. Null while it doesn't sound. */
    val heardMs: Float?
        get() = if (isReady && !player.hasFailed && player.isWanted) player.positionMs.takeIf { it > 0 }?.let { it.toFloat() - delayMs } else null

    suspend fun begin() {
        val file = withContext(Dispatchers.IO) {
            // Written once for each version of it
            File(context.cacheDir, "battle_theme_1.wav").also { file ->
                if (file.length() == 0L) File(context.cacheDir, "battle_theme.tmp").apply { writeBytes(BattleTheme.wav()) }.renameTo(file)
            }
        }
        readDelay()
        player.begin(Uri.fromFile(file).toString(), fromMs = 0, goesRound = true)
        isReady = true
        if (isSeen) player.play()
    }

    private suspend fun readDelay() {
        delayMs = settings.delayMs(player.isBluetooth()).first()
    }

    /** It stops while the app is not seen. The headphones may be others when it comes back. */
    suspend fun setSeen(isSeen: Boolean) {
        this.isSeen = isSeen
        if (!isReady) return
        if (!isSeen) return player.pause()
        readDelay()
        player.play()
    }

    fun end() {
        // A song may be using the player by now
        if (isReady) player.release()
        isReady = false
    }
}
