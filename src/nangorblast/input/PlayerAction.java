package nangorblast.input;

/**
 * Aksi hasil terjemahan tombol oleh InputHandler.
 */
public enum PlayerAction {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    PLACE_BOMB,
    SELECT_NORMAL,
    SELECT_PUMPED,
    SELECT_REMOTE,
    DETONATE,
    PAUSE,
    // Tombol M: menyalakan atau mematikan suara (BXX). Ditangani GameController dan GameEngine, tidak diteruskan ke Game.
    TOGGLE_MUTE,
    // Tombol angka di menu utama, menu pause, dan layar WIN/LOSE. Artinya bergantung pada layar yang sedang tampil (F09).
    MENU_0,
    MENU_1,
    MENU_2,
    MENU_3,
    MENU_4,
    NONE
}
