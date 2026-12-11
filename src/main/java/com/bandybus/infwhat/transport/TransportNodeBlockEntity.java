package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 0 Transport Node block entity.
 *
 * <p>Owns the pair link, owner and the per-block state map. Item transfer and range scanning
 * are added in later phases; this class deliberately contains no fake transfer logic.</p>
 */
public class TransportNodeBlockEntity extends BlockEntity {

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
    private final Set<BlockPos> hiddenVisual = new HashSet<>();

    public TransportNodeBlockEntity(BlockPos pos, BlockState state) {
        super(com.bandybus.infwhat.block.entity.ModBlockEntities.TRANSPORT_NODE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  TransportNodeBlockEntity node) {
        if (level instanceof ServerLevel serverLevel && node.isLinked()
                && node.getBlockPos().compareTo(node.linkPos()) < 0
                && serverLevel.getGameTime() % 10L == 0L) {
            TransportItemTransfer.tick(serverLevel, node);
            if (node.fluidEnabled()) {
                TransportFluidTransfer.tick(serverLevel, node);
            }
            if (node.energyEnabled()) {
                TransportEnergyTransfer.tick(serverLevel, node);
            }
        }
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
        return List.copyOf(itemFilter);
    }

    public void setItemFilter(List<String> filter) {
        itemFilter.clear();
        if (filter != null) {
            filter.stream().filter(s -> s != null && !s.isBlank()).limit(9).forEach(itemFilter::add);
        }
        setChanged();
    }

    /**
     * Scans the configured cube for item containers and updates the connected block map.
     * Existing per-block states are preserved; new containers start Neutral; invalid
     * containers are removed. Only loaded chunks are touched.
     */
    public void scanContainers(ServerLevel level) {
        Set<BlockPos> foundItems = new HashSet<>();
        Set<BlockPos> foundFluids = new HashSet<>();
        Set<BlockPos> foundEnergy = new HashSet<>();
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = getBlockPos().offset(dx, dy, dz);
                    if (pos.equals(getBlockPos()) || pos.equals(linkPos)) {
                        continue;
                    }
                    if (!level.isLoaded(pos)) {
                        continue;
                    }
                    BlockEntity be = level.getBlockEntity(pos);
                    if (be == null || be instanceof TransportNodeBlockEntity) {
                        continue;
                    }
                    if (be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent()) {
                        foundItems.add(pos.immutable());
                    }
                    if (be.getCapability(ForgeCapabilities.FLUID_HANDLER, null).isPresent()) {
                        foundFluids.add(pos.immutable());
                    }
                    if (be.getCapability(ForgeCapabilities.ENERGY, null).isPresent()) {
                        foundEnergy.add(pos.immutable());
                    }
                }
            }
        }

        boolean changed = updateFound(states, foundItems);
        changed |= updateFound(fluidStates, foundFluids);
        changed |= updateFound(energyStates, foundEnergy);
        if (changed) {
            setChanged();
        }
    }

    private static boolean updateFound(Map<BlockPos, NodeState> map, Set<BlockPos> found) {
        boolean changed = false;
        for (BlockPos pos : found) {
            if (!map.containsKey(pos)) {
                map.put(pos, NodeState.NEUTRAL);
                changed = true;
            }
        }
        if (map.keySet().removeIf(pos -> !found.contains(pos))) {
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
     * Auto-assignment at link time only. If neither direction can flow, every block on the
     * first node becomes Input and every block on the second becomes Output. Mixed states are
     * never overwritten.
     */
    public void autoAssignIfBlocked(TransportNodeBlockEntity second) {
        autoAssignChannel(states, second.states);
        if (fluidEnabled && second.fluidEnabled) {
            autoAssignChannel(fluidStates, second.fluidStates);
        }
        if (energyEnabled && second.energyEnabled) {
            autoAssignChannel(energyStates, second.energyStates);
        }
    }

    private void autoAssignChannel(Map<BlockPos, NodeState> first,
                                   Map<BlockPos, NodeState> second) {
        if (hasMixed(first) || hasMixed(second)) {
            return;
        }
        boolean valid = (canSend(first) && canReceive(second))
                || (canSend(second) && canReceive(first));
        if (!valid) {
            assignAll(first, NodeState.INPUT);
            assignAll(second, NodeState.OUTPUT);
        }
    }

    private static void assignAll(Map<BlockPos, NodeState> map, NodeState state) {
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            entry.setValue(state);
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
        assignAll(states, state);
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
        if (!(otherEntity instanceof TransportNodeBlockEntity other) || other.isLinked()) {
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

        if (level instanceof ServerLevel serverLevel && targetPos != null && targetDim != null
                && targetDim.equals(serverLevel.dimension().location())) {
            BlockEntity target = serverLevel.getBlockEntity(targetPos);
            if (target instanceof TransportNodeBlockEntity other && id != null && id.equals(other.linkId)) {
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
        if (!parent.contains(key, Tag.TAG_COMPOUND)) {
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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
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
        tag.putLongArray(TAG_HIDDEN, hiddenVisual.stream().mapToLong(BlockPos::asLong).toArray());
        net.minecraft.nbt.ListTag filterTag = new net.minecraft.nbt.ListTag();
        for (String id : itemFilter) {
            filterTag.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        tag.put(TAG_ITEM_FILTER, filterTag);
    }

    @Override
    public void load(CompoundTag tag) {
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
        radius = tag.contains(TAG_RADIUS) ? tag.getInt(TAG_RADIUS) : 8;
        readStates(tag, TAG_STATES, states);
        readStates(tag, TAG_FLUID_STATES, fluidStates);
        readStates(tag, TAG_ENERGY_STATES, energyStates);
        fluidEnabled = tag.getBoolean(TAG_FLUID_ENABLED);
        energyEnabled = tag.getBoolean(TAG_ENERGY_ENABLED);
        visualEnabled = !tag.contains(TAG_VISUAL_ENABLED) || tag.getBoolean(TAG_VISUAL_ENABLED);
        hiddenVisual.clear();
        for (long packed : tag.getLongArray(TAG_HIDDEN)) {
            hiddenVisual.add(BlockPos.of(packed));
        }
        itemFilter.clear();
        if (tag.contains(TAG_ITEM_FILTER, Tag.TAG_LIST)) {
            net.minecraft.nbt.ListTag filterTag = tag.getList(TAG_ITEM_FILTER, Tag.TAG_STRING);
            for (int i = 0; i < filterTag.size() && itemFilter.size() < 9; i++) {
                itemFilter.add(filterTag.getString(i));
            }
        }
    }
}
