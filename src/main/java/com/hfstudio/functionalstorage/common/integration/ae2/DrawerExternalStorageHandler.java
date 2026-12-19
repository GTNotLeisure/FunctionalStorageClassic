package com.hfstudio.functionalstorage.common.integration.ae2;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;

import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.IExternalStorageHandler;
import appeng.api.storage.IMEInventory;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEStackType;
import cpw.mods.fml.common.Optional;
import thaumicenergistics.common.storage.AEEssentiaStackType;

/**
 * Lets an AE2 storage bus read and write a drawer without the drawer being an
 * AE2 grid host.
 *
 * <p>
 * Item and essentia monitors are shared through {@link DrawerBridgeCache}.
 * Fluid monitors poll the Forge port and keep the side and filter of each bus.
 * </p>
 */
@Optional.Interface(
    iface = "appeng.api.storage.IExternalStorageHandler",
    modid = "appliedenergistics2",
    striprefs = true)
public class DrawerExternalStorageHandler implements IExternalStorageHandler {

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public boolean canHandle(TileEntity te, ForgeDirection d, StorageChannel channel, BaseActionSource mySrc) {
        if (!(te instanceof ControllableDrawerTile drawer)) return false;
        return channel == StorageChannel.ITEMS && drawer.getItemHandler() != null
            || channel == StorageChannel.FLUIDS && drawer instanceof IFluidHandler;
    }

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public IMEInventory getInventory(TileEntity te, ForgeDirection d, StorageChannel channel, BaseActionSource src) {
        if (!canHandle(te, d, channel, src)) {
            return null;
        }
        ControllableDrawerTile drawer = (ControllableDrawerTile) te;
        if (channel == StorageChannel.FLUIDS) {
            return new DrawerMEFluidInventoryHandler((IFluidHandler) drawer, d, drawer::getFluidHandler);
        }
        return DrawerBridgeCache.itemMonitor(drawer);
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public boolean canHandle(TileEntity te, ForgeDirection d, IAEStackType<?> type, BaseActionSource mySrc) {
        if (type == AEEssentiaStackType.ESSENTIA_STACK_TYPE) {
            return te instanceof ControllableDrawerTile drawer && drawer.getAspectHandler() != null;
        }
        return IExternalStorageHandler.super.canHandle(te, d, type, mySrc);
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public IMEInventory getInventory(TileEntity te, ForgeDirection d, IAEStackType<?> type, BaseActionSource src) {
        if (type == AEEssentiaStackType.ESSENTIA_STACK_TYPE) {
            return canHandle(te, d, type, src) ? DrawerBridgeCache.aspectMonitor((ControllableDrawerTile) te) : null;
        }
        return IExternalStorageHandler.super.getInventory(te, d, type, src);
    }

    public static void invalidate(@Nonnull ControllableDrawerTile drawer) {
        DrawerBridgeCache.invalidate(drawer);
    }

    @Nullable
    public static DrawerMEInventoryHandler itemMonitorOf(@Nonnull ControllableDrawerTile drawer) {
        return DrawerBridgeCache.itemMonitorOf(drawer);
    }
}
