package com.bettershulker.mixin;

import com.bettershulker.BetterShulkerConfig;
import com.bettershulker.client.SlotTooltipScope;
import com.bettershulker.util.ContainerHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks a Shulker Box slot that can take the carried stack: the box hops, and a green plus sits
 * in its corner.
 *
 * <p>Since 26.4 every slot is a {@link SlotWidget} that draws itself, so this hooks the widget
 * rather than the container screen.</p>
 */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin extends AbstractWidget {

    /** One hop of the "drop this in me" bounce, in milliseconds. */
    @Unique
    private static final long BOUNCE_PERIOD_MS = 1500L;

    /** Peak lift of that hop, in GUI pixels. */
    @Unique
    private static final float BOUNCE_HEIGHT = 2.0f;

    @Shadow
    public abstract Slot slot();

    /** Whether the slot being drawn right now can take the carried stack, decided once per draw. */
    @Unique
    private boolean bettershulker$acceptsCarried = false;

    @Unique
    private boolean bettershulker$bouncePushed = false;

    protected SlotWidgetMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Unique
    private static boolean bettershulker$containerAcceptsCarried(Slot slot, ItemStack carried) {
        if (carried.isEmpty()) return false;
        ItemStack slotStack = slot.getItem();
        if (!ContainerHelper.isShulkerBox(slotStack) || !ContainerHelper.canGoInsideShulkerBox(carried)) return false;
        // A box the click would refuse, stacked or locked, must not invite the drop either.
        return ContainerHelper.canAccessContainer(slotStack, Minecraft.getInstance().player)
                && ContainerHelper.canInsertInto(slotStack, carried);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void bettershulker$onExtractHead(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        // Decided once here and reused on the way out. The test reads the box's contents, which
        // costs a copy of all 27 slots, and this runs for every slot on screen every frame; asking
        // twice doubled that for nothing. It also guarantees the pose push and pop agree, since
        // both consult the same recorded answer.
        var player = Minecraft.getInstance().player;
        this.bettershulker$acceptsCarried = BetterShulkerConfig.tooltipEnabled
                && player != null
                && this.slot().isActive()
                && bettershulker$containerAcceptsCarried(this.slot(), player.containerMenu.getCarried());

        if (this.bettershulker$acceptsCarried && BetterShulkerConfig.containerBounceEnabled) {
            // Slow vertical hop. One half-sine per cycle lifts the box and sets it back down,
            // resting at zero between hops; a full sine would drift it up and down forever and
            // read as a hover rather than a bounce.
            long time = System.currentTimeMillis();
            double phase = (time % BOUNCE_PERIOD_MS) * (Math.PI / BOUNCE_PERIOD_MS);
            float bounceY = -(float) Math.sin(phase) * BOUNCE_HEIGHT;

            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0f, bounceY);
            this.bettershulker$bouncePushed = true;
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void bettershulker$onExtractReturn(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.bettershulker$bouncePushed) {
            graphics.pose().popMatrix();
            this.bettershulker$bouncePushed = false;
        }
        if (!this.bettershulker$acceptsCarried) return;

        // Green plus with a white centre and a black shadow, in the item's top-right corner. The
        // item is drawn one pixel inside the widget.
        int px = this.getX() + 1 + 11;
        int py = this.getY() + 1 + 1;

        // Black shadow (offset 1px down-right)
        graphics.fill(px + 2 + 1, py + 1, px + 3 + 1, py + 5 + 1, 0xFF000000);
        graphics.fill(px + 1, py + 2 + 1, px + 5 + 1, py + 3 + 1, 0xFF000000);

        // Green plus core
        graphics.fill(px + 2, py, px + 3, py + 5, 0xFF55FF55);
        graphics.fill(px, py + 2, px + 5, py + 3, 0xFF55FF55);

        // White centre dot
        graphics.fill(px + 2, py + 2, px + 3, py + 3, 0xFFFFFFFF);
    }

    /** Brackets the slot's own tooltip build. See {@link SlotTooltipScope}. */
    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"))
    private void bettershulker$onTooltipHead(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotTooltipScope.setBuilding(true);
    }

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("RETURN"))
    private void bettershulker$onTooltipReturn(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotTooltipScope.setBuilding(false);
    }
}
