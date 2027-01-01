package com.hfstudio.functionalstorage.mixins.late.holoinventory;

import net.dries007.holoInventory.server.ServerEventHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.hfstudio.functionalstorage.common.tile.FluidDrawerTile;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(value = ServerEventHandler.class, remap = false)
public class MixinServerEventHandler {

    // Only the ban command needs to recognize a drawer without an item inventory.
    @WrapOperation(
        method = "event(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/dries007/holoInventory/util/Helper;weWant(Ljava/lang/Object;)Z",
            ordinal = 0),
        require = 0)
    private boolean functionalStorage$allowFluidDrawerBan(Object target, Operation<Boolean> original) {
        return target instanceof FluidDrawerTile || original.call(target);
    }
}
