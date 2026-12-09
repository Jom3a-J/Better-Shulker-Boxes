package com.bettershulker.mixin;

import com.bettershulker.BetterShulkerConfig;
import com.bettershulker.client.SlotTooltipScope;
import com.bettershulker.util.ContainerHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Cuts a container's slot tooltip down to its name, since the preview replaces the vanilla
 * list of contents.
 *
 * <p>Up to 26.3 this hooked the container screen's own getTooltipFromContainerItem. Since 26.4
 * each slot widget asks the shared {@link Screen#getTooltipFromItem}, which the recipe book and
 * item-list mods also use, so the trim only applies while a slot is building its tooltip.</p>
 */
@Mixin(Screen.class)
public abstract class ScreenTooltipLinesMixin {

    @Inject(method = "getTooltipFromItem", at = @At("RETURN"), cancellable = true)
    private static void bettershulker$keepOnlyContainerName(Minecraft minecraft, ItemStack stack,
                                                            CallbackInfoReturnable<List<Component>> ci) {
        if (!BetterShulkerConfig.tooltipEnabled) return;
        if (!SlotTooltipScope.isBuilding()) return;
        if (!ContainerHelper.isContainer(stack)) return;
        List<Component> lines = ci.getReturnValue();
        if (lines.isEmpty()) return;
        // Keep the first vanilla line: it is the container's own name (for example,
        // "Shulker Box"). The custom selected-item label is drawn separately and attached
        // to the preview panel edge, so it does not replace this container name.
        ci.setReturnValue(List.of(lines.getFirst()));
    }
}
