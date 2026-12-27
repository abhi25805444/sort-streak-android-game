package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.SoundSynth
import com.example.game.data.GamePreferences
import com.example.game.generator.LevelGenerator
import com.example.game.model.BoardSnapshot
import com.example.game.model.Flower
import com.example.game.model.FlowerColor
import com.example.game.model.GameTab
import com.example.game.model.HintMove
import com.example.game.model.MAX_EXTRA_ROPES
import com.example.game.model.MAX_UNDOS_PER_LEVEL
import com.example.game.model.PotState
import com.example.game.model.PuzzleLevel
import com.example.game.model.ROPE_CAPACITY
import com.example.game.model.RopeState
import com.example.game.model.calculateStars
import com.example.game.model.getValidDestinations
import com.example.game.model.hasAnyValidMove
import com.example.game.model.isMoveValid
import com.example.game.solver.AStarSolver
import kotlinx.coroutines.Dispatchers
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

data class FlyingFlowerAnim(
    val id: Long,
    val flower: Flower,
    val fromRope: Int,
    val fromSlot: Int,
    val toRope: Int,
    val toSlot: Int,
    val isUndo: Boolean = false,
)

data class HarvestAnim(
    val id: Long,
    val color: FlowerColor,
    val fromRope: Int,
    val flowers: List<Flower>,
)

data class RevealBurstAnim(
    val id: Long,
    val ropeIndex: Int,
    val slotIndex: Int,
    val color: FlowerColor,
)

data class LockBreakAnim(
    val id: Long,
    val ropeIndex: Int,
    val slotIndex: Int,
    val keyColor: FlowerColor,
)

data class GameUiState(
    val activeTab: GameTab = GameTab.LEVEL,
    val levelNumber: Int = 1,
    val dailyDateKey: String = LevelGenerator.todayDateKey(),
    val isDailyCompletedToday: Boolean = false,
    val currentLevel: PuzzleLevel? = null,
    val ropes: List<RopeState> = emptyList(),
    val pots: List<PotState> = emptyList(),
    val selectedRopeIndex: Int? = null,
    val validTargets: Set<Int> = emptySet(),
    val moves: Int = 0,
    val parMoves: Int = 5,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val soundEnabled: Boolean = true,
    val undosRemaining: Int = MAX_UNDOS_PER_LEVEL,
    val extraRopesRemaining: Int = MAX_EXTRA_ROPES,
    val extraRopeAdded: Boolean = false,
    val canUndo: Boolean = false,
    val activeHint: HintMove? = null,
    val isSolvingHint: Boolean = false,
    val isStuck: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val showVictoryModal: Boolean = false,
    val victoryStars: Int = 3,
    val shakingPotColor: FlowerColor? = null,
    val toastMessage: String? = null,
    val flyingFlower: FlyingFlowerAnim? = null,
    val harvestAnim: HarvestAnim? = null,
    val revealBursts: List<RevealBurstAnim> = emptyList(),
    val lockBreakAnims: List<LockBreakAnim> = emptyList(),
    val lockedShakeRopeIndex: Int? = null,
    val isLoading: Boolean = true,
) {
    val bloomedCount: Int get() = pots.count { it.isBloomed }
    val totalPots: Int get() = pots.size
}

sealed interface GameHapticEvent {
    data object LightTap : GameHapticEvent
    data object ErrorBuzz : GameHapticEvent
    data object PotBloom : GameHapticEvent
    data object Victory : GameHapticEvent
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = GamePreferences(application.applicationContext)
    val soundSynth = SoundSynth()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<GameHapticEvent>(extraBufferCapacity = 8)
    val haptics: SharedFlow<GameHapticEvent> = _haptics.asSharedFlow()

    private val history = ArrayDeque<BoardSnapshot>()
    private var animSeq = 1L
    private var isAnimatingMove = false
    private var savedCampaignLevel = 1

    init {
        viewModelScope.launch {
            val saved = preferences.loadOnce()
            soundSynth.isEnabled = saved.soundEnabled
            savedCampaignLevel = saved.currentLevel.coerceAtLeast(1)
            val today = LevelGenerator.todayDateKey()
            _uiState.update {
                it.copy(
                    levelNumber = savedCampaignLevel,
                    streak = saved.currentStreak,
                    bestStreak = saved.bestStreak,
                    soundEnabled = saved.soundEnabled,
                    dailyDateKey = today,
                    isDailyCompletedToday = saved.lastDailyCompletedDate == today,
                )
            }
            loadLevel(savedCampaignLevel, isDaily = false)
        }
    }

    fun selectTab(tab: GameTab) {
        val current = _uiState.value
        if (current.activeTab == tab || isAnimatingMove) return
        soundSynth.playBooster()
        _haptics.tryEmit(GameHapticEvent.LightTap)
        if (tab == GameTab.DAILY) {
            val today = LevelGenerator.todayDateKey()
            _uiState.update { it.copy(activeTab = GameTab.DAILY, dailyDateKey = today) }
            loadLevel(levelNumber = 0, isDaily = true)
        } else {
            _uiState.update { it.copy(activeTab = GameTab.LEVEL) }
            loadLevel(levelNumber = savedCampaignLevel, isDaily = false)
        }
    }

    fun loadLevel(levelNumber: Int, isDaily: Boolean) {
        isAnimatingMove = false
        history.clear()
        _uiState.update { it.copy(isLoading = true, showVictoryModal = false, showRestartConfirm = false) }
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                if (isDaily) LevelGenerator.generateDailyLevel(LevelGenerator.todayDateKey())
                else LevelGenerator.generateLevel(levelNumber)
            }
            if (!isDaily) {
                savedCampaignLevel = puzzle.levelNumber
                preferences.saveCurrentLevel(puzzle.levelNumber)
            }
            val pots = puzzle.colors.map { color ->
                PotState(
                    color = color,
                    isBloomed = false,
                    isKeyPot = puzzle.keyPotColors.contains(color),
                )
            }
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    activeTab = if (isDaily) GameTab.DAILY else GameTab.LEVEL,
                    levelNumber = if (isDaily) state.levelNumber else puzzle.levelNumber,
                    currentLevel = puzzle,
                    ropes = puzzle.initialRopes,
                    pots = pots,
                    selectedRopeIndex = null,
                    validTargets = emptySet(),
                    moves = 0,
                    parMoves = puzzle.parMoves,
                    undosRemaining = MAX_UNDOS_PER_LEVEL,
                    extraRopesRemaining = MAX_EXTRA_ROPES,
                    extraRopeAdded = false,
                    canUndo = false,
                    activeHint = null,
                    isSolvingHint = false,
                    isStuck = false,
                    showVictoryModal = false,
                    shakingPotColor = null,
                    flyingFlower = null,
                    harvestAnim = null,
                    revealBursts = emptyList(),
                    lockBreakAnims = emptyList(),
                    lockedShakeRopeIndex = null,
                )
            }
        }
    }

    fun onRopeTapped(ropeIndex: Int) {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimatingMove) return
        if (ropeIndex !in state.ropes.indices) return

        val selected = state.selectedRopeIndex

        // Tapping same rope deselects cleanly without cost
        if (selected == ropeIndex) {
            soundSynth.playLift()
            _uiState.update { it.copy(selectedRopeIndex = null, validTargets = emptySet()) }
            return
        }

        // If a source rope is already selected, attempt a move to tapped destination
        if (selected != null) {
            if (isMoveValid(state.ropes, selected, ropeIndex)) {
                performMove(selected, ropeIndex)
                return
            }
            // Otherwise if tapped rope has an unlocked flower, switch selection directly
            val tappedBottom = state.ropes[ropeIndex].bottomFlower
            if (tappedBottom != null) {
                if (tappedBottom.isLocked) {
                    triggerLockedFeedback(ropeIndex)
                } else {
                    selectSourceRope(ropeIndex, state.ropes)
                }
            } else {
                // Invalid destination (color mismatch or full)
                soundSynth.playInvalid()
                _haptics.tryEmit(GameHapticEvent.ErrorBuzz)
                _uiState.update { it.copy(selectedRopeIndex = null, validTargets = emptySet()) }
            }
            return
        }

        // No rope selected yet -> select tapped rope if non-empty and unlocked
        val bottom = state.ropes[ropeIndex].bottomFlower ?: return
        if (bottom.isLocked) {
            triggerLockedFeedback(ropeIndex)
            return
        }
        selectSourceRope(ropeIndex, state.ropes)
    }

    private fun selectSourceRope(ropeIndex: Int, ropes: List<RopeState>) {
        val valid = getValidDestinations(ropes, ropeIndex)
        soundSynth.playLift()
        _haptics.tryEmit(GameHapticEvent.LightTap)
        _uiState.update {
            it.copy(
                selectedRopeIndex = ropeIndex,
                validTargets = valid,
            )
        }
    }

    private fun triggerLockedFeedback(ropeIndex: Int) {
        soundSynth.playInvalid()
        _haptics.tryEmit(GameHapticEvent.ErrorBuzz)
        showToast("Bloom the glowing Key Pot to unlock")
        _uiState.update { it.copy(lockedShakeRopeIndex = ropeIndex) }
        viewModelScope.launch {
            delay(360L)
            _uiState.update {
                if (it.lockedShakeRopeIndex == ropeIndex) it.copy(lockedShakeRopeIndex = null) else it
            }
        }
    }

    private fun performMove(fromRope: Int, toRope: Int) {
        val state = _uiState.value
        val srcRope = state.ropes[fromRope]
        val dstRope = state.ropes[toRope]
        val moving = srcRope.bottomFlower ?: return
        val fromSlot = srcRope.flowers.lastIndex
        val toSlot = dstRope.flowers.size

        // Save history snapshot before modifying board
        history.addLast(
            BoardSnapshot(
                ropes = state.ropes,
                pots = state.pots,
                moves = state.moves,
                extraRopeAdded = state.extraRopeAdded,
            )
        )

        isAnimatingMove = true
        val animId = animSeq++

        // Remove moving flower immediately from source rope for clean flying arc rendering
        val tempRopes = state.ropes.toMutableList()
        tempRopes[fromRope] = RopeState(srcRope.flowers.dropLast(1))

        _uiState.update {
            it.copy(
                ropes = tempRopes,
                selectedRopeIndex = null,
                validTargets = emptySet(),
                activeHint = null,
                isStuck = false,
                flyingFlower = FlyingFlowerAnim(
                    id = animId,
                    flower = moving,
                    fromRope = fromRope,
                    fromSlot = fromSlot,
                    toRope = toRope,
                    toSlot = toSlot,
                ),
            )
        }

        viewModelScope.launch {
            delay(235L) // Parabolic slide duration
            soundSynth.playDrop()
            _haptics.tryEmit(GameHapticEvent.LightTap)

            // Place flower on destination rope
            val updatedRopes = _uiState.value.ropes.toMutableList()
            updatedRopes[toRope] = RopeState(updatedRopes[toRope].flowers + moving)
            val newMoves = _uiState.value.moves + 1

            // Check if source rope just exposed a Mystery Flower at its bottom
            var revealedAnim: RevealBurstAnim? = null
            val exposedSrc = updatedRopes[fromRope].bottomFlower
            if (exposedSrc != null && exposedSrc.isMystery) {
                val revealedFlower = exposedSrc.copy(isMystery = false)
                val replaced = updatedRopes[fromRope].flowers.dropLast(1) + revealedFlower
                updatedRopes[fromRope] = RopeState(replaced)
                revealedAnim = RevealBurstAnim(
                    id = animSeq++,
                    ropeIndex = fromRope,
                    slotIndex = replaced.lastIndex,
                    color = revealedFlower.color,
                )
                soundSynth.playReveal()
            }

            _uiState.update { s ->
                s.copy(
                    ropes = updatedRopes,
                    moves = newMoves,
                    canUndo = history.isNotEmpty() && s.undosRemaining > 0,
                    flyingFlower = null,
                    revealBursts = if (revealedAnim != null) s.revealBursts + revealedAnim else s.revealBursts,
                )
            }

            if (revealedAnim != null) {
                val idToRemove = revealedAnim.id
                viewModelScope.launch {
                    delay(620L)
                    _uiState.update { it.copy(revealBursts = it.revealBursts.filterNot { b -> b.id == idToRemove }) }
                }
            }

            // Check if destination rope now has 5 matching unlocked flowers -> HARVEST!
            if (updatedRopes[toRope].isReadyToHarvest()) {
                executeHarvestSequence(toRope)
            } else {
                checkDeadlock()
                isAnimatingMove = false
            }
        }
    }

    private suspend fun executeHarvestSequence(ropeIndex: Int) {
        val currentState = _uiState.value
        val harvestFlowers = currentState.ropes[ropeIndex].flowers
        if (harvestFlowers.size != ROPE_CAPACITY) {
            isAnimatingMove = false
            return
        }
        val bloomColor = harvestFlowers.first().color

        // Clear rope immediately while the 5 flowers ascend in harvest animation
        val clearedRopes = currentState.ropes.toMutableList()
        clearedRopes[ropeIndex] = RopeState(emptyList())
        val hId = animSeq++
        _uiState.update {
            it.copy(
                ropes = clearedRopes,
                harvestAnim = HarvestAnim(
                    id = hId,
                    color = bloomColor,
                    fromRope = ropeIndex,
                    flowers = harvestFlowers,
                ),
            )
        }

        // Wait for staggered 5-flower ascent into overhead ceramic pot
        delay(560L)

        // Bloom the pot + shake + haptic + arpeggio!
        soundSynth.playPotBloom()
        _haptics.tryEmit(GameHapticEvent.PotBloom)

        val updatedPots = _uiState.value.pots.map { pot ->
            if (pot.color == bloomColor) pot.copy(isBloomed = true) else pot
        }
        _uiState.update {
            it.copy(
                pots = updatedPots,
                harvestAnim = null,
                shakingPotColor = bloomColor,
            )
        }
        showToast("${bloomColor.displayName} pot bloomed!")

        // Check if blooming this pot unlocks any vine-locked flowers!
        val unlockTargets = mutableListOf<LockBreakAnim>()
        val unlockedRopes = _uiState.value.ropes.mapIndexed { rIdx, rope ->
            val newFlowers = rope.flowers.mapIndexed { sIdx, flower ->
                if (flower.lockKeyColor == bloomColor) {
                    unlockTargets.add(
                        LockBreakAnim(
                            id = animSeq++,
                            ropeIndex = rIdx,
                            slotIndex = sIdx,
                            keyColor = bloomColor,
                        )
                    )
                    flower.copy(lockKeyColor = null)
                } else {
                    flower
                }
            }
            RopeState(newFlowers)
        }

        if (unlockTargets.isNotEmpty()) {
            delay(240L)
            soundSynth.playLockBreak()
            _uiState.update {
                it.copy(
                    ropes = unlockedRopes,
                    lockBreakAnims = it.lockBreakAnims + unlockTargets,
                )
            }
            showToast("Vine lock broken!")
            val ids = unlockTargets.map { it.id }.toSet()
            viewModelScope.launch {
                delay(720L)
                _uiState.update { it.copy(lockBreakAnims = it.lockBreakAnims.filterNot { a -> a.id in ids }) }
            }
        }

        delay(320L)
        _uiState.update { it.copy(shakingPotColor = null) }

        // Check if any unlocked rope became ready to harvest or if all pots are bloomed
        val readyOther = _uiState.value.ropes.indexOfFirst { it.isReadyToHarvest() }
        if (readyOther >= 0) {
            executeHarvestSequence(readyOther)
            return
        }

        if (_uiState.value.pots.all { it.isBloomed }) {
            triggerVictory()
        } else {
            checkDeadlock()
        }
        isAnimatingMove = false
    }

    private suspend fun triggerVictory() {
        val s = _uiState.value
        val stars = calculateStars(s.moves, s.parMoves)
        val level = s.currentLevel
        val isDaily = level?.isDaily == true
        val newStreak = preferences.recordLevelWin(
            levelNumber = s.levelNumber,
            starsEarned = stars,
            isDaily = isDaily,
            dailyDateKey = level?.dailyDateKey,
        )
        soundSynth.playVictory()
        _haptics.tryEmit(GameHapticEvent.Victory)
        delay(280L)
        _uiState.update {
            it.copy(
                streak = newStreak,
                bestStreak = maxOf(it.bestStreak, newStreak),
                victoryStars = stars,
                isDailyCompletedToday = if (isDaily) true else it.isDailyCompletedToday,
                showVictoryModal = true,
            )
        }
    }

    fun onHintClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimatingMove || state.isSolvingHint) return
        soundSynth.playBooster()
        _haptics.tryEmit(GameHapticEvent.LightTap)

        val bloomedColors = state.pots.filter { it.isBloomed }.map { it.color }.toSet()
        _uiState.update { it.copy(isSolvingHint = true, selectedRopeIndex = null, validTargets = emptySet()) }

        viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                AStarSolver.findNextHint(state.ropes, bloomedColors)
            }
            if (hint != null) {
                _uiState.update { it.copy(activeHint = hint, isSolvingHint = false) }
            } else {
                _uiState.update { it.copy(isSolvingHint = false) }
                showToast(
                    if (state.extraRopesRemaining > 0) "Try adding an extra rope!" else "No valid move found"
                )
            }
        }
    }

    fun onUndoClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimatingMove) return
        if (history.isEmpty() || state.undosRemaining <= 0) {
            soundSynth.playInvalid()
            return
        }

        val snapshot = history.removeLast()
        soundSynth.playBooster()
        _haptics.tryEmit(GameHapticEvent.LightTap)

        val nextUndos = (state.undosRemaining - 1).coerceAtLeast(0)
        // Find single moved flower difference to animate reverse slide smoothly
        val diff = findSingleMoveDiff(state.ropes, snapshot.ropes)
        if (diff != null) {
            val (fromR, toR, flower) = diff
            val fromSlot = state.ropes[fromR].flowers.lastIndex
            val toSlot = snapshot.ropes[toR].flowers.lastIndex
            isAnimatingMove = true
            val tempRopes = state.ropes.toMutableList()
            tempRopes[fromR] = RopeState(tempRopes[fromR].flowers.dropLast(1))
            _uiState.update {
                it.copy(
                    ropes = tempRopes,
                    selectedRopeIndex = null,
                    validTargets = emptySet(),
                    activeHint = null,
                    isStuck = false,
                    flyingFlower = FlyingFlowerAnim(
                        id = animSeq++,
                        flower = flower,
                        fromRope = fromR,
                        fromSlot = fromSlot,
                        toRope = toR,
                        toSlot = toSlot,
                        isUndo = true,
                    ),
                )
            }
            viewModelScope.launch {
                delay(210L)
                _uiState.update {
                    it.copy(
                        ropes = snapshot.ropes,
                        pots = snapshot.pots,
                        moves = snapshot.moves,
                        extraRopeAdded = snapshot.extraRopeAdded,
                        extraRopesRemaining = if (snapshot.extraRopeAdded) 0 else MAX_EXTRA_ROPES,
                        undosRemaining = nextUndos,
                        canUndo = history.isNotEmpty() && nextUndos > 0,
                        flyingFlower = null,
                    )
                }
                isAnimatingMove = false
            }
        } else {
            _uiState.update {
                it.copy(
                    ropes = snapshot.ropes,
                    pots = snapshot.pots,
                    moves = snapshot.moves,
                    extraRopeAdded = snapshot.extraRopeAdded,
                    extraRopesRemaining = if (snapshot.extraRopeAdded) 0 else MAX_EXTRA_ROPES,
                    undosRemaining = nextUndos,
                    canUndo = history.isNotEmpty() && nextUndos > 0,
                    selectedRopeIndex = null,
                    validTargets = emptySet(),
                    activeHint = null,
                    isStuck = false,
                )
            }
        }
    }

    private fun findSingleMoveDiff(
        current: List<RopeState>,
        target: List<RopeState>,
    ): Triple<Int, Int, Flower>? {
        if (current.size != target.size) return null
        var src = -1
        var dst = -1
        for (i in current.indices) {
            val diff = current[i].flowers.size - target[i].flowers.size
            if (diff == 1) {
                if (src != -1) return null
                src = i
            } else if (diff == -1) {
                if (dst != -1) return null
                dst = i
            } else if (diff != 0) {
                return null
            }
        }
        if (src >= 0 && dst >= 0) {
            val fl = current[src].bottomFlower ?: return null
            return Triple(src, dst, fl)
        }
        return null
    }

    fun onAddRopeClicked() {
        val state = _uiState.value
        if (state.isLoading || state.showVictoryModal || isAnimatingMove) return
        if (state.extraRopesRemaining <= 0) {
            soundSynth.playInvalid()
            showToast("Extra rope already used")
            return
        }
        soundSynth.playBooster()
        _haptics.tryEmit(GameHapticEvent.LightTap)

        history.addLast(
            BoardSnapshot(
                ropes = state.ropes,
                pots = state.pots,
                moves = state.moves,
                extraRopeAdded = state.extraRopeAdded,
            )
        )
        _uiState.update {
            it.copy(
                ropes = it.ropes + RopeState(emptyList()),
                extraRopesRemaining = 0,
                extraRopeAdded = true,
                canUndo = it.undosRemaining > 0,
                isStuck = false,
                activeHint = null,
                selectedRopeIndex = null,
                validTargets = emptySet(),
            )
        }
        showToast("Extra rope hung!")
    }

    fun onToggleSound() {
        val next = !_uiState.value.soundEnabled
        soundSynth.isEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundSynth.playBooster()
        viewModelScope.launch {
            preferences.saveSoundEnabled(next)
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
        val wasStreak = state.streak > 0
        _uiState.update { it.copy(showRestartConfirm = false, streak = 0) }
        viewModelScope.launch {
            preferences.resetStreak()
        }
        if (wasStreak) {
            showToast("Restarted · Streak reset")
        }
        if (state.activeTab == GameTab.DAILY) {
            loadLevel(levelNumber = 0, isDaily = true)
        } else {
            loadLevel(levelNumber = state.levelNumber, isDaily = false)
        }
    }

    fun onNextLevelClicked() {
        val state = _uiState.value
        soundSynth.playBooster()
        _haptics.tryEmit(GameHapticEvent.LightTap)
        if (state.activeTab == GameTab.DAILY) {
            _uiState.update { it.copy(activeTab = GameTab.LEVEL, showVictoryModal = false) }
            loadLevel(levelNumber = savedCampaignLevel, isDaily = false)
        } else {
            val next = state.levelNumber + 1
            _uiState.update { it.copy(showVictoryModal = false) }
            loadLevel(levelNumber = next, isDaily = false)
        }
    }

    private fun checkDeadlock() {
        val state = _uiState.value
        val anyMove = hasAnyValidMove(state.ropes)
        val stuck = !anyMove && state.extraRopesRemaining == 0 && state.pots.any { !it.isBloomed }
        _uiState.update { it.copy(isStuck = stuck) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2000L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundSynth.release()
    }
}
