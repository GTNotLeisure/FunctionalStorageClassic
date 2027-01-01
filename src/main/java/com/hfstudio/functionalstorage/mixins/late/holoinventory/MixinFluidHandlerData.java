package com.hfstudio.functionalstorage.mixins.late.holoinventory;

import net.dries007.holoInventory.Config;
import net.dries007.holoInventory.util.FluidHandlerData;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.IFluidHandler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;

@Mixin(value = FluidHandlerData.class, remap = false)
public class MixinFluidHandlerData {

    @Inject(method = "encodeFluidTankInfo", at = @At("HEAD"), cancellable = true, require = 0)
    private void functionalStorage$respectFluidBan(IFluidHandler handler, CallbackInfoReturnable<NBTTagList> callback) {
        if (handler instanceof ControllableDrawerTile && Config.bannedTiles.contains(
            handler.getClass()
                .getCanonicalName())) {
            // An empty snapshot also clears tanks already cached on a remote client.
            callback.setReturnValue(new NBTTagList());
        }
    }
}
