package com.modularmc.ker.api.capability.compat;

import java.util.Objects;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

/**
 * 过渡兼容层：移植自 NeoForge 26.1.2.122 {@code net.neoforged.neoforge.fluids.capability.IFluidHandler}
 * （LGPL-2.1-only, Forge Development LLC and contributors）。
 */
public interface IFluidHandler {
    static IFluidHandler of(ResourceHandler<FluidResource> handler) {
        Objects.requireNonNull(handler, "handler");
        return new FluidResourceHandlerAdapter(handler);
    }

    enum FluidAction {
        EXECUTE, SIMULATE;

        public boolean execute() {
            return this == EXECUTE;
        }

        public boolean simulate() {
            return this == SIMULATE;
        }
    }

    int getTanks();

    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, FluidStack stack);

    int fill(FluidStack resource, FluidAction action);

    FluidStack drain(FluidStack resource, FluidAction action);

    FluidStack drain(int maxDrain, FluidAction action);
}
