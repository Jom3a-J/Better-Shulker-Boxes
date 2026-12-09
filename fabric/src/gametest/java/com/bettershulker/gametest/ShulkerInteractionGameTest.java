package com.bettershulker.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.bettershulker.client.BetterShulkerClient;
import com.bettershulker.client.ClientKeybinds;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.bettershulker.gametest.GameTestSupport.assertTrue;
import static com.bettershulker.gametest.GameTestSupport.boxHolding;
import static com.bettershulker.gametest.GameTestSupport.clickInventorySlot;
import static com.bettershulker.gametest.GameTestSupport.closeScreen;
import static com.bettershulker.gametest.GameTestSupport.countInBoxAt;
import static com.bettershulker.gametest.GameTestSupport.givePlayer;
import static com.bettershulker.gametest.GameTestSupport.hoverInventorySlot;
import static com.bettershulker.gametest.GameTestSupport.openInventory;

/**
 * Drives a real client through the container interactions this mod adds.
 *
 * <p>These exist because the interesting code sits behind a screen's input handlers: the tooltip
 * only builds while a container slot is hovered, and an insert only happens when a click lands on
 * one. Nothing reachable from an ordinary unit test gets near them, which is why a refactor of
 * this area could previously only be checked by compiling it and hoping.</p>
 *
 * <p>Assertions are made against the server's copy of the box wherever possible. The client
 * predicts every interaction locally, so asserting on the client would pass even if the packet
 * were never sent or the server refused it.</p>
 */
public class ShulkerInteractionGameTest implements FabricClientGameTest {

    /** Player inventory position holding the box under test, and the one holding loose items. */
    private static final int BOX_SLOT = 0;
    private static final int ITEM_SLOT = 1;
    private static final int UNRELATED_SLOT = 2;

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            singleplayer.getConnection().waitForChunksRender();
            // Survival, on purpose: it opens the survival inventory and takes the server path these
            // cases check. The console is not a player, so the command needs a target; the bare
            // "gamemode creative" that used to be here did nothing. Creative is CreativeInventoryGameTest.
            singleplayer.getServer().runCommand("gamemode survival @a");

            hoveringABoxOpensTheTooltip(context, singleplayer);
            rightClickInsertsTheCarriedStack(context, singleplayer);
            rightClickExtractsBackOut(context, singleplayer);
            leftClickPlacesTheCarriedBox(context, singleplayer);
            leftClickOnAStackSwapsEvenWithJitter(context, singleplayer);
            leftClickOnAStackSwapsWhenDriftingOffTheSlot(context, singleplayer);
            leftDragSweepsStacksIntoTheCarriedBox(context, singleplayer);
            selectionSkipsEmptySlots(context, singleplayer);
            previewKeysKeepTheBoxHovered(context, singleplayer);
            marksDoNotFollowToAnotherBox(context, singleplayer);
            restockPullsFromTheBoxIntoTheHotbar(context, singleplayer);
            depositPushesMatchingItemsIntoTheBox(context, singleplayer);
        }
    }

    // =========================================================================
    //  Tests
    // =========================================================================

    /**
     * The tooltip is what every other interaction is aimed at, so it is checked first: without it
     * the rest of the failures would all be secondary.
     */
    private void hoveringABoxOpensTheTooltip(ClientGameTestContext context, TestSingleplayerContext sp) {
        // Deliberately not an empty box: an empty one suppresses the preview, so hovering it would
        // prove nothing about whether the tooltip works.
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.STONE, 1), 0));
        openInventory(context);
        hoverInventorySlot(context, BOX_SLOT);

        boolean active = context.computeOnClient(client -> BetterShulkerClient.isTooltipActive());
        assertTrue(active, "hovering a Shulker Box should activate the preview tooltip");

        closeScreen(context);
    }

    /** Right-clicking a box while carrying a stack puts that stack inside it. */
    private void rightClickInsertsTheCarriedStack(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, new ItemStack(Items.SHULKER_BOX));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 64));
        openInventory(context);

        // Pick the stone up, then drop it into the box.
        clickInventorySlot(context, ITEM_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);

        int stored = countInBoxAt(sp, BOX_SLOT, Items.STONE);
        assertTrue(stored == 64, "the box should hold 64 stone after the insert, held " + stored);

        closeScreen(context);
    }

    /** And right-clicking it with an empty cursor takes the stack back out. */
    private void rightClickExtractsBackOut(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.DIAMOND, 5), 0));
        givePlayer(sp, ITEM_SLOT, ItemStack.EMPTY);
        openInventory(context);

        hoverInventorySlot(context, BOX_SLOT);
        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);

        int left = countInBoxAt(sp, BOX_SLOT, Items.DIAMOND);
        assertTrue(left == 0, "the diamonds should have left the box, " + left + " remained");

        closeScreen(context);
    }

    /**
     * Left-clicking an empty slot while carrying a box puts the box down, contents and all. Under
     * 26.3's SDL numbering left is button 1, which the click replay once handed straight to vanilla
     * as a right-click, so the box stayed on the cursor and its first stack fell out instead.
     */
    private void leftClickPlacesTheCarriedBox(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.DIAMOND, 5), 0));
        givePlayer(sp, ITEM_SLOT, ItemStack.EMPTY);
        openInventory(context);

        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        clickInventorySlot(context, ITEM_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);

        int boxes = GameTestSupport.countInInventorySlot(sp, ITEM_SLOT, Items.SHULKER_BOX);
        int kept = countInBoxAt(sp, ITEM_SLOT, Items.DIAMOND);
        assertTrue(boxes == 1, "the box should have been put down in the empty slot, found " + boxes);
        assertTrue(kept == 5, "the box should still hold all 5 diamonds, held " + kept);

        closeScreen(context);
        GameTestSupport.clearCursor(sp);
    }

    /**
     * Left-clicking a stack while carrying a box swaps them, as in vanilla, even when the pointer
     * drifts a pixel during the click. That drift reads as a drag, and a left drag sweeps stacks
     * into the box, so the clicked stack used to vanish inside it.
     */
    private void leftClickOnAStackSwapsEvenWithJitter(ClientGameTestContext context,
                                                      TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, new ItemStack(Items.SHULKER_BOX));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 64));
        openInventory(context);

        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        GameTestSupport.clickInventorySlotWithJitter(context, ITEM_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);

        assertBoxSwappedWithTheStone(sp);

        // Cleared before closing, so the stone is not put back into the inventory for later tests.
        GameTestSupport.clearCursor(sp);
        closeScreen(context);
    }

    /**
     * The same click, drifting off the slot's edge into empty space instead of staying on it.
     * Reaching no slot is not reaching another one, so it is still a click on the first.
     */
    private void leftClickOnAStackSwapsWhenDriftingOffTheSlot(ClientGameTestContext context,
                                                             TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, new ItemStack(Items.SHULKER_BOX));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 64));
        openInventory(context);

        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        GameTestSupport.clickHotbarSlotDriftingIntoTheGap(context, ITEM_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);

        assertBoxSwappedWithTheStone(sp);

        GameTestSupport.clearCursor(sp);
        closeScreen(context);
    }

    /** After a box on the cursor is left-clicked onto 64 stone at {@link #ITEM_SLOT}. */
    private void assertBoxSwappedWithTheStone(TestSingleplayerContext sp) {
        // Read first: if the click was taken as a drag, the stone is in the box still on the cursor.
        int swallowed = GameTestSupport.countInCarriedBox(sp, Items.STONE);
        assertTrue(swallowed == 0, "the clicked stone was swept into the carried box, which held " + swallowed);

        int boxes = GameTestSupport.countInInventorySlot(sp, ITEM_SLOT, Items.SHULKER_BOX);
        int stored = countInBoxAt(sp, ITEM_SLOT, Items.STONE);
        int carriedStone = GameTestSupport.countOnCursor(sp, Items.STONE);
        assertTrue(boxes == 1, "the box should have swapped into the clicked slot, found " + boxes);
        assertTrue(stored == 0, "the clicked stone should not be inside the box, held " + stored);
        assertTrue(carriedStone == 64, "the stone should be on the cursor after the swap, held " + carriedStone);
    }

    /**
     * A real left drag with a box on the cursor still sweeps every stack it crosses into the box,
     * the one it started on included. Only movement that never leaves the first slot is a click.
     */
    private void leftDragSweepsStacksIntoTheCarriedBox(ClientGameTestContext context,
                                                       TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, new ItemStack(Items.SHULKER_BOX));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 10));
        givePlayer(sp, UNRELATED_SLOT, new ItemStack(Items.STONE, 20));
        openInventory(context);

        clickInventorySlot(context, BOX_SLOT, InputConstants.MOUSE_BUTTON_LEFT);
        GameTestSupport.dragBetweenInventorySlots(context, ITEM_SLOT, UNRELATED_SLOT,
                InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);

        int stored = GameTestSupport.countInCarriedBox(sp, Items.STONE);
        int leftBehind = GameTestSupport.countInInventorySlot(sp, ITEM_SLOT, Items.STONE)
                + GameTestSupport.countInInventorySlot(sp, UNRELATED_SLOT, Items.STONE);
        assertTrue(stored == 30, "the drag should have swept both stacks into the box, it held " + stored);
        assertTrue(leftBehind == 0, "no stone should be left in the dragged slots, found " + leftBehind);

        GameTestSupport.clearCursor(sp);
        closeScreen(context);
    }

    /**
     * The selection square only ever names an extraction target, so it steps past empty slots.
     * With one item in slot 13, any number of steps has to land back on 13.
     */
    private void selectionSkipsEmptySlots(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.EMERALD, 1), 13));
        openInventory(context);
        hoverInventorySlot(context, BOX_SLOT);

        context.getInput().scroll(-1.0);
        context.waitTicks(2);
        context.getInput().scroll(-1.0);
        context.waitTicks(2);

        int selected = context.computeOnClient(client -> BetterShulkerClient.getSelectedSlotIndex());
        assertTrue(selected == 13,
                "the square should rest on the only occupied slot, sat on " + selected);

        closeScreen(context);
    }

    /**
     * Since 26.4 an arrow or Space press counts as keyboard navigation, and while it does the
     * mouse is over no slot at all. The preview's own keys steer the box under the mouse, so
     * pressing them must not lose that box or close its preview.
     */
    private void previewKeysKeepTheBoxHovered(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, GameTestSupport.boxHoldingInOrder(
                new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.EMERALD, 1)));
        openInventory(context);
        hoverInventorySlot(context, BOX_SLOT);
        context.waitTicks(2);

        int before = context.computeOnClient(client -> BetterShulkerClient.getSelectedSlotIndex());
        context.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RIGHT));
        context.waitTicks(2);
        int after = context.computeOnClient(client -> BetterShulkerClient.getSelectedSlotIndex());
        assertTrue(after != before, "the right arrow should move the square off slot " + before);
        assertTrue(context.computeOnClient(client -> BetterShulkerClient.isTooltipActive()),
                "the preview should stay open after an arrow key");

        context.getInput().pressKey(ClientKeybinds.getSelectSlotKey());
        context.waitTicks(2);
        assertTrue(context.computeOnClient(client -> BetterShulkerClient.isTooltipActive()),
                "the preview should stay open after the select key");

        closeScreen(context);
    }

    /**
     * Marks belong to the box they were made in. Carrying them to another one used to extract
     * whatever happened to sit at those indices there.
     */
    private void marksDoNotFollowToAnotherBox(ClientGameTestContext context, TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.DIAMOND, 3), 0));
        givePlayer(sp, ITEM_SLOT, boxHolding(new ItemStack(Items.GOLD_INGOT, 7), 0));
        openInventory(context);

        // Mark slot 0 of the first box, then move to the second and ask for an extraction.
        hoverInventorySlot(context, BOX_SLOT);
        context.getInput().pressKey(ClientKeybinds.getSelectSlotKey());
        context.waitTicks(2);

        // Proven before it is relied on: without this, a select key that never registered would
        // leave nothing marked, the extraction would do nothing, and the assertion below would
        // pass for the wrong reason.
        int marked = context.computeOnClient(c -> BetterShulkerClient.getSelectedSlotsSet().size());
        assertTrue(marked == 1, "one slot should be marked in the first box, set held " + marked);

        hoverInventorySlot(context, ITEM_SLOT);
        context.waitTicks(2);
        int afterSwitch = context.computeOnClient(c -> BetterShulkerClient.getSelectedSlotsSet().size());
        assertTrue(afterSwitch == 0, "moving to another box should clear the marks, set held " + afterSwitch);

        context.getInput().pressKey(ClientKeybinds.getExtractKey());
        context.waitTicks(5);

        int goldLeft = countInBoxAt(sp, ITEM_SLOT, Items.GOLD_INGOT);
        assertTrue(goldLeft == 7,
                "the second box should be untouched by the first box's marks, held " + goldLeft);

        closeScreen(context);
    }

    /**
     * Restock tops up the hotbar from the box. It only fills the hotbar - the slot limit it
     * passes is 9 - so a partial stack there is what it looks for.
     */
    private void restockPullsFromTheBoxIntoTheHotbar(ClientGameTestContext context,
                                                     TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.STONE, 40), 0));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 10));
        openInventory(context);
        hoverInventorySlot(context, BOX_SLOT);
        context.waitTicks(3);

        context.getInput().pressKey(ClientKeybinds.getRestockKey());
        context.waitTicks(8);

        int inHotbar = GameTestSupport.countInInventorySlot(sp, ITEM_SLOT, Items.STONE);
        int leftInBox = countInBoxAt(sp, BOX_SLOT, Items.STONE);
        assertTrue(inHotbar == 50, "the hotbar stack should have grown to 50, held " + inHotbar);
        assertTrue(leftInBox == 0, "the box should have given up all 40, kept " + leftInBox);

        closeScreen(context);
    }

    /**
     * Deposit is the other direction, and is choosy: it moves only items the box already holds,
     * so an unrelated stack in the inventory has to stay where it is.
     */
    private void depositPushesMatchingItemsIntoTheBox(ClientGameTestContext context,
                                                      TestSingleplayerContext sp) {
        givePlayer(sp, BOX_SLOT, boxHolding(new ItemStack(Items.STONE, 1), 0));
        givePlayer(sp, ITEM_SLOT, new ItemStack(Items.STONE, 30));
        givePlayer(sp, UNRELATED_SLOT, new ItemStack(Items.GOLD_INGOT, 5));
        openInventory(context);
        hoverInventorySlot(context, BOX_SLOT);
        context.waitTicks(3);

        context.getInput().holdShift();
        context.getInput().pressKey(ClientKeybinds.getRestockKey());
        context.getInput().releaseShift();
        context.waitTicks(8);

        int inBox = countInBoxAt(sp, BOX_SLOT, Items.STONE);
        int leftLoose = GameTestSupport.countInInventorySlot(sp, ITEM_SLOT, Items.STONE);
        int gold = GameTestSupport.countInInventorySlot(sp, UNRELATED_SLOT, Items.GOLD_INGOT);
        assertTrue(inBox == 31, "the box should hold its 1 stone plus the 30 deposited, held " + inBox);
        assertTrue(leftLoose == 0, "the loose stone should have gone, " + leftLoose + " remained");
        assertTrue(gold == 5, "gold is not in the box, so it should not be deposited, moved to " + gold);

        closeScreen(context);
    }
}
