package com.jehutyx.apps.trvehero.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jehutyx.apps.trvehero.core.game.GameClock
import com.jehutyx.apps.trvehero.core.game.GameOptions
import com.jehutyx.apps.trvehero.core.game.TapCalibration
import com.jehutyx.apps.trvehero.data.career.SongPreparer
import com.jehutyx.apps.trvehero.data.prefs.GameSettingsRepository
import com.jehutyx.apps.trvehero.player.ClickPlayer
import com.jehutyx.apps.trvehero.player.GamePlayer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** @property delayMs null until it is measured, or if the touches did not follow the clicks */
data class Calibration(val taps: Int = 0, val isOver: Boolean = false, val delayMs: Int? = null)

@HiltViewModel
class OptionsViewModel @Inject constructor(
    private val settings: GameSettingsRepository,
    private val gamePlayer: GamePlayer,
    private val clickPlayer: ClickPlayer,
    private val preparer: SongPreparer
) : ViewModel() {

    /** Null until they are read. */
    val options: StateFlow<GameOptions?> = settings.options.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val isBluetooth = MutableStateFlow(gamePlayer.isBluetooth())
    val usesBluetooth: StateFlow<Boolean> = isBluetooth

    @OptIn(ExperimentalCoroutinesApi::class)
    val delayMs: StateFlow<Int> = isBluetooth.flatMapLatest(settings::delayMs).stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** Null while the clicks are not used. */
    var calibration by mutableStateOf<Calibration?>(null)
        private set

    private val clock = GameClock()
    private var taps = TapCalibration()
    private var endJob: Job? = null

    fun change(options: GameOptions) {
        viewModelScope.launch { settings.setOptions(options) }
    }

    /** The headphones may have changed while the app was not seen. */
    fun checkOutput() {
        isBluetooth.value = gamePlayer.isBluetooth()
    }

    fun changeDelay(byMs: Int) = setDelay(delayMs.value + byMs)

    private fun setDelay(delayMs: Int) {
        val delay = delayMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS)
        viewModelScope.launch { settings.setDelayMs(isBluetooth.value, delay) }
    }

    /** Begins, or begins again. */
    fun calibrate() {
        checkOutput()
        endJob?.cancel()
        taps = TapCalibration()
        calibration = Calibration()
        preparer.hold(this, isBusy = true)
        clickPlayer.start()
        clock.start(0f, System.nanoTime())
    }

    fun onFrame() {
        if (calibration?.isOver != false || taps.isComplete) return
        clock.update(clickPlayer.positionMs.toFloat(), System.nanoTime())
        // Too few touches, or something else took the sound
        if (clickPlayer.isOver) endClicks(delayMs = null)
    }

    fun tapClick(atNs: Long) {
        if (calibration?.isOver != false || taps.isComplete) return
        taps.tap(clock.timeAt(atNs))
        calibration = Calibration(taps.count)
        if (!taps.isComplete) return
        clickPlayer.stop()
        // Who follows the clicks touches once more, and it would press what is shown then
        endJob = viewModelScope.launch {
            delay(END_MS)
            endClicks(taps.delayMs())
        }
    }

    private fun endClicks(delayMs: Int?) {
        clickPlayer.stop()
        calibration = Calibration(taps.count, isOver = true, delayMs = delayMs)
    }

    fun saveCalibration() {
        calibration?.delayMs?.let(::setDelay)
        closeCalibration()
    }

    fun closeCalibration() {
        endJob?.cancel()
        clickPlayer.stop()
        calibration = null
        preparer.hold(this, isBusy = false)
    }

    override fun onCleared() = closeCalibration()

    private companion object {
        const val MIN_DELAY_MS = -200
        const val MAX_DELAY_MS = 600
        const val END_MS = 1_000L
    }
}
