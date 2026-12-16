package com.bandybus.infwhat.block;

import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkHooks;

import javax.annotation.Nullable;

/** Transport Node block: pair link, per-block channels and the node GUI. */
public class TransportNodeBlock extends ContainerBlock {

    private static final VoxelShape SHAPE = VoxelShapes.box(4.0D / 16.0D, 4.0D / 16.0D, 4.0D / 16.0D,
            12.0D / 16.0D, 12.0D / 16.0D, 12.0D / 16.0D);

    public TransportNodeBlock(Block.Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos,
                               ISelectionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader world) {
        return new TransportNodeBlockEntity();
    }

    @Nullable
    @Override
    public INamedContainerProvider getMenuProvider(BlockState state, World world, BlockPos pos) {
        TileEntity tileEntity = world.getBlockEntity(pos);
        return tileEntity instanceof INamedContainerProvider ? (INamedContainerProvider) tileEntity : null;
    }

    @Override
    public void setPlacedBy(World level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        TileEntity be = level.getBlockEntity(pos);
        if (!level.isClientSide && placer instanceof PlayerEntity
                && be instanceof TransportNodeBlockEntity && level instanceof ServerWorld) {
            TransportNodeBlockEntity node = (TransportNodeBlockEntity) be;
            node.setOwner(((PlayerEntity) placer).getUUID());
            node.scanContainers((ServerWorld) level);
        }
    }

    @Override
    public void neighborChanged(BlockState state, World world, BlockPos pos, net.minecraft.block.Block block,
                                BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, world, pos, block, fromPos, isMoving);
        TileEntity be = world.getBlockEntity(pos);
        if (!world.isClientSide && world instanceof ServerWorld
                && be instanceof TransportNodeBlockEntity) {
            ((TransportNodeBlockEntity) be).scanContainers((ServerWorld) world);
        }
    }

    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                 Hand hand, BlockRayTraceResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() == ModItems.NODE_CONNECTOR.get()) {
            return ActionResultType.PASS;
        }
        if (!world.isClientSide && player instanceof ServerPlayerEntity
                && world.getBlockEntity(pos) instanceof TransportNodeBlockEntity) {
            NetworkHooks.openGui((ServerPlayerEntity) player,
                    (TransportNodeBlockEntity) world.getBlockEntity(pos), pos);
        }
        return (world.isClientSide ? ActionResultType.SUCCESS : ActionResultType.CONSUME);
    }

    @Override
    public void onRemove(BlockState state, World world, BlockPos pos, BlockState newState,
                         boolean isMoving) {
        TileEntity be = world.getBlockEntity(pos);
        if (!world.isClientSide && state.getBlock() != newState.getBlock()
                && be instanceof TransportNodeBlockEntity) {
            ((TransportNodeBlockEntity) be).unlink();
        }
        super.onRemove(state, world, pos, newState, isMoving);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }
}
