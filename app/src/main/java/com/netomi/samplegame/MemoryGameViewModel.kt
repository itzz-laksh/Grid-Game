package com.netomi.samplegame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MemoryGameViewModel : ViewModel() {

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    companion object {
        private const val CARD_PAIRS = 8
        private const val MISMATCH_DELAY = 500L
    }

    init {
        initializeGame()
    }

    fun initializeGame() {
        val cardValues = List(CARD_PAIRS) { it + 1 }
        val pairedCards = cardValues + cardValues
        val shuffledCards = pairedCards.shuffled().mapIndexed { index, value ->
            Card(id = index, value = value)
        }
        _gameState.value = GameState(cards = shuffledCards)
    }

    fun onCardClick(cardId: Int) {
        val currentState = _gameState.value

        // Ignore click
        if (!currentState.canFlipCard) return

        val clickedCard = currentState.cards.find { it.id == cardId } ?: return

        // Ignore click
        if (clickedCard.isFlipped || clickedCard.isMatched) return

        val flippedUnmatchedCards = currentState.cards.filter { it.isFlipped && !it.isMatched }

        when (flippedUnmatchedCards.size) {
            0 -> {
                // No cards flipped
                flipCard(cardId)
            }
            1 -> {
                // One card already flipped
                flipCard(cardId)

                val firstCard = flippedUnmatchedCards[0]
                val secondCard = currentState.cards.find { it.id == cardId }!!

                // Increment move count
                _gameState.value = _gameState.value.copy(
                    moves = currentState.moves + 1
                )

                if (firstCard.value == secondCard.value) {
                    // Cards match
                    matchCards(firstCard.id, secondCard.id)
                } else {
                    // Cards don't match
                    viewModelScope.launch {

                        _gameState.value = _gameState.value.copy(canFlipCard = false)

                        delay(MISMATCH_DELAY)

                        unflipCards(firstCard.id, secondCard.id)

                        _gameState.value = _gameState.value.copy(canFlipCard = true)
                    }
                }
            }
            else -> {
                return
            }
        }
    }

    private fun flipCard(cardId: Int) {
        _gameState.value = _gameState.value.copy(
            cards = _gameState.value.cards.map { card ->
                if (card.id == cardId) {
                    card.copy(isFlipped = true)
                } else {
                    card
                }
            }
        )
    }

    private fun matchCards(firstCardId: Int, secondCardId: Int) {
        _gameState.value = _gameState.value.copy(
            cards = _gameState.value.cards.map { card ->
                if (card.id == firstCardId || card.id == secondCardId) {
                    card.copy(isMatched = true)
                } else {
                    card
                }
            }
        )
        checkGameCompletion()
    }

    private fun unflipCards(firstCardId: Int, secondCardId: Int) {
        _gameState.value = _gameState.value.copy(
            cards = _gameState.value.cards.map { card ->
                if (card.id == firstCardId || card.id == secondCardId) {
                    card.copy(isFlipped = false)
                } else {
                    card
                }
            }
        )
    }

    private fun checkGameCompletion() {
        val allMatched = _gameState.value.cards.all { it.isMatched }
        if (allMatched) {
            _gameState.value = _gameState.value.copy(isGameComplete = true)
        }
    }

    fun resetGame() {
        initializeGame()
        _gameState.value = _gameState.value.copy(
            moves = 0,
            isGameComplete = false,
            canFlipCard = true
        )
    }
}