package com.hfstudio.functionalstorage;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.hfstudio.functionalstorage.common.block.DrawerFaceLayout;
import com.hfstudio.functionalstorage.common.block.base.DrawerBlock;
import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;
import com.hfstudio.functionalstorage.support.StorageFixtures;
import com.hfstudio.functionalstorage.support.VanillaBootstrap;

public class DrawerCraftingProtectionTest {

    private static DrawerBlock testDrawerBlock;
    private static ItemBlock testDrawerItem;

    @BeforeAll
    static void installVanillaState() {
        VanillaBootstrap.install();
        testDrawerBlock = new DrawerBlock(DrawerFaceLayout.X_1, "test_drawer") {

            @Override
            public Class<? extends ControllableDrawerTile> getTileEntityClass() {
                return ControllableDrawerTile.class;
            }

            @Override
            public TileEntity createNewTileEntity(World world, int metadata) {
                return null;
            }

            @Override
            public List<String> getVariantNames() {
                return Collections.emptyList();
            }
        };
        testDrawerItem = new ItemBlock(testDrawerBlock);
    }

    @Test
    @DisplayName("hasContentsOrUpgrades detects stored items and upgrades on drawer stacks")
    void detectsContentsAndUpgrades() {
        ItemStack empty = new ItemStack(testDrawerItem, 1, 0);
        assertFalse(DrawerBlock.hasContentsOrUpgrades(empty));

        ItemStack withContents = withTileData(empty.copy(), tile -> {
            NBTTagCompound items = new NBTTagCompound();
            NBTTagList entries = new NBTTagList();
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Amount", 64L);
            entries.appendTag(entry);
            items.setTag("Entries", entries);
            tile.setTag("Items", items);
        });
        assertTrue(DrawerBlock.hasContentsOrUpgrades(withContents));

        ItemStack withStorageUpgrade = withTileData(empty.copy(), tile -> {
            NBTTagList upgrades = new NBTTagList();
            upgrades.appendTag(new NBTTagCompound());
            tile.setTag("StorageUpgrades", upgrades);
        });
        assertTrue(DrawerBlock.hasContentsOrUpgrades(withStorageUpgrade));

        ItemStack withUtilityUpgrade = withTileData(empty.copy(), tile -> {
            NBTTagList upgrades = new NBTTagList();
            upgrades.appendTag(new NBTTagCompound());
            tile.setTag("UtilityUpgrades", upgrades);
        });
        assertTrue(DrawerBlock.hasContentsOrUpgrades(withUtilityUpgrade));

        ItemStack lockedOnly = withTileData(empty.copy(), tile -> tile.setBoolean("Locked", true));
        assertFalse(DrawerBlock.hasContentsOrUpgrades(lockedOnly));

        Item plainItem = StorageFixtures.newItem();
        ItemStack nonDrawer = withTileData(new ItemStack(plainItem, 1, 0), tile -> tile.setBoolean("Locked", true));
        assertFalse(DrawerBlock.hasContentsOrUpgrades(nonDrawer));
    }

    private static ItemStack withTileData(ItemStack stack, Consumer<NBTTagCompound> writer) {
        NBTTagCompound tile = new NBTTagCompound();
        writer.accept(tile);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("TileData", tile);
        stack.setTagCompound(root);
        return stack;
    }
}
