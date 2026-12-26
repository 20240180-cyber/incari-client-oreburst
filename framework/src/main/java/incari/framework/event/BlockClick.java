package incari.framework.event;

/** The block position and state under the crosshair when the player left-clicked. */
public record BlockClick(int x, int y, int z, int state) {}
