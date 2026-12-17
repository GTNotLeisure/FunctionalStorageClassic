package com.hfstudio.functionalstorage.client.render;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import com.hfstudio.functionalstorage.common.item.LinkingToolItem;
import com.hfstudio.functionalstorage.common.item.upgrade.AutomationUpgradeItem;
import com.hfstudio.functionalstorage.common.item.upgrade.AutomationUpgradeItem.TransferDirection;
import com.hfstudio.functionalstorage.common.tile.base.ControllableDrawerTile;
import com.hfstudio.functionalstorage.config.FunctionalStorageConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class WirelessLinkOverlay {

    private static final int REFRESH_TICKS = 5;
    private static final int CYCLE_TICKS = 36;
    private static final double TAIL_DELAY = 0.15;
    private static final float LINK_WIDTH = 4F;
    private static final float PULSE_WIDTH = 6F;
    private static final int PUSH_COLOR = 0xFF9A32;
    private static final int PULL_COLOR = 0x24E5FF;

    private final List<Link> links = new ArrayList<>();
    private int linkCount;
    private long lastRefresh = -REFRESH_TICKS;
    private int lastRange;

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) clear();
    }

    private void clear() {
        links.clear();
        linkCount = 0;
        lastRefresh = -REFRESH_TICKS;
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || minecraft.thePlayer == null) return;
        ItemStack held = minecraft.thePlayer.getHeldItem();
        if (!FunctionalStorageConfig.CLIENT.showWirelessLinks || held == null
            || !(held.getItem() instanceof LinkingToolItem)) {
            if (lastRefresh >= 0) clear();
            return;
        }
        int range = FunctionalStorageConfig.CLIENT.linkingToolWirelessRange;
        long tick = world.getTotalWorldTime();
        if (range != lastRange || tick < lastRefresh || tick - lastRefresh >= REFRESH_TICKS) {
            refresh(world, range);
            lastRefresh = tick;
            lastRange = range;
        }
        if (linkCount == 0) return;

        double phase = (tick % CYCLE_TICKS + (double) event.partialTicks) / CYCLE_TICKS;
        double progress = phase * (1 + TAIL_DELAY);
        double head = ease(progress);
        double tail = ease(progress - TAIL_DELAY);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_HINT_BIT
                | GL11.GL_LINE_BIT
                | GL11.GL_LIGHTING_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
            GL11.glShadeModel(GL11.GL_SMOOTH);

            Tessellator tessellator = Tessellator.instance;
            GL11.glLineWidth(LINK_WIDTH);
            tessellator.startDrawing(GL11.GL_LINES);
            for (int i = 0; i < linkCount; i++) {
                Link link = links.get(i);
                tessellator.setColorRGBA_I(link.color, 205);
                link.vertex(tessellator, 0);
                link.vertex(tessellator, 1);
            }
            tessellator.draw();

            GL11.glLineWidth(PULSE_WIDTH);
            tessellator.startDrawing(GL11.GL_LINES);
            for (int i = 0; i < linkCount; i++) {
                Link link = links.get(i);
                tessellator.setColorRGBA_I(link.color, 0);
                link.vertex(tessellator, tail);
                tessellator.setColorOpaque_I(0xFFFFFF);
                link.vertex(tessellator, head);
            }
            tessellator.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void refresh(World world, int range) {
        linkCount = 0;
        double rangeSquared = (double) range * range;
        for (Object tile : world.loadedTileEntityList) {
            if (!(tile instanceof ControllableDrawerTile drawer) || drawer.isInvalid()
                || drawer.getDistanceFrom(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ)
                    > rangeSquared)
                continue;
            for (int slot = 0; slot < drawer.getUtilityUpgradeSlots(); slot++) {
                ItemStack stack = drawer.getUtilityUpgrade(slot);
                if (stack == null || !(stack.getItem() instanceof AutomationUpgradeItem upgrade)) continue;
                TransferDirection direction = upgrade.getTransferDirection();
                if (direction == TransferDirection.NONE) continue;
                int[] target = upgrade.getWirelessTarget(stack, world);
                if (target == null
                    || (target[0] == drawer.xCoord && target[1] == drawer.yCoord && target[2] == drawer.zCoord))
                    continue;
                if (linkCount == links.size()) links.add(new Link());
                links.get(linkCount++)
                    .set(drawer, target, direction);
            }
        }
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Reused between refreshes. Only coordinates and color survive a scan. */
    private static class Link {

        private double x;
        private double y;
        private double z;
        private double dx;
        private double dy;
        private double dz;
        private int color;

        private void set(ControllableDrawerTile drawer, int[] target, TransferDirection direction) {
            boolean push = direction == TransferDirection.PUSH;
            int sign = push ? 1 : -1;
            dx = sign * ((double) target[0] - drawer.xCoord);
            dy = sign * ((double) target[1] - drawer.yCoord);
            dz = sign * ((double) target[2] - drawer.zCoord);
            // Separate opposing flows even when both upgrades share an endpoint.
            double offset = sign * 0.08;
            boolean vertical = Math.abs(dy) > Math.max(Math.abs(dx), Math.abs(dz));
            x = (push ? drawer.xCoord : target[0]) + 0.5 + (vertical ? offset : 0);
            y = (push ? drawer.yCoord : target[1]) + 0.5 + (vertical ? 0 : offset);
            z = (push ? drawer.zCoord : target[2]) + 0.5;
            color = push ? PUSH_COLOR : PULL_COLOR;
        }

        private void vertex(Tessellator tessellator, double progress) {
            tessellator.addVertex(
                x - RenderManager.renderPosX + dx * progress,
                y - RenderManager.renderPosY + dy * progress,
                z - RenderManager.renderPosZ + dz * progress);
        }
    }
}
