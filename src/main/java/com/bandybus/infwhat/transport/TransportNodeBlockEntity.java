package com.bandybus.infwhat.transport;

import com.bandybus.infwhat.block.entity.ModBlockEntities;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.TransportNodeMenu;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Transport Node block entity.
 *
 * <p>Owns the pair link, owner and the per-block state maps. Transfer is direct per endpoint;
 * there is no global buffer.</p>
 */
public class TransportNodeBlockEntity extends TileEntity
        implements ITickableTileEntity, INamedContainerProvider {

    private static final String TAG_OWNER = "Owner";
    private static final String TAG_LINK_POS = "LinkPos";
    private static final String TAG_LINK_DIM = "LinkDim";
    private static final String TAG_LINK_ID = "LinkId";
    private static final String TAG_STATES = "States";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_ITEM_FILTER = "ItemFilter";
    private static final String TAG_FLUID_STATES = "FluidStates";
    private static final String TAG_ENERGY_STATES = "EnergyStates";
    private static final String TAG_FLUID_ENABLED = "FluidEnabled";
    private static final String TAG_ENERGY_ENABLED = "EnergyEnabled";
    private static final String TAG_VISUAL_ENABLED = "VisualEnabled";
    private static final String TAG_HIDDEN = "Hidden";
    private static final String TAG_MANUAL_IGNORED = "ManualIgnored";
    private static final String TAG_ITEM_RATE = "ItemRate";
    private static final String TAG_FLUID_RATE = "FluidRate";
    private static final String TAG_ENERGY_RATE = "EnergyRate";

    @Nullable
    private UUID owner;
    @Nullable
    private BlockPos linkPos;
    @Nullable
    private ResourceLocation linkDim;
    @Nullable
    private UUID linkId;
    private int radius = 8;
    private final Map<BlockPos, NodeState> states = new LinkedHashMap<>();
    private final Map<BlockPos, NodeState> fluidStates = new LinkedHashMap<>();
    private final Map<BlockPos, NodeState> energyStates = new LinkedHashMap<>();
    private final List<String> itemFilter = new ArrayList<>();
    private boolean fluidEnabled;
    private boolean energyEnabled;
    private boolean visualEnabled = true;
    private int transferCursor;
    private int itemRate = 8;
    private int fluidRate = 1000;
    private int energyRate = 1000;
    private final Set<BlockPos> hiddenVisual = new HashSet<>();
    private final Set<BlockPos> manualIgnored = new HashSet<>();

    public TransportNodeBlockEntity() {
        super(ModBlockEntities.TRANSPORT_NODE.get());
    }

    public static void serverTick(ServerWorld level, BlockPos pos, BlockState state,
                                  TransportNodeBlockEntity node) {
        if (node.isLinked() && node.linkPos() != null && level.isLoaded(node.linkPos())) {
            TileEntity otherEntity = level.getBlockEntity(node.linkPos());
            if (!(otherEntity instanceof TransportNodeBlockEntity)
                    || !node.isMutuallyLinked((TransportNodeBlockEntity) otherEntity)) {
                node.unlink();
            }
        }
        if (level.getGameTime() % 200L == 0L) {
            node.scanContainers(level);
        }
        if (node.isLinked() && node.getBlockPos().compareTo(node.linkPos()) < 0
                && level.getGameTime() % 10L == 0L) {
            TransportItemTransfer.tick(level, node);
            if (node.fluidEnabled()) {
                TransportFluidTransfer.tick(level, node);
            }
            if (node.energyEnabled()) {
                TransportEnergyTransfer.tick(level, node);
            }
        }
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.level instanceof ServerWorld) {
            serverTick((ServerWorld) this.level, this.getBlockPos(), this.getBlockState(), this);
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("screen.infwhat.transport_node");
    }

    @Nullable
    @Override
    public Container createMenu(int containerId, PlayerInventory inventory, PlayerEntity player) {
        return new TransportNodeMenu(containerId, inventory, this.getBlockPos());
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean isLinked() {
        return linkPos != null && linkDim != null && linkId != null;
    }

    @Nullable
    public BlockPos linkPos() {
        return linkPos;
    }

    @Nullable
    public ResourceLocation linkDim() {
        return linkDim;
    }

    @Nullable
    public UUID linkId() {
        return linkId;
    }

    public boolean isMutuallyLinked(TransportNodeBlockEntity other) {
        return isLinked() && other.isLinked()
                && linkPos.equals(other.getBlockPos())
                && other.linkPos != null && other.linkPos.equals(getBlockPos())
                && linkId != null && linkId.equals(other.linkId);
    }

    public int radius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = Math.max(1, Math.min(16, radius));
        setChanged();
    }

    public Map<BlockPos, NodeState> states() {
        return states;
    }

    public NodeState stateAt(BlockPos pos) {
        return states.getOrDefault(pos, NodeState.NEUTRAL);
    }

    public void setState(BlockPos pos, NodeState state) {
        states.put(pos.immutable(), state);
        if (fluidStates.containsKey(pos)) {
            fluidStates.put(pos.immutable(), state);
        }
        if (energyStates.containsKey(pos)) {
            energyStates.put(pos.immutable(), state);
        }
        setChanged();
    }

    public void removeState(BlockPos pos) {
        states.remove(pos);
        setChanged();
    }

    public Map<BlockPos, NodeState> fluidStates() {
        return fluidStates;
    }

    public Map<BlockPos, NodeState> energyStates() {
        return energyStates;
    }

    public boolean fluidEnabled() {
        return fluidEnabled;
    }

    public void setFluidEnabled(boolean enabled) {
        this.fluidEnabled = enabled;
        setChanged();
    }

    public boolean energyEnabled() {
        return energyEnabled;
    }

    public void setEnergyEnabled(boolean enabled) {
        this.energyEnabled = enabled;
        setChanged();
    }

    public boolean visualEnabled() {
        return visualEnabled;
    }

    public void setVisualEnabled(boolean enabled) {
        this.visualEnabled = enabled;
        setChanged();
    }

    public int itemRate() {
        return itemRate;
    }

    public int transferCursor() {
        return transferCursor;
    }

    public void advanceTransferCursor() {
        transferCursor = (transferCursor + 1) & 0x3FFFFFFF;
    }

    public void setItemRate(int rate) {
        this.itemRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportItemRate(), rate));
        setChanged();
    }

    public int fluidRate() {
        return fluidRate;
    }

    public void setFluidRate(int rate) {
        this.fluidRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportFluidRate(), rate));
        setChanged();
    }

    public int energyRate() {
        return energyRate;
    }

    public void setEnergyRate(int rate) {
        this.energyRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportEnergyRate(), rate));
        setChanged();
    }

    public boolean isVisualHidden(BlockPos pos) {
        return hiddenVisual.contains(pos);
    }

    public void toggleVisualHidden(BlockPos pos) {
        if (!hiddenVisual.remove(pos)) {
            hiddenVisual.add(pos.immutable());
        }
        setChanged();
    }

    public List<String> itemFilter() {
        return Collections.unmodifiableList(new ArrayList<>(itemFilter));
    }

    public void setItemFilter(List<String> filter) {
        itemFilter.clear();
        if (filter != null) {
            for (String entry : filter) {
                if (itemFilter.size() >= 9) {
                    break;
                }
                if (entry != null && !entry.trim().isEmpty()) {
                    itemFilter.add(entry);
                }
            }
        }
        setChanged();
    }

    private static <T> boolean has(TileEntity be, Capability<T> capability) {
        if (be.getCapability(capability, null).isPresent()) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (be.getCapability(capability, side).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Create's fluid tank exposes a capability from every segment. The tank itself has one
     * controller block; dedupe by that position so one multiblock becomes one node entry.
     * Reflection keeps Create optional (no compile/runtime dependency).
     */
    @Nullable
    public static BlockPos multiblockController(TileEntity be) {
        // Create renamed its classes with 1.17 mappings (TileEntity -> BlockEntity). Both names
        // are tried so the dedupe keeps working across Create versions, and reflection keeps
        // Create optional (no compile/runtime dependency).
        String[] tankClassNames = {
                "com.simibubi.create.content.fluids.tank.FluidTankTileEntity",
                "com.simibubi.create.content.fluids.tank.FluidTankBlockEntity"
        };
        for (String className : tankClassNames) {
            try {
                Class<?> tankClass = Class.forName(className);
                if (!tankClass.isInstance(be)) {
                    continue;
                }
                try {
                    Object controller = tankClass.getMethod("getControllerBE").invoke(be);
                    if (controller instanceof TileEntity) {
                        return ((TileEntity) controller).getBlockPos();
                    }
                    if (controller instanceof BlockPos) {
                        return (BlockPos) controller;
                    }
                } catch (NoSuchMethodException ignored) {
                    // Fall through to the older getController() accessor.
                }
                Object pos = tankClass.getMethod("getController").invoke(be);
                if (pos instanceof TileEntity) {
                    return ((TileEntity) pos).getBlockPos();
                }
                return pos instanceof BlockPos ? (BlockPos) pos : null;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Try the next class name.
            }
        }
        return null;
    }

    public void scanContainers(ServerWorld level) {
        Set<BlockPos> foundItems = new HashSet<>();
        Set<BlockPos> foundFluids = new HashSet<>();
        Set<BlockPos> foundEnergy = new HashSet<>();
        Set<BlockPos> foundAll = new HashSet<>();
        Set<BlockPos> unloaded = new HashSet<>();
        Set<BlockPos> createTankControllers = new HashSet<>();
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = getBlockPos().offset(dx, dy, dz);
                    if (pos.equals(getBlockPos()) || pos.equals(linkPos)) {
                        continue;
                    }
                    if (manualIgnored.contains(pos)) {
                        continue;
                    }
                    if (!level.isLoaded(pos)) {
                        unloaded.add(pos.immutable());
                        continue;
                    }
                    TileEntity be = level.getBlockEntity(pos);
                    if (be == null || be instanceof TransportNodeBlockEntity) {
                        continue;
                    }
                    boolean item = has(be, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);
                    boolean fluid = has(be, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY);
                    boolean energy = has(be, CapabilityEnergy.ENERGY);
                    if (item) {
                        foundItems.add(pos.immutable());
                    }
                    if (fluid) {
                        BlockPos fluidPos = pos.immutable();
                        BlockPos tankController = multiblockController(be);
                        if (tankController != null) {
                            if (!createTankControllers.add(tankController)) {
                                fluid = false;
                            } else {
                                // Register the controller position once, not every tank
                                // segment. getControllerBE() delegates to the shared tank
                                // handler, so the node still sees the whole multiblock.
                                fluidPos = tankController;
                            }
                        }
                        if (fluid) {
                            foundFluids.add(fluidPos);
                        }
                    }
                    if (energy) {
                        foundEnergy.add(pos.immutable());
                    }
                    if (item || fluid || energy) {
                        foundAll.add(pos.immutable());
                    }
                }
            }
        }

        boolean changed = updateFound(states, foundAll, unloaded);
        changed |= updateFound(fluidStates, foundFluids, unloaded);
        changed |= updateFound(energyStates, foundEnergy, unloaded);
        if (changed) {
            setChanged();
        }
    }

    /** Cheap request-time cleanup: only remove entries whose chunk is loaded and block is gone. */
    public void pruneMissing(ServerWorld level) {
        boolean changed = states.keySet().removeIf(pos ->
                level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        changed |= fluidStates.keySet().removeIf(pos ->
                level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        changed |= energyStates.keySet().removeIf(pos ->
                level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        if (changed) {
            setChanged();
        }
    }

    public boolean isBlockConnected(BlockPos pos) {
        return states.containsKey(pos) || fluidStates.containsKey(pos) || energyStates.containsKey(pos);
    }

    /** True if this node already has this multiblock (any segment maps to its controller). */
    public boolean isMultiblockConnected(ServerWorld level, BlockPos controller) {
        if (isBlockConnected(controller)) {
            return true;
        }
        for (BlockPos pos : states.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (BlockPos pos : fluidStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (BlockPos pos : energyStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameMultiblock(ServerWorld level, BlockPos pos, BlockPos controller) {
        TileEntity be = level.getBlockEntity(pos);
        return be != null && controller.equals(multiblockController(be));
    }

    public boolean isWithinRange(BlockPos pos) {
        return Math.abs(pos.getX() - getBlockPos().getX()) <= radius
                && Math.abs(pos.getY() - getBlockPos().getY()) <= radius
                && Math.abs(pos.getZ() - getBlockPos().getZ()) <= radius;
    }

    /**
     * Explicitly connects a supported block to this node. The block still has to be within
     * the node radius; the item/fluid/energy role is added as Neutral until the player edits it.
     */
    public boolean attachBlock(ServerWorld level, BlockPos pos) {
        if (pos.equals(getBlockPos()) || pos.equals(linkPos) || !isWithinRange(pos)) {
            return false;
        }
        TileEntity be = level.getBlockEntity(pos);
        if (be == null || be instanceof TransportNodeBlockEntity) {
            return false;
        }
        boolean item = has(be, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);
        boolean fluid = has(be, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY);
        boolean energy = has(be, CapabilityEnergy.ENERGY);
        if (!item && !fluid && !energy) {
            return false;
        }
        manualIgnored.remove(pos);
        boolean changed = false;
        if (!states.containsKey(pos)) {
            states.put(pos.immutable(), NodeState.NEUTRAL);
            changed = true;
        }
        if (fluid && !fluidStates.containsKey(pos)) {
            fluidStates.put(pos.immutable(), NodeState.NEUTRAL);
            changed = true;
        }
        if (energy && !energyStates.containsKey(pos)) {
            energyStates.put(pos.immutable(), NodeState.NEUTRAL);
            changed = true;
        }
        if (changed) {
            setChanged();
        }
        return changed;
    }

    /** Explicitly disconnects a block and remembers it until it is manually re-attached. */
    public void detachBlock(BlockPos pos) {
        boolean changed = states.remove(pos) != null;
        changed |= fluidStates.remove(pos) != null;
        changed |= energyStates.remove(pos) != null;
        changed |= hiddenVisual.remove(pos);
        changed |= manualIgnored.add(pos.immutable());
        if (changed) {
            setChanged();
        }
    }

    private static boolean updateFound(Map<BlockPos, NodeState> map, Set<BlockPos> found,
                                       Set<BlockPos> unloaded) {
        boolean changed = false;
        for (BlockPos pos : found) {
            if (!map.containsKey(pos)) {
                map.put(pos, NodeState.NEUTRAL);
                changed = true;
            }
        }
        // An unloaded chunk is unknown, not proof that the block was removed.
        if (map.keySet().removeIf(pos -> !found.contains(pos) && !unloaded.contains(pos))) {
            changed = true;
        }
        return changed;
    }

    public boolean canSend() {
        return canSend(states);
    }

    public boolean canReceive() {
        return canReceive(states);
    }

    public boolean hasMixed() {
        return hasMixed(states);
    }

    public boolean canSend(Map<BlockPos, NodeState> map) {
        return map.values().stream().anyMatch(s -> s == NodeState.INPUT || s == NodeState.MIXED);
    }

    public boolean canReceive(Map<BlockPos, NodeState> map) {
        return map.values().stream().anyMatch(s -> s == NodeState.OUTPUT || s == NodeState.MIXED);
    }

    public boolean hasMixed(Map<BlockPos, NodeState> map) {
        return map.values().stream().anyMatch(s -> s == NodeState.MIXED);
    }

    /**
     * Auto-assigns directions when a pair is linked. Channels that are enabled later use
     * their matching method below so their endpoints do not remain Neutral forever.
     */
    public void autoAssignIfBlocked(TransportNodeBlockEntity second) {
        autoAssignChannel(second, states, second.states);
        if (fluidEnabled && second.fluidEnabled) {
            autoAssignChannel(second, fluidStates, second.fluidStates);
        }
        if (energyEnabled && second.energyEnabled) {
            autoAssignChannel(second, energyStates, second.energyStates);
        }
    }

    public void autoAssignFluidIfBlocked(TransportNodeBlockEntity second) {
        if (fluidEnabled && second.fluidEnabled) {
            autoAssignChannel(second, fluidStates, second.fluidStates);
        }
    }

    public void autoAssignEnergyIfBlocked(TransportNodeBlockEntity second) {
        if (energyEnabled && second.energyEnabled) {
            autoAssignChannel(second, energyStates, second.energyStates);
        }
    }

    private void autoAssignChannel(TransportNodeBlockEntity secondNode,
                                   Map<BlockPos, NodeState> first,
                                   Map<BlockPos, NodeState> second) {
        if (hasMixed(first) || hasMixed(second)) {
            return;
        }
        boolean valid = (canSend(first) && canReceive(second))
                || (canSend(second) && canReceive(first));
        if (!valid) {
            if (first != states && second != secondNode.states
                    && ((canSend(states) && secondNode.canReceive(secondNode.states))
                    || (secondNode.canSend(secondNode.states) && canReceive(states)))) {
                copyDirections(this, first);
                copyDirections(secondNode, second);
                setChanged();
                secondNode.setChanged();
                return;
            }
            if (first != states && (hasMixed(states) || secondNode.hasMixed(secondNode.states))) {
                return;
            }
            assignAll(this, first, NodeState.INPUT);
            assignAll(secondNode, second, NodeState.OUTPUT);
            setChanged();
            secondNode.setChanged();
        }
    }

    private static void copyDirections(TransportNodeBlockEntity owner,
                                       Map<BlockPos, NodeState> channelStates) {
        for (BlockPos pos : channelStates.keySet()) {
            channelStates.put(pos, owner.states.getOrDefault(pos, NodeState.NEUTRAL));
        }
    }

    private static void assignAll(TransportNodeBlockEntity owner,
                                  Map<BlockPos, NodeState> map, NodeState state) {
        for (BlockPos pos : map.keySet()) {
            map.put(pos, state);
            if (map != owner.states) {
                owner.states.put(pos, state);
            }
        }
    }

    /** Reverse every connected block's Input/Output, leaving Mixed/Neutral alone. */
    public void reverseAll() {
        reverse(states);
        reverse(fluidStates);
        reverse(energyStates);
        setChanged();
    }

    private static void reverse(Map<BlockPos, NodeState> map) {
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            entry.setValue(entry.getValue().reversed());
        }
    }

    public void assignAll(NodeState state) {
        assignAll(this, states, state);
        setChanged();
    }

    /**
     * Links this node to another node in the same dimension.
     *
     * <p>Pair distance is intentionally unbounded; both chunks must be loaded for transfer.</p>
     */
    public boolean linkTo(ServerWorld level, BlockPos otherPos) {
        if (isLinked() || otherPos.equals(getBlockPos())) {
            return false;
        }
        TileEntity otherEntity = level.getBlockEntity(otherPos);
        if (!(otherEntity instanceof TransportNodeBlockEntity)) {
            return false;
        }
        TransportNodeBlockEntity other = (TransportNodeBlockEntity) otherEntity;
        if (other.isLinked()) {
            return false;
        }

        UUID id = UUID.randomUUID();
        ResourceLocation dimension = com.bandybus.infwhat.util.Compat.dimensionId(level);

        this.linkPos = otherPos.immutable();
        this.linkDim = dimension;
        this.linkId = id;
        this.setChanged();

        other.linkPos = getBlockPos().immutable();
        other.linkDim = dimension;
        other.linkId = id;
        other.setChanged();
        return true;
    }

    /** Clears the pair link on both sides if the other node is still loaded. */
    public void unlink() {
        if (!isLinked()) {
            return;
        }
        BlockPos targetPos = linkPos;
        ResourceLocation targetDim = linkDim;
        UUID id = linkId;

        this.linkPos = null;
        this.linkDim = null;
        this.linkId = null;
        this.setChanged();

        if (level instanceof ServerWorld && targetPos != null && targetDim != null
                && targetDim.equals(com.bandybus.infwhat.util.Compat.dimensionId(level))) {
            ServerWorld serverLevel = (ServerWorld) level;
            TileEntity target = serverLevel.getBlockEntity(targetPos);
            if (target instanceof TransportNodeBlockEntity && id != null
                    && id.equals(((TransportNodeBlockEntity) target).linkId)) {
                TransportNodeBlockEntity other = (TransportNodeBlockEntity) target;
                other.linkPos = null;
                other.linkDim = null;
                other.linkId = null;
                other.setChanged();
            }
        }
    }

    private static void writeStates(CompoundNBT parent, String key, Map<BlockPos, NodeState> map) {
        CompoundNBT stateTag = new CompoundNBT();
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            BlockPos pos = entry.getKey();
            stateTag.putString(pos.getX() + "," + pos.getY() + "," + pos.getZ(), entry.getValue().name());
        }
        parent.put(key, stateTag);
    }

    private static void readStates(CompoundNBT parent, String key, Map<BlockPos, NodeState> map) {
        map.clear();
        if (!parent.contains(key, Constants.NBT.TAG_COMPOUND)) {
            return;
        }
        CompoundNBT stateTag = parent.getCompound(key);
        for (String stateKey : stateTag.getAllKeys()) {
            String[] parts = stateKey.split(",");
            if (parts.length != 3) {
                continue;
            }
            try {
                BlockPos pos = new BlockPos(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                map.put(pos, NodeState.valueOf(stateTag.getString(stateKey)));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed entries.
            }
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
        if (isLinked()) {
            tag.putLong(TAG_LINK_POS, linkPos.asLong());
            tag.putString(TAG_LINK_DIM, linkDim.toString());
            tag.putUUID(TAG_LINK_ID, linkId);
        }
        tag.putInt(TAG_RADIUS, radius);
        CompoundNBT stateTag = new CompoundNBT();
        for (Map.Entry<BlockPos, NodeState> entry : states.entrySet()) {
            BlockPos pos = entry.getKey();
            stateTag.putString(pos.getX() + "," + pos.getY() + "," + pos.getZ(), entry.getValue().name());
        }
        tag.put(TAG_STATES, stateTag);
        writeStates(tag, TAG_FLUID_STATES, fluidStates);
        writeStates(tag, TAG_ENERGY_STATES, energyStates);
        tag.putBoolean(TAG_FLUID_ENABLED, fluidEnabled);
        tag.putBoolean(TAG_ENERGY_ENABLED, energyEnabled);
        tag.putBoolean(TAG_VISUAL_ENABLED, visualEnabled);
        tag.putInt(TAG_ITEM_RATE, itemRate);
        tag.putInt(TAG_FLUID_RATE, fluidRate);
        tag.putInt(TAG_ENERGY_RATE, energyRate);
        tag.putLongArray(TAG_HIDDEN, hiddenVisual.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLongArray(TAG_MANUAL_IGNORED,
                manualIgnored.stream().mapToLong(BlockPos::asLong).toArray());
        ListNBT filterTag = new ListNBT();
        for (String id : itemFilter) {
            filterTag.add(StringNBT.valueOf(id));
        }
        tag.put(TAG_ITEM_FILTER, filterTag);
        return tag;
    }

    @Override
    public void load(CompoundNBT tag) {
        super.load(tag);
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        linkPos = tag.contains(TAG_LINK_POS) ? BlockPos.of(tag.getLong(TAG_LINK_POS)) : null;
        linkDim = tag.contains(TAG_LINK_DIM)
                ? ResourceLocation.tryParse(tag.getString(TAG_LINK_DIM)) : null;
        linkId = tag.hasUUID(TAG_LINK_ID) ? tag.getUUID(TAG_LINK_ID) : null;
        if (linkPos == null || linkDim == null || linkId == null) {
            linkPos = null;
            linkDim = null;
            linkId = null;
        }
        radius = Math.max(1, Math.min(16, tag.contains(TAG_RADIUS) ? tag.getInt(TAG_RADIUS) : 8));
        readStates(tag, TAG_STATES, states);
        readStates(tag, TAG_FLUID_STATES, fluidStates);
        readStates(tag, TAG_ENERGY_STATES, energyStates);
        fluidEnabled = tag.getBoolean(TAG_FLUID_ENABLED);
        energyEnabled = tag.getBoolean(TAG_ENERGY_ENABLED);
        visualEnabled = !tag.contains(TAG_VISUAL_ENABLED) || tag.getBoolean(TAG_VISUAL_ENABLED);
        itemRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportItemRate(),
                tag.contains(TAG_ITEM_RATE) ? tag.getInt(TAG_ITEM_RATE) : 8));
        fluidRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportFluidRate(),
                tag.contains(TAG_FLUID_RATE) ? tag.getInt(TAG_FLUID_RATE) : 1000));
        energyRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportEnergyRate(),
                tag.contains(TAG_ENERGY_RATE) ? tag.getInt(TAG_ENERGY_RATE) : 1000));
        hiddenVisual.clear();
        for (long packed : tag.getLongArray(TAG_HIDDEN)) {
            hiddenVisual.add(BlockPos.of(packed));
        }
        manualIgnored.clear();
        for (long packed : tag.getLongArray(TAG_MANUAL_IGNORED)) {
            manualIgnored.add(BlockPos.of(packed));
        }
        itemFilter.clear();
        if (tag.contains(TAG_ITEM_FILTER, Constants.NBT.TAG_LIST)) {
            ListNBT filterTag = tag.getList(TAG_ITEM_FILTER, Constants.NBT.TAG_STRING);
            for (int i = 0; i < filterTag.size() && itemFilter.size() < 9; i++) {
                itemFilter.add(filterTag.getString(i));
            }
        }
    }
}
