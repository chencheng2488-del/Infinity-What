package com.bandybus.infwhat.block;

import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

public class InfFluidGeneratorBlock extends ContainerBlock {

    public InfFluidGeneratorBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader world) {
        return new InfFluidGeneratorBlockEntity();
    }

    @Nullable
    @Override
    public INamedContainerProvider getMenuProvider(BlockState state, World world, BlockPos pos) {
        TileEntity tileEntity = world.getBlockEntity(pos);
        return tileEntity instanceof INamedContainerProvider ? (INamedContainerProvider) tileEntity : null;
    }

    /** A changed neighbor may free capacity or expose a new handler, so retry output immediately. */
    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, world, pos, block, fromPos, isMoving);
        if (!world.isClientSide && world.getBlockEntity(pos) instanceof InfFluidGeneratorBlockEntity) {
            ((InfFluidGeneratorBlockEntity) world.getBlockEntity(pos)).wakeOutput();
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, World world, BlockPos pos) {
        TileEntity tileEntity = world.getBlockEntity(pos);
        return tileEntity instanceof InfFluidGeneratorBlockEntity
                ? ((InfFluidGeneratorBlockEntity) tileEntity).getComparatorOutput() : 0;
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                Hand hand, BlockRayTraceResult hit) {
        if (player.getItemInHand(hand).getItem() == ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR.get()) {
            return ActionResultType.PASS;
        }
        if (!ServerGovernance.canUse(player) || !ServerGovernance.isDimensionAllowed(world)) {
            if (!world.isClientSide) {
                player.sendMessage(new net.minecraft.util.text.StringTextComponent(
                        "[infwhat] generator access denied by server governance"), player.getUUID());
            }
            return ActionResultType.FAIL;
        }
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            TileEntity tileEntity = world.getBlockEntity(pos);
            if (tileEntity instanceof InfFluidGeneratorBlockEntity) {
                // Opens the fluid GUI. Pipes and cables interact through the fluid
                // capability instead of this method, so this does not affect them.
                NetworkHooks.openGui((ServerPlayerEntity) player,
                        (InfFluidGeneratorBlockEntity) tileEntity, pos);
            }
        }
        // Always report success on the client so the arm swings; the server opens the menu.
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}
