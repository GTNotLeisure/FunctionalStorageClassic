package com.hfstudio.functionalstorage.common.integration.ae2;

import java.util.function.Supplier;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.hfstudio.functionalstorage.api.storage.FluidStorageKey;
import com.hfstudio.functionalstorage.api.storage.IBigFluidHandler;

import appeng.api.storage.data.IAEFluidStack;
import appeng.me.storage.MEMonitorIFluidHandler;

public class DrawerMEFluidInventoryHandler extends MEMonitorIFluidHandler {

    private final Supplier<IBigFluidHandler> storage;

    public DrawerMEFluidInventoryHandler(IFluidHandler tank, ForgeDirection side, Supplier<IBigFluidHandler> storage) {
        super(tank, side);
        this.storage = storage;
    }

    @Override
    public boolean isPrioritized(IAEFluidStack input) {
        // A matrix may lose power or a port may be relinked while the bus stays attached.
        IBigFluidHandler handler = storage.get();
        if (input == null || handler == null || !handler.hasLockedSlots()) return false;
        FluidStack stack = input.getFluidStack();
        return stack != null && stack.getFluid() != null && handler.hasLockedTemplate(new FluidStorageKey(stack));
    }
}
