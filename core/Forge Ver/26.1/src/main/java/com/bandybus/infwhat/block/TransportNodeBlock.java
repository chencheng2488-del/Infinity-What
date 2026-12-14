package com.bandybus.infwhat.block;

import com.bandybus.infwhat.block.entity.ModBlockEntities;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** Transport Node block. Holds the pair link, owner and per-block channel states. */
public class TransportNodeBlock extends BaseEntityBlock {

    public static final MapCodec<TransportNodeBlock> CODEC = simpleCodec(TransportNodeBlock::new);

    private static final VoxelShape SHAPE = Shapes.box(4.0D / 16.0D, 4.0D / 16.0D, 4.0D / 16.0D,
            12.0D / 16.0D, 12.0D / 16.0D, 12.0D / 16.0D);

    public TransportNodeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransportNodeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.TRANSPORT_NODE.get(),
                TransportNodeBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof TransportNodeBlockEntity node) {
            node.setOwner(player.getUUID());
            if (level instanceof ServerLevel serverLevel) {
                node.scanContainers(serverLevel);
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block,
                                net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, orientation, isMoving);
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof TransportNodeBlockEntity node) {
            node.scanContainers(serverLevel);
        }
    }

    /**
     * The node connector is handled by {@link com.bandybus.infwhat.item.NodeConnectorItem}'s
     * {@code useOn}; the block must not swallow that click by opening the GUI. Returning
     * SKIP_DEFAULT_BLOCK_INTERACTION lets the held item's useOn run (1.21.1 interaction order).
     */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                          BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (stack.is(ModItems.NODE_CONNECTOR.get())) {
            // Do not consume the click: the connector item's useOn handles the link action.
            return InteractionResult.PASS;
        }
        // 1.21.2+ replaced PASS_TO_DEFAULT_BLOCK_INTERACTION with TRY_WITH_EMPTY_HAND, which
        // falls through to useWithoutItem (the node GUI).
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof TransportNodeBlockEntity) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new TransportNodeMenu(id, inventory, pos),
                    Component.translatable("screen.infwhat.transport_node")), pos);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
                                               boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof TransportNodeBlockEntity node) {
            node.unlink();
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
