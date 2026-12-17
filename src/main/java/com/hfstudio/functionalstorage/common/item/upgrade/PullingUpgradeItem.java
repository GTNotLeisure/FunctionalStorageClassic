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

/** Pulls configured resources from the adjacent or bound wireless endpoint. */
@Getter
public class PullingUpgradeItem extends AutomationUpgradeItem {

    private final boolean wireless;

    public PullingUpgradeItem(boolean wireless) {
        super(
            wireless ? "wireless_pulling_upgrade" : "pulling_upgrade",
            () -> FunctionalStorageConfig.UPGRADES.upgradeTick);
        this.wireless = wireless;
    }

    @Nonnull
    @Override
    public TransferDirection getTransferDirection() {
        return TransferDirection.PULL;
    }

    @Override
    public void work(@Nonnull ControllableDrawerTile tile, @Nonnull ItemStack stack, int slot) {
        World world = tile.getWorldObj();
        if (world == null || world.isRemote) {
            return;
        }
        TileEntity source = resolveTransferTarget(tile, stack);
        if (source == null || source == tile) {
            return;
        }
        ForgeDirection access = transferAccessSide(tile, stack);
        if (tile.getItemHandler() != null) {
            TransferUtil.pullItems(
                UpgradeSettings.itemStorage(tile.getItemHandler(), stack),
                source,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePullItems));
        }
        if (tile.getFluidHandler() != null) {
            TransferUtil.pullFluid(
                UpgradeSettings.fluidStorage(tile.getFluidHandler(), stack),
                source,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePullFluid));
        }
        if (tile.getAspectHandler() != null) {
            EssentiaTransfer.pull(
                UpgradeSettings.aspectStorage(tile.getAspectHandler(), stack),
                source,
                access,
                scaleAmount(stack, FunctionalStorageConfig.UPGRADES.upgradePullAspect));
        }
    }
}
