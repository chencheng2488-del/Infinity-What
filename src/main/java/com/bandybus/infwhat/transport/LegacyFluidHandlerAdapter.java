package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/**
 * Bridges the legacy {@code net.minecraftforge.fluids.IFluidHandler} interface to the 1.10 fluid
 * capability. Older mods (and this mod's own fluid generator on this version) only implement the
 * legacy interface, so the node / controller must be able to read both.
 */
public final class LegacyFluidHandlerAdapter
        implements net.minecraftforge.fluids.capability.IFluidHandler {

    private final net.minecraftforge.fluids.IFluidHandler delegate;
    private final EnumFacing side;

    private LegacyFluidHandlerAdapter(net.minecraftforge.fluids.IFluidHandler delegate,
                                      EnumFacing side) {
        this.delegate = delegate;
        this.side = side;
    }

    public static net.minecraftforge.fluids.capability.IFluidHandler wrap(TileEntity tileEntity,
                                                                   EnumFacing side) {
        if (tileEntity instanceof net.minecraftforge.fluids.IFluidHandler) {
            return new LegacyFluidHandlerAdapter(
                    (net.minecraftforge.fluids.IFluidHandler) tileEntity, side);
        }
        return null;
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        FluidTankInfo[] infos = delegate.getTankInfo(side);
        if (infos == null) {
            return new IFluidTankProperties[0];
        }
        IFluidTankProperties[] properties = new IFluidTankProperties[infos.length];
        for (int i = 0; i < infos.length; i++) {
            final FluidTankInfo info = infos[i];
            properties[i] = new IFluidTankProperties() {
                @Override
                public FluidStack getContents() {
                    return info.fluid == null ? null : info.fluid.copy();
                }

                @Override
                public int getCapacity() {
                    return info.capacity;
                }

                @Override
                public boolean canFill() {
                    return true;
                }

                @Override
                public boolean canDrain() {
                    return true;
                }

                @Override
                public boolean canFillFluidType(FluidStack fluidStack) {
                    return fluidStack != null;
                }

                @Override
                public boolean canDrainFluidType(FluidStack fluidStack) {
                    return info.fluid != null && fluidStack != null
                            && info.fluid.isFluidEqual(fluidStack);
                }
            };
        }
        return properties;
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        return delegate.fill(side, resource, doFill);
    }

    @Override
    public FluidStack drain(FluidStack resource, boolean doDrain) {
        return delegate.drain(side, resource, doDrain);
    }

    @Override
    public FluidStack drain(int maxDrain, boolean doDrain) {
        return delegate.drain(side, maxDrain, doDrain);
    }
}
