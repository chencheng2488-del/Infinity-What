package com.bandybus.infwhat.block;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

/** 1.16.5 Transport Node block. */
public class TransportNodeBlock extends ContainerBlock {

    public TransportNodeBlock(AbstractBlock.Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader world) {
        return new TransportNodeBlockEntity();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && world instanceof ServerWorld
                && world.getBlockEntity(pos) instanceof TransportNodeBlockEntity) {
            TransportNodeBlockEntity node = (TransportNodeBlockEntity) world.getBlockEntity(pos);
            if (placer instanceof PlayerEntity) {
                node.setOwner(placer.getUUID());
            }
            node.scanContainers((ServerWorld) world);
        }
    }

    @Override
    public void onRemove(BlockState state, World world, BlockPos pos,
                         BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            TileEntity tile = world.getBlockEntity(pos);
            if (tile instanceof TransportNodeBlockEntity) {
                ((TransportNodeBlockEntity) tile).unlink();
            }
        }
        super.onRemove(state, world, pos, newState, isMoving);
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (!world.isClientSide && player instanceof ServerPlayerEntity
                && world.getBlockEntity(pos) instanceof TransportNodeBlockEntity) {
            NetworkHooks.openGui((ServerPlayerEntity) player,
                    (TransportNodeBlockEntity) world.getBlockEntity(pos), pos);
        }
        return ActionResultType.sidedSuccess(world.isClientSide);
    }
}
