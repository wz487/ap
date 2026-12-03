package com.example.shadowfighter

class ComboSystem {
    private var chainIndex = 0
    private var chainTimer = 0f

    var displayCombo = 0
        private set
    private var displayTimer = 0f

    fun onAttackPressed(): Int {
        if (chainTimer > 0f) {
            chainIndex = (chainIndex + 1).coerceAtMost(2)
        } else {
            chainIndex = 0
        }
        chainTimer = 0.65f
        return chainIndex
    }

    fun update(dt: Float) {
        if (chainTimer > 0f) chainTimer -= dt
        if (displayTimer > 0f) {
            displayTimer -= dt
            if (displayTimer <= 0f) displayCombo = 0
        }
    }

    fun onHit() {
        displayCombo++
        displayTimer = 1.6f
    }

    fun reset() {
        chainIndex = 0
        chainTimer = 0f
        displayCombo = 0
        displayTimer = 0f
    }
}