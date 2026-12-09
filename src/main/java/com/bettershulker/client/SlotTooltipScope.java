package com.bettershulker.client;

/**
 * Whether a container slot is building its tooltip right now.
 *
 * <p>Since 26.4 a slot asks the shared {@code Screen.getTooltipFromItem} for its lines, as the
 * recipe book and item-list mods do. Only a slot's tooltip makes way for the preview, so the trim
 * checks this first.</p>
 */
public final class SlotTooltipScope {

    private static boolean building = false;

    private SlotTooltipScope() {
    }

    public static boolean isBuilding() {
        return building;
    }

    public static void setBuilding(boolean value) {
        building = value;
    }
}
