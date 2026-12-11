package com.bandybus.infwhat.transport;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.LongNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 1.16.5 Transport Node core: pair link, owner, per-block channel states and item filter. */
public class TransportNodeBlockEntity extends TileEntity implements ITickableTileEntity, INamedContainerProvider {

    private static final String TAG_OWNER = "Owner";
    private static final String TAG_LINK_POS = "LinkPos";
    private static final String TAG_LINK_DIM = "LinkDim";
    private static final String TAG_LINK_ID = "LinkId";
    private static final String TAG_STATES = "States";
    private static final String TAG_FLUID_STATES = "FluidStates";
    private static final String TAG_ENERGY_STATES = "EnergyStates";
    private static final String TAG_ITEM_FILTER = "ItemFilter";
    private static final String TAG_RADIUS = "Radius";
    private static final String TAG_FLUID_ENABLED = "FluidEnabled";
    private static final String TAG_ENERGY_ENABLED = "EnergyEnabled";
    private static final String TAG_VISUAL_ENABLED = "VisualEnabled";

    @Nullable
    private UUID owner;
    @Nullable
    private BlockPos linkPos;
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

    public TransportNodeBlockEntity() {
        super(com.bandybus.infwhat.block.entity.ModBlockEntities.TRANSPORT_NODE.get());
    }

    @Override
    public void tick() {
        if (level == null || level.isClientSide || !isLinked() || linkPos == null) {
            return;
        }
        if (worldPosition.compareTo(linkPos) >= 0 || level.getGameTime() % 10L != 0L) {
            return;
        }
        if (!(level instanceof ServerWorld)) {
            return;
        }
        ServerWorld serverWorld = (ServerWorld) level;
        TransportItemTransfer.tick(serverWorld, this);
        if (fluidEnabled) {
            TransportFluidTransfer.tick(serverWorld, this);
        }
        if (energyEnabled) {
            TransportEnergyTransfer.tick(serverWorld, this);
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

    public Map<BlockPos, NodeState> states() {
        return states;
    }

    public Map<BlockPos, NodeState> fluidStates() {
        return fluidStates;
    }

    public Map<BlockPos, NodeState> energyStates() {
        return energyStates;
    }

    public NodeState state(BlockPos pos) {
        return states.getOrDefault(pos, NodeState.NEUTRAL);
    }

    public void setState(BlockPos pos, NodeState state) {
        states.put(pos, state);
        setChanged();
    }

    public int radius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = Math.max(1, Math.min(16, radius));
        setChanged();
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

    public List<String> itemFilter() {
        return new ArrayList<>(itemFilter);
    }

    public void setItemFilter(List<String> filter) {
        itemFilter.clear();
        if (filter != null) {
            for (String id : filter) {
                if (id != null && !id.trim().isEmpty() && itemFilter.size() < 9) {
                    itemFilter.add(id);
                }
            }
        }
        setChanged();
    }

    public boolean isLinked() {
        return linkPos != null && linkId != null;
    }

    @Nullable
    public BlockPos linkPos() {
        return linkPos;
    }

    public boolean linkTo(ServerWorld world, BlockPos otherPos) {
        if (isLinked() || otherPos.equals(worldPosition)) {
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
        this.linkPos = otherPos;
        this.linkId = UUID.randomUUID();
        other.linkPos = worldPosition;
        other.linkId = this.linkId;
        setChanged();
        other.setChanged();
        return true;
    }

    public void unlink() {
        if (linkPos != null && level != null) {
            TileEntity other = level.getBlockEntity(linkPos);
            if (other instanceof TransportNodeBlockEntity) {
                ((TransportNodeBlockEntity) other).linkPos = null;
                ((TransportNodeBlockEntity) other).linkId = null;
                other.setChanged();
            }
        }
        linkPos = null;
        linkId = null;
        setChanged();
    }

    public void scanContainers(ServerWorld world) {
        Set<BlockPos> items = new HashSet<>();
        Set<BlockPos> fluids = new HashSet<>();
        Set<BlockPos> energy = new HashSet<>();
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = worldPosition.offset(dx, dy, dz);
                    if (pos.equals(worldPosition) || pos.equals(linkPos) || !level.isLoaded(pos)) {
                        continue;
                    }
                    TileEntity tile = level.getBlockEntity(pos);
                    if (tile == null || tile instanceof TransportNodeBlockEntity) {
                        continue;
                    }
                    if (tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).isPresent()) {
                        items.add(pos);
                    }
                    if (tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).isPresent()) {
                        fluids.add(pos);
                    }
                    if (tile.getCapability(CapabilityEnergy.ENERGY, null).isPresent()) {
                        energy.add(pos);
                    }
                }
            }
        }
        updateFound(states, items);
        updateFound(fluidStates, fluids);
        updateFound(energyStates, energy);
    }

    private static void updateFound(Map<BlockPos, NodeState> map, Set<BlockPos> found) {
        for (BlockPos pos : found) {
            if (!map.containsKey(pos)) {
                map.put(pos, NodeState.NEUTRAL);
            }
        }
        map.keySet().removeIf(pos -> !found.contains(pos));
    }

    public boolean canSend(Map<BlockPos, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.INPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    public boolean canReceive(Map<BlockPos, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.OUTPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    public void autoAssignIfBlocked(TransportNodeBlockEntity other) {
        autoAssign(states, other.states);
        if (fluidEnabled && other.fluidEnabled) {
            autoAssign(fluidStates, other.fluidStates);
        }
        if (energyEnabled && other.energyEnabled) {
            autoAssign(energyStates, other.energyStates);
        }
    }

    private static void autoAssign(Map<BlockPos, NodeState> first, Map<BlockPos, NodeState> second) {
        boolean valid = (canSendStatic(first) && canReceiveStatic(second))
                || (canSendStatic(second) && canReceiveStatic(first));
        if (!valid) {
            assignAll(first, NodeState.INPUT);
            assignAll(second, NodeState.OUTPUT);
        }
    }

    private static boolean canSendStatic(Map<BlockPos, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.INPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    private static boolean canReceiveStatic(Map<BlockPos, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.OUTPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    private static void assignAll(Map<BlockPos, NodeState> map, NodeState state) {
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            entry.setValue(state);
        }
    }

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

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        if (owner != null) {
            tag.putUUID(TAG_OWNER, owner);
        }
        if (linkPos != null && linkId != null) {
            tag.putLong(TAG_LINK_POS, linkPos.asLong());
            tag.putUUID(TAG_LINK_ID, linkId);
        }
        tag.putInt(TAG_RADIUS, radius);
        writeStates(tag, TAG_STATES, states);
        writeStates(tag, TAG_FLUID_STATES, fluidStates);
        writeStates(tag, TAG_ENERGY_STATES, energyStates);
        tag.putBoolean(TAG_FLUID_ENABLED, fluidEnabled);
        tag.putBoolean(TAG_ENERGY_ENABLED, energyEnabled);
        tag.putBoolean(TAG_VISUAL_ENABLED, visualEnabled);
        ListNBT filters = new ListNBT();
        for (String id : itemFilter) {
            filters.add(StringNBT.valueOf(id));
        }
        tag.put(TAG_ITEM_FILTER, filters);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        linkPos = tag.contains(TAG_LINK_POS) ? BlockPos.of(tag.getLong(TAG_LINK_POS)) : null;
        linkId = tag.hasUUID(TAG_LINK_ID) ? tag.getUUID(TAG_LINK_ID) : null;
        if (linkPos == null || linkId == null) {
            linkPos = null;
            linkId = null;
        }
        radius = tag.contains(TAG_RADIUS) ? tag.getInt(TAG_RADIUS) : 8;
        readStates(tag, TAG_STATES, states);
        readStates(tag, TAG_FLUID_STATES, fluidStates);
        readStates(tag, TAG_ENERGY_STATES, energyStates);
        fluidEnabled = tag.getBoolean(TAG_FLUID_ENABLED);
        energyEnabled = tag.getBoolean(TAG_ENERGY_ENABLED);
        visualEnabled = !tag.contains(TAG_VISUAL_ENABLED) || tag.getBoolean(TAG_VISUAL_ENABLED);
        itemFilter.clear();
        if (tag.contains(TAG_ITEM_FILTER, Constants.NBT.TAG_LIST)) {
            ListNBT filters = tag.getList(TAG_ITEM_FILTER, Constants.NBT.TAG_STRING);
            for (int i = 0; i < filters.size() && itemFilter.size() < 9; i++) {
                itemFilter.add(filters.getString(i));
            }
        }
    }

    private static void writeStates(CompoundNBT parent, String key, Map<BlockPos, NodeState> map) {
        CompoundNBT states = new CompoundNBT();
        for (Map.Entry<BlockPos, NodeState> entry : map.entrySet()) {
            BlockPos pos = entry.getKey();
            states.putString(pos.getX() + "," + pos.getY() + "," + pos.getZ(), entry.getValue().name());
        }
        parent.put(key, states);
    }

    private static void readStates(CompoundNBT parent, String key, Map<BlockPos, NodeState> map) {        map.clear();
        if (!parent.contains(key, Constants.NBT.TAG_COMPOUND)) {
            return;
        }
        CompoundNBT states = parent.getCompound(key);
        for (String stateKey : states.getAllKeys()) {
            String[] parts = stateKey.split(",");
            if (parts.length != 3) {
                continue;
            }
            try {
                BlockPos pos = new BlockPos(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                map.put(pos, NodeState.valueOf(states.getString(stateKey)));
            } catch (IllegalArgumentException ignored) {
                // Skip malformed entries.
            }
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TranslationTextComponent("screen.infwhat.transport_node");
    }

    @Nullable
    @Override
    public Container createMenu(int containerId, PlayerInventory inventory, PlayerEntity player) {
        return new com.bandybus.infwhat.menu.TransportNodeMenu(containerId, inventory, worldPosition);
    }
}
