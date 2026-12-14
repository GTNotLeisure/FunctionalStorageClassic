package com.hfstudio.functionalstorage.mixins.late.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.hfstudio.functionalstorage.common.block.base.DrawerBlock;

import codechicken.nei.NEIClientUtils;

@Mixin(value = NEIClientUtils.class, remap = false)
public class MixinNEIClientUtils {

    @ModifyVariable(method = "presenceOverlay", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false)
    private static List<ItemStack> functionalStorage$excludeFilledOrUpgradedDrawers(List<ItemStack> invStacks) {
        if (invStacks == null || invStacks.isEmpty()) {
            return invStacks;
        }
        boolean hasProtected = false;
        for (ItemStack stack : invStacks) {
            if (DrawerBlock.hasContentsOrUpgrades(stack)) {
                hasProtected = true;
                break;
            }
        }
        if (!hasProtected) {
            return invStacks;
        }
        List<ItemStack> filtered = new ArrayList<>(invStacks.size());
        for (ItemStack stack : invStacks) {
            if (!DrawerBlock.hasContentsOrUpgrades(stack)) {
                filtered.add(stack);
            }
        }
        return filtered;
    }
}
