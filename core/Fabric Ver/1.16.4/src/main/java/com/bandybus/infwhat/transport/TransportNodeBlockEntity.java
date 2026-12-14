package com.bandybus.infwhat.transport;

import com.bandybus.infwhat.block.entity.ModBlockEntities;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.TransportNodeMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Transport Node block entity.
 *
 * <p>Owns the pair link, owner and the per-block state map. Channels are ITEM (always on),
 * FLUID and ENERGY (opt-in). The Forge original asked block entities for Forge capabilities;
 * this Fabric port resolves the same three channels through the Fabric Transfer API
 * ({@link ContainerAccess}) and, for FE, the isolated {@link EnergyAccess} adapter.</p>
 */
public class TransportNodeBlockEntity extends BlockEntity
        implements ExtendedScreenHandlerFactory, TickableBlockEntity {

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
        super(ModBlockEntities.TRANSPORT_NODE);
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        serverTick(this.level, this.worldPosition, this.getBlockState(), this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  TransportNodeBlockEntity node) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        if (node.isLinked() && node.linkPos() != null && serverLevel.isLoaded(node.linkPos())) {
            BlockEntity linked = serverLevel.getBlockEntity(node.linkPos());
            if (!(linked instanceof TransportNodeBlockEntity)
                    || !node.isMutuallyLinked((TransportNodeBlockEntity) linked)) {
                node.unlink();
            }
        }
        if (serverLevel.getGameTime() % 200L == 0L) {
            node.scanContainers(serverLevel);
        }
        if (node.isLinked() && node.getBlockPos().compareTo(node.linkPos()) < 0
                && serverLevel.getGameTime() % 10L == 0L) {
            TransportItemTransfer.tick(serverLevel, node);
            if (node.fluidEnabled()) {
                TransportFluidTransfer.tick(serverLevel, node);
            }
            // ENERGY channel is unavailable on 1.16.5: Team Reborn Energy requires MC 1.17+.
        }
    }

    // ------------------------------------------------------------------
    // MenuProvider / ExtendedScreenHandlerFactory
    // ------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return new TranslatableComponent("screen.infwhat.transport_node");
    }

    @Override
    public void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.worldPosition);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new TransportNodeMenu(containerId, inventory, this.worldPosition);
    }

    // ------------------------------------------------------------------
    // Link / ownership / configuration
    // ------------------------------------------------------------------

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
        // No energy API exists for Fabric 1.16.5; keep the channel disabled.
        this.energyEnabled = enabled && EnergyAccess.AVAILABLE;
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
        return java.util.Collections.unmodifiableList(new ArrayList<>(itemFilter));
    }

    public void setItemFilter(List<String> filter) {
        itemFilter.clear();
        if (filter != null) {
            filter.stream().filter(s -> s != null && !s.trim().isEmpty()).limit(9)
                    .forEach(itemFilter::add);
        }
        setChanged();
    }

    /**
     * Create's fluid tank exposes a storage from every segment. The tank itself has one
     * controller block; dedupe by that position so one multiblock becomes one node entry.
     * Reflection keeps Create optional (no compile/runtime dependency).
     */
    @Nullable
    public static BlockPos multiblockController(BlockEntity be) {
        try {
            Class<?> tankClass = Class.forName(
                    "com.simibubi.create.content.fluids.tank.FluidTankBlockEntity");
            if (!tankClass.isInstance(be)) {
                return null;
            }
            Object controller = tankClass.getMethod("getControllerBE").invoke(be);
            if (controller instanceof BlockEntity) {
                return ((BlockEntity) controller).getBlockPos();
            }
            Object pos = tankClass.getMethod("getController").invoke(be);
            return pos instanceof BlockPos ? (BlockPos) pos : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    /**
     * Scans the configured cube for item/fluid/energy containers and updates the connected
     * block map. Existing per-block states are preserved; new containers start Neutral;
     * invalid containers are removed. Only loaded chunks are touched.
     */
    public void scanContainers(ServerLevel level) {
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
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be == null || be instanceof TransportNodeBlockEntity) {
                        continue;
                    }
                    boolean item = ContainerAccess.hasItem(be);
                    boolean fluid = ContainerAccess.hasFluid(be);
                    boolean energy = ContainerAccess.hasEnergy(be);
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
    public void pruneMissing(ServerLevel level) {
        boolean changed = states.keySet().removeIf(pos -> level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        changed |= fluidStates.keySet().removeIf(pos -> level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        changed |= energyStates.keySet().removeIf(pos -> level.isLoaded(pos) && level.getBlockEntity(pos) == null);
        if (changed) {
            setChanged();
        }
    }

    public boolean isBlockConnected(BlockPos pos) {
        return states.containsKey(pos) || fluidStates.containsKey(pos) || energyStates.containsKey(pos);
    }

    /** True if this node already has this multiblock (any segment maps to its controller). */
    public boolean isMultiblockConnected(ServerLevel level, BlockPos controller) {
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

    private static boolean sameMultiblock(ServerLevel level, BlockPos pos, BlockPos controller) {
        BlockEntity be = level.getBlockEntity(pos);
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
    public boolean attachBlock(ServerLevel level, BlockPos pos) {
        if (pos.equals(getBlockPos()) || pos.equals(linkPos) || !isWithinRange(pos)) {
            return false;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null || be instanceof TransportNodeBlockEntity) {
            return false;
        }
        boolean item = ContainerAccess.hasItem(be);
        boolean fluid = ContainerAccess.hasFluid(be);
        boolean energy = ContainerAccess.hasEnergy(be);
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
    public boolean linkTo(ServerLevel level, BlockPos otherPos) {
        if (isLinked() || otherPos.equals(getBlockPos())) {
            return false;
        }
        BlockEntity otherEntity = level.getBlockEntity(otherPos);
        if (!(otherEntity instanceof TransportNodeBlockEntity)) {
            return false;
        }
        TransportNodeBlockEntity other = (TransportNodeBlockEntity) otherEntity;
        if (other.isLinked()) {
            return false;
        }

        UUID id = UUID.randomUUID();
        ResourceLocation dimension = level.dimension().location();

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

        if (level instanceof ServerLevel && targetPos != null && targetDim != null
                && targetDim.equals(((ServerLevel) level).dimension().location())) {
            ServerLevel serverLevel = (ServerLevel) level;
            BlockEntity target = serverLevel.getBlockEntity(targetPos);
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

    private static void writeStates(CompoundTag parent, String key, Map<BlockPos, NodeState> map) {
        CompoundTag stateTag = new CompoundTag();
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            BlockPos pos = entry.getKey();
            stateTag.putString(pos.getX() + "," + pos.getY() + "," + pos.getZ(), entry.getValue().name());
        }
        parent.put(key, stateTag);
    }

    private static void readStates(CompoundTag parent, String key, Map<BlockPos, NodeState> map) {
        map.clear();
        if (!parent.contains(key, 10)) {
            return;
        }
        CompoundTag stateTag = parent.getCompound(key);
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
    public CompoundTag save(CompoundTag tag) {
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
        CompoundTag stateTag = new CompoundTag();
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
        ListTag filterTag = new ListTag();
        for (String id : itemFilter) {
            filterTag.add(StringTag.valueOf(id));
        }
        tag.put(TAG_ITEM_FILTER, filterTag);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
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
        if (tag.contains(TAG_ITEM_FILTER, 9)) {
            ListTag filterTag = tag.getList(TAG_ITEM_FILTER, 8);
            for (int i = 0; i < filterTag.size() && itemFilter.size() < 9; i++) {
                itemFilter.add(filterTag.getString(i));
            }
        }
    }
}
