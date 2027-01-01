package com.hfstudio.functionalstorage.common.integration.waila;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.hfstudio.functionalstorage.api.storage.BigAspectStack;
import com.hfstudio.functionalstorage.api.storage.BigFluidStack;
import com.hfstudio.functionalstorage.api.storage.BigItemStack;
import com.hfstudio.functionalstorage.api.storage.IStorageHandler;
import com.hfstudio.functionalstorage.api.storage.StorageResourceView;
import com.hfstudio.functionalstorage.api.storage.StorageSnapshot;
import com.hfstudio.functionalstorage.common.block.base.DrawerBlock;
import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;
import com.hfstudio.functionalstorage.common.tile.controller.AdaptiveMatrixTile;
import com.hfstudio.functionalstorage.util.ItemUtil;

import cpw.mods.fml.common.Optional;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import thaumcraft.api.aspects.Aspect;

/** Reports drawer contents, capacity, and lock state through Waila. */
@Optional.Interface(iface = "mcp.mobius.waila.api.IWailaDataProvider", modid = "Waila", striprefs = true)
public class DrawerWailaProvider implements IWailaDataProvider {

    private static final int PREVIEW_LIMIT = 8;

    @Optional.Method(modid = "Waila")
    public static void register(IWailaRegistrar registrar) {
        DrawerWailaProvider provider = new DrawerWailaProvider();
        registrar.registerBodyProvider(provider, DrawerBlock.class);
        registrar.registerNBTProvider(provider, DrawerBlock.class);
    }

    @Override
    @Optional.Method(modid = "Waila")
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    @Optional.Method(modid = "Waila")
    public List<String> getWailaHead(ItemStack itemStack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tooltip;
    }

    @Override
    @Optional.Method(modid = "Waila")
    public List<String> getWailaBody(ItemStack itemStack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        NBTTagCompound tag = accessor.getNBTData();
        if (tag == null) {
            return tooltip;
        }
        if (tag.hasKey("AdaptivePowered")) {
            tooltip.add(
                StatCollector.translateToLocal(
                    tag.getBoolean("AdaptivePowered") ? "functionalstorage.gui.adaptive.online"
                        : "functionalstorage.gui.adaptive.offline"));
            if (tag.getBoolean("AdaptiveUsesRf")) tooltip.add(
                StatCollector.translateToLocalFormatted(
                    "functionalstorage.gui.adaptive.energy",
                    NumberFormatUtil.formatNumberCompact(tag.getInteger("AdaptiveEnergy")),
                    NumberFormatUtil.formatNumberCompact(tag.getInteger("AdaptiveMaxEnergy")),
                    NumberFormatUtil.formatNumberCompact(tag.getInteger("AdaptiveCost"))));
        }
        int slots = tag.getInteger("Slots");
        for (int index = 0; index < slots; index++) {
            String name = localizedName(tag, index);
            if (name.isEmpty()) {
                continue;
            }
            long amount = tag.getLong("Amount" + index);
            long capacity = tag.getLong("Capacity" + index);
            tooltip.add(
                name + ": "
                    + NumberFormatUtil.formatNumberCompact(amount)
                    + " / "
                    + NumberFormatUtil.formatNumberCompact(capacity));
        }
        int hidden = tag.getInteger("Hidden");
        if (hidden > 0) {
            tooltip.add(StatCollector.translateToLocalFormatted("functionalstorage.waila.more", hidden));
        }
        if (tag.getBoolean("Locked")) {
            String lockKey = tag.getBoolean("AllowAutomationIntoEmptyLockedSlots")
                ? "functionalstorage.drawer.locked.automation_allowed"
                : "functionalstorage.drawer.locked.automation_blocked";
            tooltip.add(StatCollector.translateToLocal(lockKey));
        }
        int upgrades = tag.getInteger("Upgrades");
        if (upgrades > 0) {
            tooltip.add(
                StatCollector
                    .translateToLocalFormatted("functionalstorage.drawer.upgrades", Integer.toString(upgrades)));
        }
        return tooltip;
    }

    @Optional.Method(modid = "Waila")
    private String localizedName(NBTTagCompound tag, int index) {
        NBTTagCompound item = tag.getCompoundTag("Item" + index);
        if (!item.hasNoTags()) {
            ItemStack stack = ItemUtil.readStack(item);
            return stack == null ? "" : stack.getDisplayName();
        }
        NBTTagCompound fluid = tag.getCompoundTag("Fluid" + index);
        if (!fluid.hasNoTags()) {
            FluidStack stack = FluidStack.loadFluidStackFromNBT(fluid);
            return stack == null ? "" : stack.getLocalizedName();
        }
        String aspectKey = tag.getString("Aspect" + index);
        if (!aspectKey.isEmpty()) {
            return localizedAspectName(aspectKey);
        }
        return "";
    }

    @Optional.Method(modid = "Thaumcraft")
    private String localizedAspectName(String key) {
        Aspect aspect = Aspect.getAspect(key);
        return aspect == null ? "" : aspect.getLocalizedDescription();
    }

    @Override
    @Optional.Method(modid = "Waila")
    public List<String> getWailaTail(ItemStack itemStack, List<String> tooltip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        return tooltip;
    }

    @Override
    @Optional.Method(modid = "Waila")
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x,
        int y, int z) {
        if (!(tile instanceof ControllableDrawerTile drawer)) {
            return tag;
        }
        tag.setBoolean("Locked", drawer.isLocked());
        tag.setBoolean("AllowAutomationIntoEmptyLockedSlots", drawer.allowsAutomationIntoEmptyLockedSlots());
        int upgrades = 0;
        for (int slot = 0; slot < drawer.getStorageUpgradeSlots(); slot++) {
            if (drawer.getStorageUpgrade(slot) != null) {
                upgrades++;
            }
        }
        for (int slot = 0; slot < drawer.getUtilityUpgradeSlots(); slot++) {
            if (drawer.getUtilityUpgrade(slot) != null) {
                upgrades++;
            }
        }
        tag.setInteger("Upgrades", upgrades);

        int count;
        if (drawer instanceof AdaptiveMatrixTile matrix) {
            tag.setBoolean("AdaptivePowered", matrix.isPowered());
            tag.setBoolean("AdaptiveUsesRf", AdaptiveMatrixTile.usesRf());
            tag.setInteger("AdaptiveEnergy", matrix.getEnergyStored());
            tag.setInteger("AdaptiveMaxEnergy", matrix.getMaxEnergyStored());
            tag.setInteger("AdaptiveCost", matrix.getEnergyCostPerTick());
            count = writeAggregate(tag, matrix.getItemHandler(), 0);
            count = writeAggregate(tag, matrix.getFluidHandler(), count);
            count = writeAggregate(tag, matrix.getAspectHandler(), count);
        } else {
            count = writeSlots(tag, drawer.getActiveStorage());
        }
        tag.setInteger("Slots", Math.min(count, PREVIEW_LIMIT));
        tag.setInteger("Hidden", Math.max(0, count - PREVIEW_LIMIT));
        return tag;
    }

    private int writeSlots(NBTTagCompound tag, IStorageHandler<?, ?> handler) {
        if (handler == null) return 0;
        int count = 0;
        int slots = handler.getStorageCount();
        for (int slot = 0; slot < slots; slot++) {
            StorageSnapshot<?, ?> snapshot = handler.getSnapshot(slot);
            if (!snapshot.hasTemplate()) continue;
            if (count < PREVIEW_LIMIT) writeEntry(tag, count, snapshot, handler.getCapacity(slot));
            count++;
        }
        return count;
    }

    private int writeAggregate(NBTTagCompound tag, IStorageHandler<?, ?> handler, int offset) {
        if (handler == null) return offset;
        var views = StorageResourceView.aggregate(handler);
        for (int index = 0; index < views.size() && offset + index < PREVIEW_LIMIT; index++) {
            var view = views.get(index);
            writeEntry(tag, offset + index, view.getSnapshot(), view.getCapacity());
        }
        return offset + views.size();
    }

    private void writeEntry(NBTTagCompound tag, int index, StorageSnapshot<?, ?> snapshot, long capacity) {
        if (snapshot instanceof BigItemStack item) {
            tag.setTag(
                "Item" + index,
                item.getTemplate()
                    .writeToNBT(new NBTTagCompound()));
        } else if (snapshot instanceof BigFluidStack fluid) {
            tag.setTag(
                "Fluid" + index,
                fluid.getTemplate()
                    .writeToNBT(new NBTTagCompound()));
        } else if (snapshot instanceof BigAspectStack aspect) {
            tag.setString(
                "Aspect" + index,
                aspect.getKey()
                    .getTag());
        }
        tag.setLong("Amount" + index, snapshot.getAmount());
        tag.setLong("Capacity" + index, capacity);
    }
}
