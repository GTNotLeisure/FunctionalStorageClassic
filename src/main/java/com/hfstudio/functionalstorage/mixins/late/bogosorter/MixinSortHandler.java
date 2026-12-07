package com.hfstudio.functionalstorage.mixins.late.bogosorter;

import java.util.List;

import net.minecraft.inventory.IInventory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cleanroommc.bogosorter.common.sort.SortHandler;
import com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor;
import com.hfstudio.functionalstorage.common.inventory.adapter.DrawerItemInventory;
import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;

@Mixin(value = SortHandler.class, remap = false)
public class MixinSortHandler {

    @Inject(method = "getSortableSlots", at = @At("RETURN"), require = 1)
    private void functionalStorage$excludeDrawerSlots(CallbackInfoReturnable<List<SlotAccessor>> callback) {
        // Drawer input and output slots share storage and cannot be rearranged independently.
        callback.getReturnValue()
            .removeIf(slot -> {
                IInventory inventory = slot.getInventory();
                return inventory instanceof ControllableDrawerTile || inventory instanceof DrawerItemInventory;
            });
    }
}
