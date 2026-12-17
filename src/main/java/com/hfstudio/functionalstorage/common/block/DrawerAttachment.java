package com.hfstudio.functionalstorage.common.block;

import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.hfstudio.functionalstorage.FunctionalStorage;

import lombok.Getter;

/**
 * Physical surface to which a drawer block is attached. Values are ordered so
 * that {@code ordinal()} doubles as the metadata group index.
 */
@Getter
public enum DrawerAttachment {

    WALL("wall"),
    FLOOR("floor"),
    CEILING("ceiling");

    private static final DrawerAttachment[] BY_INDEX = values();
    private final String id;

    DrawerAttachment(String id) {
        this.id = id;
    }

    /**
     * Resolves an attachment from its metadata group index.
     *
     * @param index metadata group index
     * @return the matching attachment, or {@link #WALL} when out of range
     */
    public static DrawerAttachment byIndex(int index) {
        return index < 0 || index >= BY_INDEX.length ? WALL : BY_INDEX[index];
    }

    public ForgeDirection asDirection() {
        return switch (this) {
            case FLOOR -> ForgeDirection.UP;
            case CEILING -> ForgeDirection.DOWN;
            default -> ForgeDirection.NORTH;
        };
    }

    public String getLocalizedName() {
        return StatCollector.translateToLocal(FunctionalStorage.MOD_ID + ".attachment." + id);
    }

    @Override
    public String toString() {
        return id;
    }
}
