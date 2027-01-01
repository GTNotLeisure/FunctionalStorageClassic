package com.hfstudio.functionalstorage.client.integration;

import java.util.function.Predicate;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.hfstudio.functionalstorage.FunctionalStorage;
import com.hfstudio.functionalstorage.api.storage.BigFluidStack;
import com.hfstudio.functionalstorage.client.gui.GuiStorage;
import com.hfstudio.functionalstorage.client.gui.GuiUpgrade;
import com.hfstudio.functionalstorage.common.container.ContainerDrawer;
import com.hfstudio.functionalstorage.common.interaction.FluidContainerInteraction;
import com.hfstudio.functionalstorage.common.network.GhostFilterMessage;
import com.hfstudio.functionalstorage.common.tile.controller.AdaptiveMatrixTile;

import codechicken.nei.ItemPanels;
import codechicken.nei.NEIClientConfig;
import codechicken.nei.PanelWidget;
import codechicken.nei.SearchField;
import codechicken.nei.api.API;
import codechicken.nei.api.INEIGuiHandler;
import codechicken.nei.api.ItemFilter;
import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.guihook.IContainerObjectHandler;
import codechicken.nei.item.ItemFluidDisplay;
import codechicken.nei.recipe.StackInfo;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Optional.InterfaceList({ @Optional.Interface(iface = "codechicken.nei.api.INEIGuiHandler", modid = "NotEnoughItems"),
    @Optional.Interface(iface = "codechicken.nei.guihook.IContainerObjectHandler", modid = "NotEnoughItems") })
public class NEIGuiIntegration implements INEIGuiHandler, IContainerObjectHandler {

    @Optional.Method(modid = "NotEnoughItems")
    public static void register() {
        NEIGuiIntegration handler = new NEIGuiIntegration();
        API.registerNEIGuiHandler(handler);
        GuiContainerManager.addObjectHandler(handler);
    }

    @Override
    public void guiTick(GuiContainer gui) {}

    @Override
    public void refresh(GuiContainer gui) {}

    @Override
    public void load(GuiContainer gui) {}

    @Override
    @Optional.Method(modid = "NotEnoughItems")
    public ItemStack getStackUnderMouse(GuiContainer gui, int mouseX, int mouseY) {
        if (!(gui instanceof GuiStorage drawer)) return null;
        if (GuiContainerManager.getManager(gui)
            .objectUnderMouse(mouseX, mouseY)) return null;
        Slot slot = drawer.getSlotAt(mouseX, mouseY);
        if (!(slot instanceof ContainerDrawer.StorageSlot)) return null;
        ContainerDrawer menu = (ContainerDrawer) gui.inventorySlots;
        int index = slot.getSlotIndex();
        if (!AdaptiveMatrixTile.TERMINAL_FLUIDS.equals(menu.getTransferResourceKind(index))) return null;
        BigFluidStack stored = menu.getTransferFluidSnapshot(index);
        FluidStack fluid = stored.getTemplate();
        // Fluid slots have no vanilla item stack; expose their synchronized type to NEI.
        return fluid == null ? null : ItemFluidDisplay.createStack(fluid.getFluid(), stored.getAmount());
    }

    @Override
    public boolean objectUnderMouse(GuiContainer gui, int mouseX, int mouseY) {
        return false;
    }

    @Override
    public boolean shouldShowTooltip(GuiContainer gui) {
        return true;
    }

    @Optional.Method(modid = "NotEnoughItems")
    public static Predicate<ItemStack> search(String query) {
        ItemFilter filter = SearchField.searchParser.getFilter(query, true);
        return filter::matches;
    }

    @Override
    public boolean hideItemPanelSlot(GuiContainer gui, int x, int y, int width, int height) {
        return gui instanceof GuiUpgrade upgrade && upgrade.overlapsFilterPanel(x, y, width, height);
    }

    @Override
    public boolean handleDragNDrop(GuiContainer gui, int x, int y, ItemStack stack, int button) {
        // NEI also calls this hook with real cursor stacks; those keep their normal click behavior.
        return isDragging() && markFilter(gui, x, y, stack, button);
    }

    @Optional.Method(modid = "NotEnoughItems")
    public static boolean isDragging() {
        return NEIClientConfig.isEnabled() && !NEIClientConfig.isHidden()
            && (ItemPanels.itemPanel.draggedStack != null || ItemPanels.bookmarkPanel.draggedStack != null);
    }

    /** Handles custom controls that do not enter NEI's vanilla container hooks. */
    @Optional.Method(modid = "NotEnoughItems")
    public static boolean dropDraggedStack(GuiContainer gui, int x, int y, int button) {
        if (!isDragging()) return false;
        PanelWidget panel = ItemPanels.itemPanel.draggedStack != null ? ItemPanels.itemPanel : ItemPanels.bookmarkPanel;
        if (!markFilter(gui, x, y, panel.draggedStack, button)) return false;
        panel.draggedStack = null;
        return true;
    }

    @Optional.Method(modid = "NotEnoughItems")
    public static void releaseMouse(GuiContainer gui, int x, int y, int button) {
        GuiContainerManager manager = GuiContainerManager.getManager(gui);
        if (manager != null && !manager.overrideMouseUp(x, y, button)) manager.mouseUp(x, y, button);
    }

    private static boolean markFilter(GuiContainer gui, int x, int y, ItemStack stack, int button) {
        if (stack == null || stack.getItem() == null || (button < 0 || button > 2)) return false;
        int slot = gui instanceof GuiUpgrade upgrade ? upgrade.getFilterSlotAt(x, y)
            : gui instanceof GuiStorage drawer ? drawer.getFilterSlotAt(x, y) : -1;
        if (slot < 0) return false;
        ItemStack template = stack;
        if (gui instanceof GuiStorage drawer && drawer.getTile()
            .getFluidHandler() != null && FluidContainerInteraction.getContainedFluid(stack) == null) {
            // Normalize display stacks such as GregTech's fluid icons on the client.
            FluidStack fluid = StackInfo.getFluid(stack);
            if (fluid == null) return false;
            template = ItemFluidDisplay.createStack(fluid.getFluid(), 1L);
        }
        FunctionalStorage.network.sendToServer(new GhostFilterMessage(gui.inventorySlots.windowId, slot, template));
        stack.stackSize = 0;
        return true;
    }
}
