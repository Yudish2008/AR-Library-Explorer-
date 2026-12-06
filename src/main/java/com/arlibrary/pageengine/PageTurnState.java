package com.arlibrary.pageengine;

/**
 * Lifecycle states of the 3D page-turning animation state machine.
 */
public enum PageTurnState {
    IDLE,
    GRABBING,
    LIFTING,
    BENDING,
    CURLING,
    ROTATING,
    SETTLING,
    COMPLETED
}
