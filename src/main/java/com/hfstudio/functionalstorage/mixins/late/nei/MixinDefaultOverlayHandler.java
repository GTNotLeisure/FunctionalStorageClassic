package com.hfstudio.functionalstorage.mixins.late.nei;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.hfstudio.functionalstorage.common.block.base.DrawerBlock;

import codechicken.nei.recipe.DefaultOverlayHandler;

@Mixin(value = DefaultOverlayHandler.class, remap = false)
public class MixinDefaultOverlayHandler {

    @Inject(method = "canStack", at = @At("HEAD"), cancellable = true, remap = false)
    private void functionalStorage$rejectFilledOrUpgradedDrawer(ItemStack dst, ItemStack src,
        CallbackInfoReturnable<Boolean> cir) {
        if (dst != null && src != null
            && (DrawerBlock.hasContentsOrUpgrades(dst) || DrawerBlock.hasContentsOrUpgrades(src))) {
            cir.setReturnValue(false);
        }
    }
}
