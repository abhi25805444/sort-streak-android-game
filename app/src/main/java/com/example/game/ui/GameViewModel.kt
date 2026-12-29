package com.example.game.ui

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.analytics.GameAnalytics
import com.example.game.audio.SoundSynth
import com.example.game.data.GamePreferences
import com.example.game.generator.LevelGenerator
import com.example.game.model.AppScreen
import com.example.game.model.CHEST_INTERVAL_LEVELS
import com.example.game.model.DropValidationResult
import com.example.game.model.FlowerColor
import com.example.game.model.MOSAIC_TILE_COUNT
import com.example.game.model.GameBoardSnapshot
import com.example.game.model.GameTab
import com.example.game.model.HintSubChainMove
import com.example.game.model.MAX_EXTRA_BUFFERS
import com.example.game.model.MAX_UNDOS_PER_LEVEL
import com.example.game.model.PotKind
import com.example.game.model.PuzzleLevel
import com.example.game.model.RibbonSlot
import com.example.game.model.canPickupSubChain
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

enum class MoveMode {
    SELECTED,
    DRAGGING,
}

enum class ToastTier {
    SMOOTH_MOVE,
    BLOOM_CELEBRATION,
    INVALID_MOVE,
}

enum class BufferGuideStep {
    IDLE,
    PROMPT,
    SPAWNED,
    DONE,
}

/**
 * Immutable notification payload so contents never collapse or empty out during exit transitions.
 */
data class ToastState(
    val id: Long,
    val text: String,
    val tier: ToastTier,
    val icon: ImageVector? = null,
    val accentColor: Color? = null,
)

/**
 * Single Source of Truth for active pointer/selection interaction.
 * NEVER stores a copy of the flower list — always derived from activeRibbons[sourceCol].
 */
data class ActiveMove(
    val sourceCol: Int,
    val startIndex: Int,
    val mode: MoveMode,
    val pointerId: Long? = null,
    val startOffset: Offset = Offset.Zero,
    val currentOffset: Offset = Offset.Zero,
    val grabOffset: Offset = Offset.Zero,
)

data class LandingJuiceAnim(
    val id: Long,
    val targetCol: Int,
    val landedStartIndex: Int,
    val landedCount: Int,
    val color: FlowerColor,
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
    val originRibbonIndex: Int? = null,
)

data class TutorialGuideSpec(
    val step: Int,
    val sourceCol: Int,
    val startIndex: Int,
    val targetCol: Int,
)

fun tutorialSpecForStep(step: Int?): TutorialGuideSpec? = when (step) {
    0 -> TutorialGuideSpec(step = 0, sourceCol = 1, startIndex = 3, targetCol = 0)
    1 -> TutorialGuideSpec(step = 1, sourceCol = 2, startIndex = 3, targetCol = 0)
    2 -> TutorialGuideSpec(step = 2, sourceCol = 1, startIndex = 0, targetCol = 2)
    3 -> TutorialGuideSpec(step = 3, sourceCol = 2, startIndex = 0, targetCol = 1)
    else -> null
}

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
    val activeMove: ActiveMove? = null,
    val hoveredCol: Int? = null,
    val validDropTargets: Set<Int> = emptySet(),
    val tutorialStep: Int? = null,
    val tutorialBannerPaused: Boolean = false,
    val bufferGuideStep: BufferGuideStep = BufferGuideStep.IDLE,
    val hasShownBufferGuide: Boolean = false,
    val moves: Int = 0,
    val elapsedSeconds: Int = 0,
    val bloomComboCount: Int = 0,
    val coins: Int = 100,
    val mosaicTilesUnlocked: Int = 0,
    val lastSeenMosaicTiles: Int = 0,
    val prevMosaicTilesBeforeWin: Int = 0,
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
    val showGuideDialog: Boolean = false,
    val showLeaveConfirm: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showResetConfirm: Boolean = false,
    val showVictoryModal: Boolean = false,
    val victoryStars: Int = 3,
    val victoryHeadline: String = "IMPRESSIVE!",
    val lastEarnedCoins: Int = 0,
    val lastChestUnlocked: Boolean = false,
    val lastChestProgress: Int = 0,
    val activeToast: ToastState? = null,
    val landingJuice: LandingJuiceAnim? = null,
    val fullBloomAnim: FullBloomAnim? = null,
    val revealBursts: List<RevealBurstAnim> = emptyList(),
    val lockBreakAnims: List<LockBreakAnim> = emptyList(),
    val lockedShakeRibbonIndex: Int? = null,
    val levelEntryTrigger: Long = 0L,
    val extraBufferSlotId: Long? = null,
    val slideShiftTrigger: Long = 0L,
    val shiftedFromIndex: Int? = null,
    val incomingPotIndex: Int? = null,
    val isLoading: Boolean = false,
) {
    val chestProgressOutOf10: Int
        get() = if (lastChestUnlocked) CHEST_INTERVAL_LEVELS else (levelsCompletedTotal % CHEST_INTERVAL_LEVELS)

    val tutorialSpec: TutorialGuideSpec?
        get() = tutorialSpecForStep(tutorialStep)

    val areBoostersLockedLv2: Boolean
        get() = activeTab == GameTab.LEVEL && levelNumber == 1

    val showBoosterBar: Boolean
        get() = !(activeTab == GameTab.LEVEL && levelNumber == 1 && tutorialStep != null && tutorialStep in 0..3)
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
    private var toastJob: Job? = null
    private var tutorialJob: Job? = null
    private var bufferIdleJob: Job? = null
    private var bufferGuideDoneJob: Job? = null
    private var animSeq = 1L
    private var toastSeq = 1L
    private var extraSlotId = 990000L
    private var isAnimating = false
    private var savedCampaignLevel = 1
    private var marimbaChainStep = 0
    private var hasShownQueueIncomingTip = false
    private var hasShownBufferGuidePersisted = false
    private var hasUsedBufferThisLevel = false
    private var invalidDropCountThisLevel = 0

    init {
        viewModelScope.launch {
            val saved = preferences.loadOnce()
            soundSynth.isEnabled = saved.soundEnabled
            savedCampaignLevel = saved.currentLevel.coerceAtLeast(1)
            hasShownBufferGuidePersisted = saved.hasShownBufferGuide
            val today = LevelGenerator.todayDateKey()
            _uiState.update {
                it.copy(
                    levelNumber = savedCampaignLevel,
                    coins = saved.coins,
                    mosaicTilesUnlocked = saved.mosaicTilesUnlocked,
                    lastSeenMosaicTiles = saved.lastSeenMosaicTiles,
                    prevMosaicTilesBeforeWin = saved.mosaicTilesUnlocked,
                    levelsCompletedTotal = saved.levelsCompletedTotal,
                    streak = saved.currentStreak,
                    bestStreak = saved.bestStreak,
                    soundEnabled = saved.soundEnabled,
                    vibrationEnabled = saved.vibrationEnabled,
                    dailyDateKey = today,
                    isDailyCompletedToday = saved.lastDailyCompletedDate == today,
                    hasShownBufferGuide = saved.hasShownBufferGuide,
                    bufferGuideStep = if (saved.hasShownBufferGuide) BufferGuideStep.DONE else BufferGuideStep.IDLE,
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

    fun requestLeaveLevel() {
        val s = _uiState.value
        if (s.currentScreen == AppScreen.GAME && s.moves > 0 && !s.showVictoryModal) {
            soundSynth.playBooster()
            _uiState.update { it.copy(showLeaveConfirm = true) }
        } else {
            returnToHome()
        }
    }

    fun dismissLeaveConfirm() {
        _uiState.update { it.copy(showLeaveConfirm = false) }
    }

    fun dismissOutOfMovesDialog() {
        _uiState.update { it.copy(isStuck = false) }
    }

    fun returnToHome() {
        stopTimer()
        cancelBufferGuideTimers()
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                showVictoryModal = false,
                showLeaveConfirm = false,
                showRestartConfirm = false,
                activeMove = null,
                hoveredCol = null,
                validDropTargets = emptySet(),
                activeToast = null,
                bufferGuideStep = if (hasShownBufferGuidePersisted) BufferGuideStep.DONE else BufferGuideStep.IDLE,
            )
        }
    }

    fun onMosaicUnlockAnimationFinished(unlockedCount: Int) {
        soundSynth.playTileUnlock()
        _uiState.update { it.copy(lastSeenMosaicTiles = unlockedCount) }
        viewModelScope.launch { preferences.markMosaicTilesSeen(unlockedCount) }
    }

    fun loadLevel(levelNumber: Int, isDaily: Boolean) {
        GameAnalytics.logLevelStart(if (isDaily) 0 else levelNumber)
        stopTimer()
        toastJob?.cancel()
        tutorialJob?.cancel()
        cancelBufferGuideTimers()
        isAnimating = false
        history.clear()
        marimbaChainStep = 0
        hasShownQueueIncomingTip = false
        hasUsedBufferThisLevel = false
        invalidDropCountThisLevel = 0
        _uiState.update {
            it.copy(
                isLoading = true,
                showVictoryModal = false,
                showRestartConfirm = false,
                showGuideDialog = false,
                activeToast = null,
                landingJuice = null,
                fullBloomAnim = null,
                activeMove = null,
                hoveredCol = null,
                validDropTargets = emptySet(),
                tutorialStep = null,
                tutorialBannerPaused = false,
                bufferGuideStep = if (hasShownBufferGuidePersisted) BufferGuideStep.DONE else BufferGuideStep.IDLE,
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
            val startTutorialStep = if (!isDaily && puzzle.levelNumber == 1) 0 else null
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
                    tutorialStep = startTutorialStep,
                    tutorialBannerPaused = false,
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
                    extraBufferSlotId = null,
                    levelEntryTrigger = animSeq++,
                    showLeaveConfirm = false,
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

    // -------------------------------------------------------------------------
    // UNIFIED ActiveMove TOUCH & DRAG STATE MACHINE
    // -------------------------------------------------------------------------

    fun canStartMoveFrom(col: Int, startIndex: Int): Boolean {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating || state.tutorialBannerPaused) return false
        if (col !in state.activeRibbons.indices) return false
        val ribbon = state.activeRibbons[col]
        if (startIndex !in ribbon.flowers.indices) return false
        // Gently restrict source during guided tutorial steps 0..3 so sequence never breaks
        val spec = state.tutorialSpec
        if (spec != null && (col != spec.sourceCol || startIndex != spec.startIndex)) {
            return false
        }
        if (!canPickupSubChain(ribbon, startIndex)) {
            triggerLockedFeedback(col)
            return false
        }
        return true
    }

    fun startDragging(
        sourceCol: Int,
        startIndex: Int,
        pointerId: Long,
        startOffset: Offset,
        currentOffset: Offset,
        grabOffset: Offset,
        hoveredCol: Int?,
    ) {
        val state = _uiState.value
        if (!canStartMoveFrom(sourceCol, startIndex)) return
        val spec = state.tutorialSpec
        val valid = if (spec != null) {
            setOf(spec.targetCol)
        } else {
            getValidDropTargets(state.activeRibbons, sourceCol, startIndex)
        }
        bufferIdleJob?.cancel()
        soundSynth.playPickup()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                activeMove = ActiveMove(
                    sourceCol = sourceCol,
                    startIndex = startIndex,
                    mode = MoveMode.DRAGGING,
                    pointerId = pointerId,
                    startOffset = startOffset,
                    currentOffset = currentOffset,
                    grabOffset = grabOffset,
                ),
                // Step 4 ("Now fill the rest!") fades out as soon as player starts their next move
                tutorialStep = if (it.tutorialStep == 4) null else it.tutorialStep,
                hoveredCol = hoveredCol?.takeIf { c -> c != sourceCol },
                validDropTargets = valid,
            )
        }
    }

    fun updateDrag(currentOffset: Offset, hoveredCol: Int?) {
        _uiState.update { s ->
            val cur = s.activeMove ?: return@update s
            if (cur.mode != MoveMode.DRAGGING) return@update s
            s.copy(
                activeMove = cur.copy(currentOffset = currentOffset),
                hoveredCol = hoveredCol?.takeIf { c -> c != cur.sourceCol },
            )
        }
    }

    fun finishDrag(targetCol: Int?) {
        val cur = _uiState.value.activeMove
        if (cur == null || cur.mode != MoveMode.DRAGGING) {
            clearActiveMove()
            return
        }
        if (targetCol == null || targetCol == cur.sourceCol) {
            clearActiveMove()
            return
        }
        attemptDrop(cur.sourceCol, cur.startIndex, targetCol)
    }

    fun onTapSelectFlower(col: Int, startIndex: Int) {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating || state.tutorialBannerPaused) return
        val cur = state.activeMove
        if (cur != null && cur.mode == MoveMode.SELECTED && cur.sourceCol == col && cur.startIndex == startIndex) {
            clearActiveMove()
            return
        }
        if (!canStartMoveFrom(col, startIndex)) return
        val spec = state.tutorialSpec
        val valid = if (spec != null) {
            setOf(spec.targetCol)
        } else {
            getValidDropTargets(state.activeRibbons, col, startIndex)
        }
        soundSynth.playPickup()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                activeMove = ActiveMove(
                    sourceCol = col,
                    startIndex = startIndex,
                    mode = MoveMode.SELECTED,
                ),
                tutorialStep = if (it.tutorialStep == 4) null else it.tutorialStep,
                hoveredCol = null,
                validDropTargets = valid,
            )
        }
    }

    fun clearActiveMove() {
        _uiState.update {
            it.copy(activeMove = null, hoveredCol = null, validDropTargets = emptySet())
        }
        scheduleBufferIdleTimerIfEligible()
    }

    fun attemptDrop(fromCol: Int, startIndex: Int, toCol: Int) {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating || state.tutorialBannerPaused) {
            clearActiveMove()
            return
        }

        val spec = state.tutorialSpec
        if (spec != null && (fromCol != spec.sourceCol || startIndex != spec.startIndex || toCol != spec.targetCol)) {
            clearActiveMove()
            return
        }

        when (validateSubChainDrop(state.activeRibbons, fromCol, startIndex, toCol)) {
            DropValidationResult.SAME_RIBBON -> clearActiveMove()
            DropValidationResult.LOCKED -> {
                clearActiveMove()
                triggerLockedFeedback(fromCol)
            }
            DropValidationResult.COLOR_MISMATCH -> {
                soundSynth.playInvalidDrop()
                emitHaptic(GameHapticEvent.ErrorBuzz)
                showNotification(
                    text = "Connect same color.",
                    tier = ToastTier.INVALID_MOVE,
                    icon = Icons.Rounded.WarningAmber,
                    durationMs = 1650L,
                )
                clearActiveMove()
                onInvalidDropRecorded()
            }
            DropValidationResult.CAPACITY_EXCEEDED -> {
                soundSynth.playInvalidDrop()
                emitHaptic(GameHapticEvent.ErrorBuzz)
                showNotification(
                    text = "Not enough space.",
                    tier = ToastTier.INVALID_MOVE,
                    icon = Icons.Rounded.WarningAmber,
                    durationMs = 1650L,
                )
                clearActiveMove()
                onInvalidDropRecorded()
            }
            DropValidationResult.VALID -> {
                executeValidSubChainMove(fromCol, startIndex, toCol)
            }
        }
    }

    private fun executeValidSubChainMove(fromCol: Int, startIndex: Int, toCol: Int) {
        val state = _uiState.value
        val src = state.activeRibbons[fromCol]
        val dst = state.activeRibbons[toCol]
        val movingChain = src.flowers.subList(startIndex, src.flowers.size)
        val remainingSrc = src.flowers.subList(0, startIndex)
        val landedStartIdx = dst.flowers.size
        val headColor = movingChain.first().color
        val dstWasEmpty = dst.isEmpty
        val linkedSameColor = !dstWasEmpty && dst.flowers.last().color == headColor
        val matchesOwnEmptyTarget = dstWasEmpty && dst.kind == PotKind.COLORED_TARGET && dst.targetColor == headColor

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

        if (linkedSameColor) {
            marimbaChainStep = (marimbaChainStep + 1).coerceAtMost(7)
            soundSynth.playLinkDrop(marimbaChainStep)
        } else {
            marimbaChainStep = if (matchesOwnEmptyTarget) 2 else 0
            soundSynth.playLinkDrop(marimbaChainStep)
        }
        emitHaptic(GameHapticEvent.LightTap)

        val newRibbons = state.activeRibbons.toMutableList()
        var revealedAnim: RevealBurstAnim? = null
        val finalSrcFlowers = if (remainingSrc.isNotEmpty() && remainingSrc.last().isMystery) {
            val exposed = remainingSrc.last().copy(isMystery = false)
            revealedAnim = RevealBurstAnim(animSeq++, fromCol, remainingSrc.lastIndex, exposed.color)
            soundSynth.playReveal()
            remainingSrc.dropLast(1) + exposed
        } else {
            remainingSrc
        }

        newRibbons[fromCol] = src.copy(flowers = finalSrcFlowers)
        newRibbons[toCol] = dst.copy(flowers = dst.flowers + movingChain)

        val juiceId = animSeq++
        val juice = LandingJuiceAnim(
            id = juiceId,
            targetCol = toCol,
            landedStartIndex = landedStartIdx,
            landedCount = movingChain.size,
            color = headColor,
        )

        _uiState.update { s ->
            s.copy(
                activeRibbons = newRibbons,
                moves = s.moves + 1,
                activeMove = null,
                hoveredCol = null,
                validDropTargets = emptySet(),
                activeHint = null,
                isStuck = false,
                canUndo = history.isNotEmpty() && s.undosRemaining > 0,
                landingJuice = juice,
                revealBursts = if (revealedAnim != null) s.revealBursts + revealedAnim else s.revealBursts,
            )
        }

        val readyIdx = newRibbons.indexOfFirst { it.isFullBloom() }
        val completedTutorialStep = state.tutorialStep
        if (completedTutorialStep != null && completedTutorialStep in 0..3) {
            // Handle smooth pauses between guided tutorial steps
            if (completedTutorialStep == 2 && readyIdx >= 0) {
                // Step 2 triggers Blue Pot Full Bloom; hide banner until bloom animation finishes
                _uiState.update { it.copy(tutorialBannerPaused = true) }
            } else {
                val pauseMs = if (completedTutorialStep == 3) 260L else 450L
                val nextStep = completedTutorialStep + 1
                _uiState.update { it.copy(tutorialBannerPaused = true) }
                tutorialJob?.cancel()
                tutorialJob = viewModelScope.launch {
                    delay(pauseMs)
                    _uiState.update {
                        if (it.tutorialStep == completedTutorialStep) {
                            it.copy(tutorialStep = nextStep, tutorialBannerPaused = false)
                        } else it
                    }
                }
            }
        } else if (readyIdx < 0) {
            when {
                matchesOwnEmptyTarget -> showNotification(
                    text = "Perfect Match",
                    tier = ToastTier.SMOOTH_MOVE,
                    icon = Icons.Rounded.AutoAwesome,
                    accentColor = headColor.midColor,
                    durationMs = 1100L,
                )
                linkedSameColor -> showNotification(
                    text = "Nice Link",
                    tier = ToastTier.SMOOTH_MOVE,
                    icon = Icons.Rounded.AutoAwesome,
                    accentColor = headColor.midColor,
                    durationMs = 1100L,
                )
                revealedAnim != null -> showNotification(
                    text = "Smart Move",
                    tier = ToastTier.SMOOTH_MOVE,
                    icon = Icons.Rounded.AutoAwesome,
                    accentColor = revealedAnim.color.midColor,
                    durationMs = 1100L,
                )
            }
        }

        viewModelScope.launch {
            delay(540L)
            _uiState.update { if (it.landingJuice?.id == juiceId) it.copy(landingJuice = null) else it }
        }

        if (revealedAnim != null) {
            val rid = revealedAnim.id
            viewModelScope.launch {
                delay(620L)
                _uiState.update { it.copy(revealBursts = it.revealBursts.filterNot { b -> b.id == rid }) }
            }
        }

        if (readyIdx >= 0) {
            viewModelScope.launch { triggerFullBloomSequence(readyIdx) }
        } else {
            checkDeadlock()
            evaluateTightBoardForBufferGuide()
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
        val banner = when (nextCombo) {
            1 -> "Full Bloom!"
            2 -> "Nice!"
            3 -> "Great!"
            4 -> "Excellent!"
            else -> "Amazing!"
        }
        val hasQueue = state.queuedPots.isNotEmpty()

        soundSynth.playFullBloom(nextCombo)
        emitHaptic(GameHapticEvent.FullBloom)
        showNotification(
            text = banner,
            tier = ToastTier.BLOOM_CELEBRATION,
            icon = Icons.Rounded.AutoAwesome,
            accentColor = bloomColor.midColor,
            durationMs = 1350L,
        )

        // Auto-dismiss safeguard: smoothly close Buffer guide if player blooms on their own!
        cancelBufferIdleTimer()
        _uiState.update {
            it.copy(
                bloomComboCount = nextCombo,
                fullBloomAnim = FullBloomAnim(animSeq++, ribbonIndex, bloomColor, banner, hasQueue),
                bufferGuideStep = if (it.bufferGuideStep == BufferGuideStep.PROMPT) BufferGuideStep.DONE else it.bufferGuideStep,
            )
        }

        delay(620L)

        val unlockTargets = mutableListOf<LockBreakAnim>()
        val unlockedActive = _uiState.value.activeRibbons.mapIndexed { rIdx, slot ->
            val newFlowers = slot.flowers.mapIndexed { sIdx, fl ->
                if (fl.lockKeyColor == bloomColor) {
                    val shiftedLockCol = if (rIdx > ribbonIndex) rIdx - 1 else rIdx
                    unlockTargets.add(
                        LockBreakAnim(
                            id = animSeq++,
                            ribbonIndex = shiftedLockCol,
                            slotIndex = sIdx,
                            keyColor = bloomColor,
                            originRibbonIndex = ribbonIndex,
                        )
                    )
                    fl.copy(lockKeyColor = null)
                } else fl
            }
            slot.copy(flowers = newFlowers)
        }

        val nextActive = unlockedActive.toMutableList()
        val nextQueue = _uiState.value.queuedPots.toMutableList()
        nextActive.removeAt(ribbonIndex)

        var incomingIdx: Int? = null
        if (nextQueue.isNotEmpty()) {
            nextActive.add(nextQueue.removeAt(0))
            incomingIdx = nextActive.lastIndex
        }

        val updatedCompleted = _uiState.value.completedShelfPots + bloomColor
        _uiState.update {
            it.copy(
                activeRibbons = nextActive,
                queuedPots = nextQueue,
                completedShelfPots = updatedCompleted,
                fullBloomAnim = null,
                slideShiftTrigger = animSeq++,
                shiftedFromIndex = ribbonIndex,
                incomingPotIndex = incomingIdx,
                lockBreakAnims = it.lockBreakAnims + unlockTargets,
            )
        }

        if (unlockTargets.isNotEmpty()) {
            soundSynth.playLockBreak()
            showNotification(
                text = "Vine lock broken!",
                tier = ToastTier.SMOOTH_MOVE,
                icon = Icons.Rounded.Lock,
                durationMs = 1200L,
            )
            val ids = unlockTargets.map { it.id }.toSet()
            viewModelScope.launch {
                delay(720L)
                _uiState.update { it.copy(lockBreakAnims = it.lockBreakAnims.filterNot { a -> a.id in ids }) }
            }
        }

        val isFinalPot = updatedCompleted.size >= _uiState.value.totalTargetPots
        delay(if (isFinalPot) 450L else 420L)
        _uiState.update { it.copy(shiftedFromIndex = null, incomingPotIndex = null) }

        // Advance Tutorial Step 2 -> Step 3 strictly after Blue Pot bloom + pot re-centering finishes
        if (_uiState.value.tutorialStep == 2) {
            _uiState.update { it.copy(tutorialStep = 3, tutorialBannerPaused = false) }
        } else if (incomingIdx != null && !hasShownQueueIncomingTip && unlockTargets.isEmpty()) {
            hasShownQueueIncomingTip = true
            showNotification(
                text = "New pot sliding in!",
                tier = ToastTier.SMOOTH_MOVE,
                icon = Icons.Rounded.AutoAwesome,
                durationMs = 1400L,
            )
        }

        if (isFinalPot) {
            triggerVictory()
            isAnimating = false
            return
        }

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
        cancelBufferIdleTimer()
        val s = _uiState.value
        val prevTiles = s.mosaicTilesUnlocked
        val isDaily = s.activeTab == GameTab.DAILY
        val reward = preferences.recordLevelWin(s.levelNumber, isDaily, s.currentLevel?.dailyDateKey)
        if (!isDaily) savedCampaignLevel = s.levelNumber + 1

        GameAnalytics.logLevelComplete(s.levelNumber, s.moves, s.elapsedSeconds, stars = 3)
        if (reward.newMosaicTiles >= MOSAIC_TILE_COUNT) {
            GameAnalytics.logSceneUnlocked(((s.levelNumber - 1) / MOSAIC_TILE_COUNT) + 1)
        }

        val stars = when {
            s.moves <= (s.totalTargetPots * 6).coerceAtLeast(12) -> 3
            s.moves <= (s.totalTargetPots * 9).coerceAtLeast(18) -> 2
            else -> 1
        }
        val headline = when {
            stars == 3 && reward.newStreak >= 3 -> "GARDEN MASTER!"
            stars == 3 -> "IMPRESSIVE!"
            else -> "FULL BLOOM!"
        }

        soundSynth.playVictoryFanfare()
        emitHaptic(GameHapticEvent.Victory)
        delay(220L)
        _uiState.update {
            it.copy(
                streak = reward.newStreak,
                bestStreak = maxOf(it.bestStreak, reward.newStreak),
                coins = reward.totalCoins,
                prevMosaicTilesBeforeWin = prevTiles,
                mosaicTilesUnlocked = reward.newMosaicTiles,
                levelsCompletedTotal = it.levelsCompletedTotal + 1,
                victoryStars = stars,
                victoryHeadline = headline,
                lastEarnedCoins = reward.coinsEarned,
                lastChestUnlocked = reward.chestUnlocked,
                lastChestProgress = reward.newChestProgress,
                isDailyCompletedToday = if (isDaily) true else it.isDailyCompletedToday,
                showVictoryModal = true,
                activeToast = null,
                bufferGuideStep = if (it.bufferGuideStep == BufferGuideStep.PROMPT) BufferGuideStep.DONE else it.bufferGuideStep,
            )
        }
    }

    private fun triggerLockedFeedback(col: Int) {
        soundSynth.playInvalidDrop()
        emitHaptic(GameHapticEvent.ErrorBuzz)
        showNotification(
            text = "Bloom the glowing Key Pot to unlock.",
            tier = ToastTier.INVALID_MOVE,
            icon = Icons.Rounded.Lock,
            durationMs = 1800L,
        )
        _uiState.update { it.copy(lockedShakeRibbonIndex = col) }
        viewModelScope.launch {
            delay(360L)
            _uiState.update { if (it.lockedShakeRibbonIndex == col) it.copy(lockedShakeRibbonIndex = null) else it }
        }
    }

    fun onHintClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (state.areBoostersLockedLv2) return
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        val hint = AStarSolver.findBestHint(state.activeRibbons)
        if (hint != null) {
            _uiState.update {
                it.copy(
                    activeHint = hint,
                    activeMove = ActiveMove(hint.fromRibbon, hint.fromIndex, MoveMode.SELECTED),
                    hoveredCol = null,
                    validDropTargets = getValidDropTargets(state.activeRibbons, hint.fromRibbon, hint.fromIndex),
                )
            }
        } else {
            showNotification(
                text = if (state.extraBuffersRemaining > 0) "Try adding an extra White Buffer!" else "No valid move found",
                tier = ToastTier.INVALID_MOVE,
                icon = Icons.Rounded.WarningAmber,
                durationMs = 1650L,
            )
        }
    }

    fun onUndoClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (state.areBoostersLockedLv2) return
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
                activeMove = null,
                hoveredCol = null,
                validDropTargets = emptySet(),
                activeHint = null,
                isStuck = false,
            )
        }
    }

    fun onAddBufferClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimating) return
        if (state.areBoostersLockedLv2) return
        if (state.extraBuffersRemaining <= 0) {
            soundSynth.playInvalidDrop()
            showNotification("Extra buffer already used", ToastTier.INVALID_MOVE, Icons.Rounded.WarningAmber, durationMs = 1500L)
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
        val wasGuidePrompt = state.bufferGuideStep == BufferGuideStep.PROMPT
        hasUsedBufferThisLevel = true
        cancelBufferIdleTimer()
        if (!hasShownBufferGuidePersisted) {
            hasShownBufferGuidePersisted = true
            viewModelScope.launch { preferences.markBufferGuideShown() }
        }
        val newSlotId = extraSlotId++
        val extra = RibbonSlot(newSlotId, PotKind.WHITE_BUFFER, null, emptyList())
        _uiState.update {
            it.copy(
                activeRibbons = it.activeRibbons + extra,
                extraBufferAdded = true,
                extraBufferSlotId = newSlotId,
                extraBuffersRemaining = 0,
                canUndo = it.undosRemaining > 0,
                isStuck = false,
                activeMove = null,
                hoveredCol = null,
                validDropTargets = emptySet(),
                activeHint = null,
                hasShownBufferGuide = true,
                bufferGuideStep = if (wasGuidePrompt) BufferGuideStep.SPAWNED else BufferGuideStep.DONE,
            )
        }
        if (wasGuidePrompt) {
            showNotification(
                text = "Extra rope added! Park flowers here to unlock moves.",
                tier = ToastTier.SMOOTH_MOVE,
                icon = Icons.Rounded.AutoAwesome,
                durationMs = 2800L,
            )
            bufferGuideDoneJob?.cancel()
            bufferGuideDoneJob = viewModelScope.launch {
                delay(300L)
                _uiState.update {
                    if (it.bufferGuideStep == BufferGuideStep.SPAWNED) {
                        it.copy(bufferGuideStep = BufferGuideStep.DONE)
                    } else it
                }
            }
        } else {
            showNotification("Extra Buffer Added!", ToastTier.SMOOTH_MOVE, Icons.Rounded.AutoAwesome, durationMs = 1150L)
        }
    }

    fun onDismissBufferGuide() {
        cancelBufferIdleTimer()
        _uiState.update { it.copy(bufferGuideStep = BufferGuideStep.DONE) }
    }

    private fun isBufferGuideEligible(state: GameUiState = _uiState.value): Boolean =
        state.currentScreen == AppScreen.GAME &&
            !state.isLoading &&
            !state.showVictoryModal &&
            !state.showRestartConfirm &&
            !state.showLeaveConfirm &&
            !state.showGuideDialog &&
            !state.areBoostersLockedLv2 &&
            state.levelNumber >= 2 &&
            !hasShownBufferGuidePersisted &&
            !hasUsedBufferThisLevel &&
            state.extraBuffersRemaining > 0 &&
            state.bufferGuideStep == BufferGuideStep.IDLE

    private fun triggerBufferGuidePrompt() {
        val state = _uiState.value
        if (!isBufferGuideEligible(state)) return
        hasShownBufferGuidePersisted = true
        cancelBufferIdleTimer()
        _uiState.update {
            it.copy(
                hasShownBufferGuide = true,
                bufferGuideStep = BufferGuideStep.PROMPT,
            )
        }
        viewModelScope.launch { preferences.markBufferGuideShown() }
    }

    private fun onInvalidDropRecorded() {
        invalidDropCountThisLevel++
        if (invalidDropCountThisLevel >= 2 && isBufferGuideEligible()) {
            triggerBufferGuidePrompt()
        } else {
            scheduleBufferIdleTimerIfEligible()
        }
    }

    private fun evaluateTightBoardForBufferGuide() {
        val state = _uiState.value
        if (!isBufferGuideEligible(state)) return
        val hasZeroEmpty = state.activeRibbons.none { it.isEmpty }
        if (state.moves >= 2 && hasZeroEmpty) {
            val productive = AStarSolver.countProductiveMoves(state.activeRibbons)
            if (productive <= 1) {
                triggerBufferGuidePrompt()
                return
            }
        }
        scheduleBufferIdleTimerIfEligible()
    }

    private fun scheduleBufferIdleTimerIfEligible() {
        cancelBufferIdleTimer()
        val state = _uiState.value
        if (!isBufferGuideEligible(state)) return
        val hasZeroEmpty = state.activeRibbons.none { it.isEmpty }
        if (state.moves >= 1 && hasZeroEmpty && state.activeMove?.mode != MoveMode.DRAGGING && !isAnimating) {
            bufferIdleJob = viewModelScope.launch {
                delay(9000L)
                val latest = _uiState.value
                if (isBufferGuideEligible(latest) &&
                    latest.moves >= 1 &&
                    latest.activeRibbons.none { it.isEmpty } &&
                    latest.activeMove?.mode != MoveMode.DRAGGING &&
                    !isAnimating
                ) {
                    triggerBufferGuidePrompt()
                }
            }
        }
    }

    private fun cancelBufferIdleTimer() {
        bufferIdleJob?.cancel()
        bufferIdleJob = null
    }

    private fun cancelBufferGuideTimers() {
        cancelBufferIdleTimer()
        bufferGuideDoneJob?.cancel()
        bufferGuideDoneJob = null
    }

    fun onNextLevelFromVictory() {
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update { it.copy(activeTab = GameTab.LEVEL, showVictoryModal = false) }
        loadLevel(savedCampaignLevel, isDaily = false)
    }

    fun onReplayCurrentLevel() {
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        val s = _uiState.value
        _uiState.update { it.copy(showVictoryModal = false) }
        loadLevel(if (s.activeTab == GameTab.DAILY) 0 else s.levelNumber, isDaily = s.activeTab == GameTab.DAILY)
    }

    fun onOpenSettings() {
        soundSynth.playBooster()
        _uiState.update { it.copy(showSettingsModal = true) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettingsModal = false) }
    }

    fun onOpenGuide() {
        soundSynth.playBooster()
        emitHaptic(GameHapticEvent.LightTap)
        _uiState.update { it.copy(showGuideDialog = true) }
    }

    fun onDismissGuide() {
        _uiState.update { it.copy(showGuideDialog = false) }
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
        hasShownBufferGuidePersisted = false
        cancelBufferGuideTimers()
        viewModelScope.launch {
            preferences.resetAllProgress()
            _uiState.update {
                it.copy(
                    levelNumber = 1,
                    coins = 100,
                    mosaicTilesUnlocked = 0,
                    lastSeenMosaicTiles = 0,
                    prevMosaicTilesBeforeWin = 0,
                    levelsCompletedTotal = 0,
                    streak = 0,
                    bestStreak = 0,
                    isDailyCompletedToday = false,
                    hasShownBufferGuide = false,
                    bufferGuideStep = BufferGuideStep.IDLE,
                    showResetConfirm = false,
                    showSettingsModal = false,
                )
            }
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
        _uiState.update { it.copy(showRestartConfirm = false, streak = 0) }
        viewModelScope.launch { preferences.resetStreak() }
        loadLevel(if (state.activeTab == GameTab.DAILY) 0 else state.levelNumber, state.activeTab == GameTab.DAILY)
    }

    private fun checkDeadlock() {
        val s = _uiState.value
        val anyMove = hasAnyValidSubChainMove(s.activeRibbons)
        val stuck = !anyMove && s.extraBuffersRemaining == 0 && s.completedShelfPots.size < s.totalTargetPots
        _uiState.update { it.copy(isStuck = stuck) }
    }

    private fun emitHaptic(event: GameHapticEvent) {
        if (_uiState.value.vibrationEnabled) _haptics.tryEmit(event)
    }

    private fun showNotification(
        text: String,
        tier: ToastTier,
        icon: ImageVector?,
        accentColor: Color? = null,
        durationMs: Long = 1100L,
    ) {
        toastJob?.cancel()
        val id = toastSeq++
        _uiState.update {
            it.copy(activeToast = ToastState(id = id, text = text, tier = tier, icon = icon, accentColor = accentColor))
        }
        toastJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { if (it.activeToast?.id == id) it.copy(activeToast = null) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        cancelBufferGuideTimers()
        soundSynth.release()
    }
}
