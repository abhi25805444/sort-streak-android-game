package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundSynth
import com.example.game.data.GamePreferences
import com.example.game.generator.LevelGenerator
import com.example.game.model.AppScreen
import com.example.game.model.CHEST_BONUS_COINS
import com.example.game.model.CHEST_INTERVAL_LEVELS
import com.example.game.model.DropValidationResult
import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.GameBoardSnapshot
import com.example.game.model.GameTab
import com.example.game.model.HintSubChainMove
import com.example.game.model.MAX_EXTRA_BUFFERS
import com.example.game.model.MAX_UNDOS_PER_LEVEL
import com.example.game.model.MOSAIC_TILE_COUNT
import com.example.game.model.PotKind
import com.example.game.model.PuzzleLevel
import com.example.game.model.RIBBON_CAPACITY
import com.example.game.model.RibbonSlot
import com.example.game.model.canPickupSubChain
import com.example.game.model.fullBloomBannerText
import com.example.game.model.getValidDropTargets
import com.example.game.model.hasAnyValidSubChainMove
import com.example.game.model.validateSubChainDrop
import com.example.game.solver.AStarSolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SubChainSelection(
    val ribbonIndex: Int,
    val startIndex: Int,
)

data class FullBloomAnim(
    val id: Long,
    val ribbonIndex: Int,
    val color: FlowerColor,
    val bannerText: String,
    val hasIncomingQueue: Boolean,
)

data class RevealBurstAnim(
    val id: Long,
    val ribbonIndex: Int,
    val slotIndex: Int,
    val color: FlowerColor,
)

data class LockBreakAnim(
    val id: Long,
    val ribbonIndex: Int,
    val slotIndex: Int,
    val keyColor: FlowerColor,
)

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val activeTab: GameTab = GameTab.LEVEL,
    val levelNumber: Int = 1,
    val dailyDateKey: String = LevelGenerator.todayDateKey(),
    val isDailyCompletedToday: Boolean = false,
    val currentLevel: PuzzleLevel? = null,
    val activeRibbons: List<RibbonSlot> = emptyList(),
    val queuedPots: List<RibbonSlot> = emptyList(),
    val completedShelfPots: List<FlowerColor> = emptyList(),
    val totalTargetPots: Int = 3,
    val selection: SubChainSelection? = null,
    val validDropTargets: Set<Int> = emptySet(),
    val moves: Int = 0,
    val elapsedSeconds: Int = 0,
    val bloomComboCount: Int = 0,
    val coins: Int = 100,
    val mosaicTilesUnlocked: Int = 0,
    val lastSeenMosaicTiles: Int = 0,
    val levelsCompletedTotal: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val undosRemaining: Int = MAX_UNDOS_PER_LEVEL,
    val extraBuffersRemaining: Int = MAX_EXTRA_BUFFERS,
    val extraBufferAdded: Boolean = false,
    val canUndo: Boolean = false,
    val activeHint: HintSubChainMove? = null,
    val isStuck: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showResetConfirm: Boolean = false,
    val showVictoryModal: Boolean = false,
    val lastEarnedCoins: Int = 0,
    val lastChestUnlocked: Boolean = false,
    val lastChestProgress: Int = 0,
    val toastMessage: String? = null,
    val isErrorToast: Boolean = false,
    val bloomBannerText: String? = null,
    val fullBloomAnim: FullBloomAnim? = null,
    val revealBursts: List<RevealBurstAnim> = emptyList(),
    val lockBreakAnims: List<LockBreakAnim> = emptyList(),
    val lockedShakeRibbonIndex: Int? = null,
    val slideShiftTrigger: Long = 0L,
    val shiftedFromIndex: Int? = null,
    val incomingPotIndex: Int? = null,
    val isLoading: Boolean = false,
) {
    val chestProgressOutOf10: Int
        get() = if (lastChestUnlocked) CHEST_INTERVAL_LEVELS else (levelsCompletedTotal % CHEST_INTERVAL_LEVELS)
}

sealed interface GameHapticEvent {
    data object LightTap : GameHapticEvent
    data object ErrorBuzz : GameHapticEvent
    data object FullBloom : GameHapticEvent
    data object Victory : GameHapticEvent
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = GamePreferences(application.applicationContext)
    val soundSynth = SoundSynth()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<GameHapticEvent>(extraBufferCapacity = 8)
    val haptics: SharedFlow<GameHapticEvent> = _haptics.asSharedFlow()

    private val history = ArrayDeque<GameBoardSnapshot>()
    private var timerJob: Job? = null
    private var animSeq = 1L
    private var extraSlotId = 990000L
    private var isAnimating = false
    private var savedCampaignLevel = 1
    private var marimbaChainStep = 0

    init {
        viewModelScope.launch {
            val saved = preferences.loadOnce()
            soundSynth.isEnabled = saved.soundEnabled
            savedCampaignLevel = saved.currentLevel.coerceAtLeast(1)
            val today = LevelGenerator.todayDateKey()
            _uiState.update {
                it.copy(
                    levelNumber = savedCampaignLevel,
                    coins = saved.coins,
                    mosaicTilesUnlocked = saved.mosaicTilesUnlocked,
                    lastSeenMosaicTiles = saved.lastSeenMosaicTiles,
                    levelsCompletedTotal = saved.levelsCompletedTotal,
                    streak = saved.currentStreak,
                    bestStreak = saved.bestStreak,
                    soundEnabled = saved.soundEnabled,
                    vibrationEnabled = saved.vibrationEnabled,
                    dailyDateKey = today,
                    isDailyCompletedToday = saved.lastDailyCompletedDate == today,
                )
            }
        }
    }

    fun playFromHome(isDaily: Boolean = false) {
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                activeTab = if (isDaily) GameTab.DAILY else GameTab.LEVEL,
            )
        }
        loadLevel(if (isDaily) 0 else savedCampaignLevel, isDaily = isDaily)
    }

    fun returnToHome() {
        stopTimer()
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                showVictoryModal = false,
                showRestartConfirm = false,
                selection = null,
                validDropTargets = emptySet(),
            )
        }
    }

    fun onMosaicUnlockAnimationFinished(unlockedCount: Int) {
        soundSynth.playTileUnlock()
        _uiState.update { it.copy(lastSeenMosaicTiles = unlockedCount) }
        viewModelScope.launch {
            preferences.markMosaicTilesSeen(unlockedCount)
        }
    }

    fun selectGameTab(tab: GameTab) {
        if (_uiState.value.activeTab == tab || isAnimating) return
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        if (tab == GameTab.DAILY) {
            loadLevel(0, isDaily = true)
        } else {
            loadLevel(savedCampaignLevel, isDaily = false)
        }
    }

    fun loadLevel(levelNumber: Int, isDaily: Boolean) {
        stopTimer()
        isAnimating = false
        history.clear()
        marimbaChainStep = 0
        _uiState.update {
            it.copy(
                isLoading = true,
                showVictoryModal = false,
                showRestartConfirm = false,
                bloomBannerText = null,
                fullBloomAnim = null,
                selection = null,
                validDropTargets = emptySet(),
                activeHint = null,
            )
        }

        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                if (isDaily) LevelGenerator.generateDailyLevel(LevelGenerator.todayDateKey())
                else LevelGenerator.generateLevel(levelNumber)
            }
            if (!isDaily) {
                savedCampaignLevel = puzzle.levelNumber
                preferences.saveCurrentLevel(puzzle.levelNumber)
            }
            _uiState.update { s ->
                s.copy(
                    isLoading = false,
                    activeTab = if (isDaily) GameTab.DAILY else GameTab.LEVEL,
                    levelNumber = if (isDaily) s.levelNumber else puzzle.levelNumber,
                    currentLevel = puzzle,
                    activeRibbons = puzzle.initialActiveRibbons,
                    queuedPots = puzzle.queuedPots,
                    completedShelfPots = emptyList(),
                    totalTargetPots = puzzle.totalTargetPots,
                    moves = 0,
                    elapsedSeconds = 0,
                    bloomComboCount = 0,
                    undosRemaining = MAX_UNDOS_PER_LEVEL,
                    extraBuffersRemaining = MAX_EXTRA_BUFFERS,
                    extraBufferAdded = false,
                    canUndo = false,
                    activeHint = null,
                    isStuck = false,
                    revealBursts = emptyList(),
                    lockBreakAnims = emptyList(),
                    lockedShakeRibbonIndex = null,
                    shiftedFromIndex = null,
                    incomingPotIndex = null,
                )
            }
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _uiState.value
                if (s.currentScreen == AppScreen.GAME && !s.showVictoryModal && !s.isLoading) {
                    _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    /**
     * Begins dragging or selecting the tail sub-chain starting at [startIndex] on [ribbonIndex].
     */
    fun onStartPickup(ribbonIndex: Int, startIndex: Int): Boolean {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return false
        if (ribbonIndex !in state.activeRibbons.indices) return false
        val ribbon = state.activeRibbons[ribbonIndex]
        if (startIndex !in ribbon.flowers.indices) return false

        if (!canPickupSubChain(ribbon, startIndex)) {
            triggerLockedFeedback(ribbonIndex)
            return false
        }

        val valid = getValidDropTargets(state.activeRibbons, ribbonIndex, startIndex)
        soundSynth.playPickup()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                selection = SubChainSelection(ribbonIndex, startIndex),
                validDropTargets = valid,
            )
        }
        return true
    }

    fun onCancelSelection() {
        _uiState.update { it.copy(selection = null, validDropTargets = emptySet()) }
    }

    /**
     * Handles tap-based click-to-select / click-to-drop fallback cleanly.
     */
    fun onTapFlowerOrRibbon(ribbonIndex: Int, flowerIndex: Int?) {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (ribbonIndex !in state.activeRibbons.indices) return

        val currentSel = state.selection
        if (currentSel == null) {
            if (flowerIndex != null) {
                onStartPickup(ribbonIndex, flowerIndex)
            }
            return
        }

        // Tapping the same ribbon again deselects cleanly (or re-selects a different flower index on same ribbon)
        if (currentSel.ribbonIndex == ribbonIndex) {
            if (flowerIndex != null && flowerIndex != currentSel.startIndex) {
                onStartPickup(ribbonIndex, flowerIndex)
            } else {
                onCancelSelection()
            }
            return
        }

        // Otherwise attempt to drop selected sub-chain onto tapped ribbon
        attemptDrop(currentSel.ribbonIndex, currentSel.startIndex, ribbonIndex)
    }

    /**
     * Validates and executes dropping tail sub-chain from ([fromRibbon], [startIndex]) onto [toRibbon].
     */
    fun attemptDrop(fromRibbon: Int, startIndex: Int, toRibbon: Int) {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return

        when (val check = validateSubChainDrop(state.activeRibbons, fromRibbon, startIndex, toRibbon)) {
            DropValidationResult.SAME_RIBBON -> {
                onCancelSelection()
            }
            DropValidationResult.LOCKED -> {
                onCancelSelection()
                triggerLockedFeedback(fromRibbon)
            }
            DropValidationResult.COLOR_MISMATCH -> {
                soundSynth.playInvalidDrop()
                emitHaptic(GameHapticEvent.ErrorBuzz)
                showToast("Connect same color.", isError = true)
                onCancelSelection()
            }
            DropValidationResult.CAPACITY_EXCEEDED -> {
                soundSynth.playInvalidDrop()
                emitHaptic(GameHapticEvent.ErrorBuzz)
                showToast("Not enough space.", isError = true)
                onCancelSelection()
            }
            DropValidationResult.VALID -> {
                executeValidSubChainMove(fromRibbon, startIndex, toRibbon)
            }
        }
    }

    private fun executeValidSubChainMove(fromRibbon: Int, startIndex: Int, toRibbon: Int) {
        val state = _uiState.value
        val src = state.activeRibbons[fromRibbon]
        val dst = state.activeRibbons[toRibbon]
        val movingChain = src.flowers.subList(startIndex, src.flowers.size)
        val remainingSrc = src.flowers.subList(0, startIndex)
        val updatedDstFlowers = dst.flowers + movingChain

        // Save snapshot for Undo
        history.addLast(
            GameBoardSnapshot(
                activeRibbons = state.activeRibbons,
                queuedPots = state.queuedPots,
                completedShelfPots = state.completedShelfPots,
                moves = state.moves,
                extraBufferAdded = state.extraBufferAdded,
                bloomComboCount = state.bloomComboCount,
            )
        )

        // Check if dropping linked onto a matching color -> play ascending marimba note!
        val linkedSameColor = dst.flowers.isNotEmpty() && dst.flowers.last().color == movingChain.first().color
        if (linkedSameColor) {
            marimbaChainStep = (marimbaChainStep + 1).coerceAtMost(7)
            soundSynth.playLinkDrop(marimbaChainStep)
        } else {
            marimbaChainStep = 0
            soundSynth.playLinkDrop(0)
        }
        emitHaptic(GameHapticEvent.LightTap)

        val newRibbons = state.activeRibbons.toMutableList()
        var revealedAnim: RevealBurstAnim? = null
        val finalSrcFlowers = if (remainingSrc.isNotEmpty() && remainingSrc.last().isMystery) {
            val exposed = remainingSrc.last().copy(isMystery = false)
            revealedAnim = RevealBurstAnim(
                id = animSeq++,
                ribbonIndex = fromRibbon,
                slotIndex = remainingSrc.lastIndex,
                color = exposed.color,
            )
            soundSynth.playReveal()
            remainingSrc.dropLast(1) + exposed
        } else {
            remainingSrc
        }

        newRibbons[fromRibbon] = src.copy(flowers = finalSrcFlowers)
        newRibbons[toRibbon] = dst.copy(flowers = updatedDstFlowers)

        _uiState.update { s ->
            s.copy(
                activeRibbons = newRibbons,
                moves = s.moves + 1,
                selection = null,
                validDropTargets = emptySet(),
                activeHint = null,
                isStuck = false,
                canUndo = history.isNotEmpty() && s.undosRemaining > 0,
                revealBursts = if (revealedAnim != null) s.revealBursts + revealedAnim else s.revealBursts,
            )
        }

        if (revealedAnim != null) {
            val rid = revealedAnim.id
            viewModelScope.launch {
                delay(620L)
                _uiState.update { it.copy(revealBursts = it.revealBursts.filterNot { b -> b.id == rid }) }
            }
        }

        // Check for Full Bloom (ONLY Colored Target Pots clear when holding 6 matching flowers!)
        val readyIdx = newRibbons.indexOfFirst { it.isFullBloom() }
        if (readyIdx >= 0) {
            viewModelScope.launch {
                triggerFullBloomSequence(readyIdx)
            }
        } else {
            checkDeadlock()
        }
    }

    private suspend fun triggerFullBloomSequence(ribbonIndex: Int) {
        isAnimating = true
        val state = _uiState.value
        val completedSlot = state.activeRibbons[ribbonIndex]
        val bloomColor = completedSlot.targetColor ?: run {
            isAnimating = false
            return
        }
        val nextCombo = state.bloomComboCount + 1
        val banner = fullBloomBannerText(nextCombo)
        val hasQueue = state.queuedPots.isNotEmpty()

        soundSynth.playFullBloom(nextCombo)
        emitHaptic(GameHapticEvent.FullBloom)

        val animId = animSeq++
        _uiState.update {
            it.copy(
                bloomComboCount = nextCombo,
                bloomBannerText = banner,
                fullBloomAnim = FullBloomAnim(
                    id = animId,
                    ribbonIndex = ribbonIndex,
                    color = bloomColor,
                    bannerText = banner,
                    hasIncomingQueue = hasQueue,
                ),
            )
        }

        // Let flowers burst upward into pot and fly pot toward top progress shelf
        delay(680L)

        // Unlock any vine-locked flowers belonging to this Key Pot
        val unlockTargets = mutableListOf<LockBreakAnim>()
        val unlockedActive = _uiState.value.activeRibbons.mapIndexed { rIdx, slot ->
            val newFlowers = slot.flowers.mapIndexed { sIdx, fl ->
                if (fl.lockKeyColor == bloomColor) {
                    unlockTargets.add(LockBreakAnim(animSeq++, rIdx, sIdx, bloomColor))
                    fl.copy(lockKeyColor = null)
                } else fl
            }
            slot.copy(flowers = newFlowers)
        }

        // Remove completed pot from wooden shelf; slide pots to its right leftward; slide next queued pot in from right!
        val nextActive = unlockedActive.toMutableList()
        val nextQueue = _uiState.value.queuedPots.toMutableList()
        nextActive.removeAt(ribbonIndex)

        var incomingIdx: Int? = null
        if (nextQueue.isNotEmpty()) {
            val nextPot = nextQueue.removeAt(0)
            nextActive.add(nextPot)
            incomingIdx = nextActive.lastIndex
        }

        val updatedCompleted = _uiState.value.completedShelfPots + bloomColor
        val slideId = animSeq++

        _uiState.update {
            it.copy(
                activeRibbons = nextActive,
                queuedPots = nextQueue,
                completedShelfPots = updatedCompleted,
                fullBloomAnim = null,
                slideShiftTrigger = slideId,
                shiftedFromIndex = ribbonIndex,
                incomingPotIndex = incomingIdx,
                lockBreakAnims = it.lockBreakAnims + unlockTargets,
            )
        }

        if (unlockTargets.isNotEmpty()) {
            soundSynth.playLockBreak()
            showToast("Vine lock broken!", isError = false)
            val ids = unlockTargets.map { it.id }.toSet()
            viewModelScope.launch {
                delay(720L)
                _uiState.update { it.copy(lockBreakAnims = it.lockBreakAnims.filterNot { a -> a.id in ids }) }
            }
        }

        if (incomingIdx != null) {
            showToast("Next pot sliding in!", isError = false)
        }

        delay(420L)
        _uiState.update {
            it.copy(
                shiftedFromIndex = null,
                incomingPotIndex = null,
            )
        }

        // Clear escalating banner shortly after animation
        viewModelScope.launch {
            delay(520L)
            _uiState.update { if (it.bloomBannerText == banner) it.copy(bloomBannerText = null) else it }
        }

        // Win check: ALL target pots for the level (N/N) are bloomed and placed on top shelf!
        if (updatedCompleted.size >= _uiState.value.totalTargetPots) {
            triggerVictory()
            isAnimating = false
            return
        }

        // Chain bloom check in case unlocking triggered another ready target pot
        val chainIdx = _uiState.value.activeRibbons.indexOfFirst { it.isFullBloom() }
        if (chainIdx >= 0) {
            triggerFullBloomSequence(chainIdx)
            return
        }

        checkDeadlock()
        isAnimating = false
    }

    private suspend fun triggerVictory() {
        stopTimer()
        val s = _uiState.value
        val isDaily = s.activeTab == GameTab.DAILY
        val reward = preferences.recordLevelWin(
            levelNumber = s.levelNumber,
            isDaily = isDaily,
            dailyDateKey = s.currentLevel?.dailyDateKey,
        )
        if (!isDaily) {
            savedCampaignLevel = s.levelNumber + 1
        }
        soundSynth.playVictoryFanfare()
        emitHaptic(GameHapticEvent.Victory)
        delay(220L)
        _uiState.update {
            it.copy(
                streak = reward.newStreak,
                bestStreak = maxOf(it.bestStreak, reward.newStreak),
                coins = reward.totalCoins,
                mosaicTilesUnlocked = reward.newMosaicTiles,
                levelsCompletedTotal = it.levelsCompletedTotal + 1,
                lastEarnedCoins = reward.coinsEarned,
                lastChestUnlocked = reward.chestUnlocked,
                lastChestProgress = reward.newChestProgress,
                isDailyCompletedToday = if (isDaily) true else it.isDailyCompletedToday,
                showVictoryModal = true,
            )
        }
    }

    private fun triggerLockedFeedback(ribbonIndex: Int) {
        soundSynth.playInvalidDrop()
        emitHaptic(GameHapticEvent.ErrorBuzz)
        showToast("Bloom the glowing Key Pot to unlock.", isError = true)
        _uiState.update { it.copy(lockedShakeRibbonIndex = ribbonIndex) }
        viewModelScope.launch {
            delay(360L)
            _uiState.update { if (it.lockedShakeRibbonIndex == ribbonIndex) it.copy(lockedShakeRibbonIndex = null) else it }
        }
    }

    fun onHintClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        val hint = AStarSolver.findBestHint(state.activeRibbons)
        if (hint != null) {
            _uiState.update {
                it.copy(
                    activeHint = hint,
                    selection = SubChainSelection(hint.fromRibbon, hint.fromIndex),
                    validDropTargets = getValidDropTargets(state.activeRibbons, hint.fromRibbon, hint.fromIndex),
                )
            }
        } else {
            showToast(
                if (state.extraBuffersRemaining > 0) "Try adding an extra White Buffer!" else "No valid move found",
                isError = false,
            )
        }
    }

    fun onUndoClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (history.isEmpty() || state.undosRemaining <= 0) {
            soundSynth.playInvalidDrop()
            return
        }
        val snap = history.removeLast()
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        val nextUndos = (state.undosRemaining - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                activeRibbons = snap.activeRibbons,
                queuedPots = snap.queuedPots,
                completedShelfPots = snap.completedShelfPots,
                moves = snap.moves,
                bloomComboCount = snap.bloomComboCount,
                extraBufferAdded = snap.extraBufferAdded,
                extraBuffersRemaining = if (snap.extraBufferAdded) 0 else MAX_EXTRA_BUFFERS,
                undosRemaining = nextUndos,
                canUndo = history.isNotEmpty() && nextUndos > 0,
                selection = null,
                validDropTargets = emptySet(),
                activeHint = null,
                isStuck = false,
            )
        }
    }

    fun onAddBufferClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (state.extraBuffersRemaining <= 0) {
            soundSynth.playInvalidDrop()
            showToast("Extra buffer already used", isError = true)
            return
        }
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        history.addLast(
            GameBoardSnapshot(
                activeRibbons = state.activeRibbons,
                queuedPots = state.queuedPots,
                completedShelfPots = state.completedShelfPots,
                moves = state.moves,
                extraBufferAdded = state.extraBufferAdded,
                bloomComboCount = state.bloomComboCount,
            )
        )
        val extraBuffer = RibbonSlot(
            id = extraSlotId++,
            kind = PotKind.WHITE_BUFFER,
            targetColor = null,
            flowers = emptyList(),
        )
        _uiState.update {
            it.copy(
                activeRibbons = it.activeRibbons + extraBuffer,
                extraBufferAdded = true,
                extraBuffersRemaining = 0,
                canUndo = it.undosRemaining > 0,
                isStuck = false,
                selection = null,
                validDropTargets = emptySet(),
                activeHint = null,
            )
        }
        showToast("Extra white buffer hung!", isError = false)
    }

    fun onNextLevelFromVictory() {
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        val state = _uiState.value
        if (state.activeTab == GameTab.DAILY) {
            _uiState.update { it.copy(activeTab = GameTab.LEVEL, showVictoryModal = false) }
            loadLevel(savedCampaignLevel, isDaily = false)
        } else {
            _uiState.update { it.copy(showVictoryModal = false) }
            loadLevel(savedCampaignLevel, isDaily = false)
        }
    }

    fun onOpenSettings() {
        soundSynth.playBooster()
        _uiState.update { it.copy(showSettingsModal = true) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettingsModal = false) }
    }

    fun onToggleSound() {
        val next = !_uiState.value.soundEnabled
        soundSynth.isEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundSynth.playBooster()
        viewModelScope.launch { preferences.saveSoundEnabled(next) }
    }

    fun onToggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        _uiState.update { it.copy(vibrationEnabled = next) }
        if (next) _haptics.tryEmit(GameHapticEvent.LightTap)
        viewModelScope.launch { preferences.saveVibrationEnabled(next) }
    }

    fun onRequestResetProgress() {
        _uiState.update { it.copy(showResetConfirm = true) }
    }

    fun onDismissResetConfirm() {
        _uiState.update { it.copy(showResetConfirm = false) }
    }

    fun onConfirmResetProgress() {
        savedCampaignLevel = 1
        viewModelScope.launch {
            preferences.resetAllProgress()
            _uiState.update {
                it.copy(
                    levelNumber = 1,
                    coins = 100,
                    mosaicTilesUnlocked = 0,
                    lastSeenMosaicTiles = 0,
                    levelsCompletedTotal = 0,
                    streak = 0,
                    bestStreak = 0,
                    isDailyCompletedToday = false,
                    showResetConfirm = false,
                    showSettingsModal = false,
                )
            }
            showToast("Progress reset", isError = false)
        }
    }

    fun onRestartClicked() {
        val state = _uiState.value
        if (state.isLoading) return
        if (state.streak > 0 && !state.showVictoryModal) {
            _uiState.update { it.copy(showRestartConfirm = true) }
        } else {
            confirmRestart()
        }
    }

    fun dismissRestartConfirm() {
        _uiState.update { it.copy(showRestartConfirm = false) }
    }

    fun confirmRestart() {
        val state = _uiState.value
        val hadStreak = state.streak > 0
        _uiState.update { it.copy(showRestartConfirm = false, streak = 0) }
        viewModelScope.launch { preferences.resetStreak() }
        if (hadStreak) showToast("Restarted · Streak reset", isError = false)
        loadLevel(if (state.activeTab == GameTab.DAILY) 0 else state.levelNumber, state.activeTab == GameTab.DAILY)
    }

    private fun checkDeadlock() {
        val s = _uiState.value
        val anyMove = hasAnyValidSubChainMove(s.activeRibbons)
        val stuck = !anyMove && s.extraBuffersRemaining == 0 && s.completedShelfPots.size < s.totalTargetPots
        _uiState.update { it.copy(isStuck = stuck) }
    }

    private fun emitHaptic(event: GameHapticEvent) {
        if (_uiState.value.vibrationEnabled) {
            _haptics.tryEmit(event)
        }
    }

    private fun showToast(message: String, isError: Boolean) {
        _uiState.update { it.copy(toastMessage = message, isErrorToast = isError) }
        viewModelScope.launch {
            delay(2000L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        soundSynth.release()
    }
}
