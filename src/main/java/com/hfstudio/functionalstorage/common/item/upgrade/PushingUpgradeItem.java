package com.hfstudio.functionalstorage.common.item.upgrade;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.hfstudio.functionalstorage.common.integration.thaumcraft.EssentiaTransfer;
import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;
import com.hfstudio.functionalstorage.config.FunctionalStorageConfig;
import com.hfstudio.functionalstorage.util.TransferUtil;

import lombok.Getter;

/** Pushes configured resources to the adjacent or bound wireless endpoint. */
@Getter
public class PushingUpgradeItem extends AutomationUpgradeItem {

    private final boolean wireless;

    public PushingUpgradeItem(boolean wireless) {
        super(
            wireless ? "wireless_pushing_upgrade" : "pushing_upgrade",
            () -> FunctionalStorageConfig.UPGRADES.upgradeTick);
        this.wireless = wireless;
    }

    @Nonnull
    @Override
    public TransferDirection getTransferDirection() {
        return TransferDirection.PUSH;
    }

    @Override
    public void work(@Nonnull ControllableDrawerTile tile, @Nonnull ItemStack stack, int slot) {
        World world = tile.getWorldObj();
        if (world == null || world.isRemote) {
            return;
        }
        TileEntity target = resolveTransferTarget(tile, stack);
        if (target == null || target == tile) {
            return;
        }
        ForgeDirection access = transferAccessSide(tile, stack);
        if (tile.getItemHandler() != null) {
            TransferUtil.pushItems(
                UpgradeSettings.itemStorage(tile.getItemHandler(), stack),
                target,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePushItems));
        }
        if (tile.getFluidHandler() != null) {
            TransferUtil.pushFluid(
                UpgradeSettings.fluidStorage(tile.getFluidHandler(), stack),
                target,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePushFluid));
        }
        if (tile.getAspectHandler() != null) {
            EssentiaTransfer.push(
                UpgradeSettings.aspectStorage(tile.getAspectHandler(), stack),
                target,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePushAspect));
        }
    }
}
