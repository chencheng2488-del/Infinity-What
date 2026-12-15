package com.bandybus.infwhat.transport;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.ForgeDirection;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Transport Node tile entity (1.12.2 port of the 2.3.5 TransportNodeBlockEntity).
 *
 * <p>Owns the pair link, owner and the per-block state maps. Transfer is direct per endpoint;
 * there is no global buffer. The pair link stores the dimension id because 1.12.2 dimensions
 * are numeric rather than ResourceLocations.</p>
 */
public class TransportNodeTileEntity extends TileEntity {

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

        private UUID owner;
        private BlockPosLite linkPos;
        private Integer linkDim;
        private UUID linkId;
    private int radius = 8;
    private final Map<BlockPosLite, NodeState> states = new LinkedHashMap<BlockPosLite, NodeState>();
    private final Map<BlockPosLite, NodeState> fluidStates = new LinkedHashMap<BlockPosLite, NodeState>();
    private final Map<BlockPosLite, NodeState> energyStates = new LinkedHashMap<BlockPosLite, NodeState>();
    private final List<String> itemFilter = new ArrayList<String>();
    private boolean fluidEnabled;
    private boolean energyEnabled;
    private boolean visualEnabled = true;
    private int transferCursor;
    private int itemRate = 8;
    private int fluidRate = 1000;
    private int energyRate = 1000;
    private final Set<BlockPosLite> hiddenVisual = new HashSet<BlockPosLite>();
    private final Set<BlockPosLite> manualIgnored = new HashSet<BlockPosLite>();

    public TransportNodeTileEntity() {
    }

    /** 1.7.10 has no TileEntity#getWorld; callers use this helper. */
    public net.minecraft.world.World getWorld() {
        return this.worldObj;
    }

    /** 1.7.10 has no BlockPos; this returns the node position as a value object. */
    public BlockPosLite getPos() {
        return new BlockPosLite(this.xCoord, this.yCoord, this.zCoord);
    }

    // ------------------------------------------------------------------
    // Tick
    // ------------------------------------------------------------------

    public static void serverTick(WorldServer level, TransportNodeTileEntity node) {
        if (node.isLinked() && node.linkPos() != null
                && level.blockExists(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ())) {
            TileEntity otherEntity = level.getBlockTileEntity(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ());
            // Do not drop a saved link just because the partner tile entity is not
            // constructed yet during chunk loading. Only clear a link when the
            // partner exists and is demonstrably not our paired node.
            if (otherEntity instanceof TransportNodeTileEntity
                    && !node.isMutuallyLinked((TransportNodeTileEntity) otherEntity)) {
                node.unlink();
            }
        }
        if (level.getTotalWorldTime() % 200L == 0L) {
            node.scanContainers(level);
        }
        if (node.isLinked() && node.linkPos() != null
                && node.getPos().compareTo(node.linkPos()) < 0
                && level.getTotalWorldTime() % 10L == 0L) {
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
    public void updateEntity() {
        if (this.getWorld() == null || this.getWorld().isRemote) {
            return;
        }
        if (this.getWorld() instanceof WorldServer) {
            serverTick((WorldServer) this.getWorld(), this);
        }
    }

    // ------------------------------------------------------------------
    // Link / owner
    // ------------------------------------------------------------------

        public UUID owner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean isLinked() {
        return linkPos != null && linkDim != null && linkId != null;
    }

        public BlockPosLite linkPos() {
        return linkPos;
    }

        public Integer linkDim() {
        return linkDim;
    }

        public UUID linkId() {
        return linkId;
    }

    public boolean isMutuallyLinked(TransportNodeTileEntity other) {
        return isLinked() && other.isLinked()
                && linkPos.equals(other.getPos())
                && other.linkPos != null && other.linkPos.equals(getPos())
                && linkId != null && linkId.equals(other.linkId);
    }

    // ------------------------------------------------------------------
    // Range / state
    // ------------------------------------------------------------------

    public int radius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = Math.max(1, Math.min(16, radius));
        setChanged();
    }

    public Map<BlockPosLite, NodeState> states() {
        return states;
    }

    public NodeState stateAt(BlockPosLite pos) {
        NodeState state = states.get(pos);
        return state == null ? NodeState.NEUTRAL : state;
    }

    public void setState(BlockPosLite pos, NodeState state) {
        states.put(pos, state);
        if (fluidStates.containsKey(pos)) {
            fluidStates.put(pos, state);
        }
        if (energyStates.containsKey(pos)) {
            energyStates.put(pos, state);
        }
        setChanged();
    }

    public void removeState(BlockPosLite pos) {
        states.remove(pos);
        setChanged();
    }

    public Map<BlockPosLite, NodeState> fluidStates() {
        return fluidStates;
    }

    public Map<BlockPosLite, NodeState> energyStates() {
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

    public boolean isVisualHidden(BlockPosLite pos) {
        return hiddenVisual.contains(pos);
    }

    public void toggleVisualHidden(BlockPosLite pos) {
        if (!hiddenVisual.remove(pos)) {
            hiddenVisual.add(pos);
        }
        setChanged();
    }

    public List<String> itemFilter() {
        return Collections.unmodifiableList(new ArrayList<String>(itemFilter));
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

    private void setChanged() {
        // 1.6.4 has no TileEntity.markDirty; state is persisted with the chunk NBT.
    }

    // ------------------------------------------------------------------
    // Capability scan
    // ------------------------------------------------------------------

    /**
     * Create's fluid tank exposes a capability from every segment. The tank itself has one
     * controller block; dedupe by that position so one multiblock becomes one node entry.
     * Reflection keeps Create optional (no compile/runtime dependency). Create has no official
     * 1.12.2 build, so on this version the lookup normally finds no class and is inert.
     */
        public static BlockPosLite multiblockController(TileEntity be) {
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
                        TileEntity controllerTile = (TileEntity) controller;
                        return new BlockPosLite(controllerTile.xCoord, controllerTile.yCoord,
                                controllerTile.zCoord);
                    }
                    if (controller instanceof BlockPosLite) {
                        return (BlockPosLite) controller;
                    }
                } catch (NoSuchMethodException ignored) {
                    // Fall through to the older getController() accessor.
                }
                Object pos = tankClass.getMethod("getController").invoke(be);
                if (pos instanceof TileEntity) {
                    TileEntity posTile = (TileEntity) pos;
                    return new BlockPosLite(posTile.xCoord, posTile.yCoord, posTile.zCoord);
                }
                return pos instanceof BlockPosLite ? (BlockPosLite) pos : null;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                // Try the next class name.
            }
        }
        return null;
    }

    public void scanContainers(WorldServer level) {
        Set<BlockPosLite> foundItems = new HashSet<BlockPosLite>();
        Set<BlockPosLite> foundFluids = new HashSet<BlockPosLite>();
        Set<BlockPosLite> foundEnergy = new HashSet<BlockPosLite>();
        Set<BlockPosLite> foundAll = new HashSet<BlockPosLite>();
        Set<BlockPosLite> unloaded = new HashSet<BlockPosLite>();
        Set<BlockPosLite> createTankControllers = new HashSet<BlockPosLite>();
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPosLite pos = getPos().add(dx, dy, dz);
                    if (pos.equals(getPos()) || pos.equals(linkPos)) {
                        continue;
                    }
                    if (manualIgnored.contains(pos)) {
                        continue;
                    }
                    if (!level.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
                        unloaded.add(pos);
                        continue;
                    }
                    TileEntity be = level.getBlockTileEntity(pos.getX(), pos.getY(), pos.getZ());
                    if (be == null || be instanceof TransportNodeTileEntity) {
                        continue;
                    }
                    boolean item = be instanceof IInventory;
                    boolean fluid = be instanceof IFluidHandler;
                    boolean energy = false;
                    if (item) {
                        foundItems.add(pos);
                    }
                    if (fluid) {
                        BlockPosLite fluidPos = pos;
                        BlockPosLite tankController = multiblockController(be);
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
                        foundEnergy.add(pos);
                    }
                    if (item || fluid || energy) {
                        foundAll.add(pos);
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
    public void pruneMissing(WorldServer level) {
        boolean changed = removeMissing(states, level);
        changed |= removeMissing(fluidStates, level);
        changed |= removeMissing(energyStates, level);
        if (changed) {
            setChanged();
        }
    }

    private static boolean removeMissing(Map<BlockPosLite, NodeState> map, WorldServer level) {
        boolean changed = false;
        Iterator<BlockPosLite> iterator = map.keySet().iterator();
        while (iterator.hasNext()) {
            BlockPosLite pos = iterator.next();
            if (level.blockExists(pos.getX(), pos.getY(), pos.getZ())
                    && level.getBlockTileEntity(pos.getX(), pos.getY(), pos.getZ()) == null) {
                iterator.remove();
                changed = true;
            }
        }
        return changed;
    }

    public boolean isBlockConnected(BlockPosLite pos) {
        return states.containsKey(pos) || fluidStates.containsKey(pos)
                || energyStates.containsKey(pos);
    }

    /** True if this node already has this multiblock (any segment maps to its controller). */
    public boolean isMultiblockConnected(WorldServer level, BlockPosLite controller) {
        if (isBlockConnected(controller)) {
            return true;
        }
        for (BlockPosLite pos : states.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (BlockPosLite pos : fluidStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (BlockPosLite pos : energyStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameMultiblock(WorldServer level, BlockPosLite pos, BlockPosLite controller) {
        TileEntity be = level.getBlockTileEntity(pos.getX(), pos.getY(), pos.getZ());
        return be != null && controller.equals(multiblockController(be));
    }

    public boolean isWithinRange(BlockPosLite pos) {
        return Math.abs(pos.getX() - getPos().getX()) <= radius
                && Math.abs(pos.getY() - getPos().getY()) <= radius
                && Math.abs(pos.getZ() - getPos().getZ()) <= radius;
    }

    /**
     * Explicitly connects a supported block to this node. The block still has to be within
     * the node radius; the item/fluid/energy role is added as Neutral until the player edits it.
     */
    public boolean attachBlock(WorldServer level, BlockPosLite pos) {
        if (pos.equals(getPos()) || pos.equals(linkPos) || !isWithinRange(pos)) {
            return false;
        }
        TileEntity be = level.getBlockTileEntity(pos.getX(), pos.getY(), pos.getZ());
        if (be == null || be instanceof TransportNodeTileEntity) {
            return false;
        }
        boolean item = be instanceof IInventory;
        boolean fluid = be instanceof IFluidHandler;
        boolean energy = false;
        if (!item && !fluid && !energy) {
            return false;
        }
        manualIgnored.remove(pos);
        boolean changed = false;
        if (!states.containsKey(pos)) {
            states.put(pos, NodeState.NEUTRAL);
            changed = true;
        }
        if (fluid && !fluidStates.containsKey(pos)) {
            fluidStates.put(pos, NodeState.NEUTRAL);
            changed = true;
        }
        if (energy && !energyStates.containsKey(pos)) {
            energyStates.put(pos, NodeState.NEUTRAL);
            changed = true;
        }
        if (changed) {
            setChanged();
        }
        return changed;
    }

    /** Explicitly disconnects a block and remembers it until it is manually re-attached. */
    public void detachBlock(BlockPosLite pos) {
        boolean changed = states.remove(pos) != null;
        changed |= fluidStates.remove(pos) != null;
        changed |= energyStates.remove(pos) != null;
        changed |= hiddenVisual.remove(pos);
        changed |= manualIgnored.add(pos);
        if (changed) {
            setChanged();
        }
    }

    private static boolean updateFound(Map<BlockPosLite, NodeState> map, Set<BlockPosLite> found,
                                       Set<BlockPosLite> unloaded) {
        boolean changed = false;
        for (BlockPosLite pos : found) {
            if (!map.containsKey(pos)) {
                map.put(pos, NodeState.NEUTRAL);
                changed = true;
            }
        }
        // An unloaded chunk is unknown, not proof that the block was removed.
        Iterator<BlockPosLite> iterator = map.keySet().iterator();
        while (iterator.hasNext()) {
            BlockPosLite pos = iterator.next();
            if (!found.contains(pos) && !unloaded.contains(pos)) {
                iterator.remove();
                changed = true;
            }
        }
        return changed;
    }

    // ------------------------------------------------------------------
    // Direction helpers
    // ------------------------------------------------------------------

    public boolean canSend() {
        return canSend(states);
    }

    public boolean canReceive() {
        return canReceive(states);
    }

    public boolean hasMixed() {
        return hasMixed(states);
    }

    public boolean canSend(Map<BlockPosLite, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.INPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    public boolean canReceive(Map<BlockPosLite, NodeState> map) {
        for (NodeState state : map.values()) {
            if (state == NodeState.OUTPUT || state == NodeState.MIXED) {
                return true;
            }
        }
        return false;
    }

    public boolean hasMixed(Map<BlockPosLite, NodeState> map) {
        return map.containsValue(NodeState.MIXED);
    }

    /**
     * Auto-assigns directions when a pair is linked. Channels that are enabled later use
     * their matching method below so their endpoints do not remain Neutral forever.
     */
    public void autoAssignIfBlocked(TransportNodeTileEntity second) {
        autoAssignChannel(second, states, second.states);
        if (fluidEnabled && second.fluidEnabled) {
            autoAssignChannel(second, fluidStates, second.fluidStates);
        }
        if (energyEnabled && second.energyEnabled) {
            autoAssignChannel(second, energyStates, second.energyStates);
        }
    }

    public void autoAssignFluidIfBlocked(TransportNodeTileEntity second) {
        if (fluidEnabled && second.fluidEnabled) {
            autoAssignChannel(second, fluidStates, second.fluidStates);
        }
    }

    public void autoAssignEnergyIfBlocked(TransportNodeTileEntity second) {
        if (energyEnabled && second.energyEnabled) {
            autoAssignChannel(second, energyStates, second.energyStates);
        }
    }

    private void autoAssignChannel(TransportNodeTileEntity secondNode,
                                   Map<BlockPosLite, NodeState> first,
                                   Map<BlockPosLite, NodeState> second) {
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

    private static void copyDirections(TransportNodeTileEntity owner,
                                       Map<BlockPosLite, NodeState> channelStates) {
        for (BlockPosLite pos : channelStates.keySet()) {
            NodeState ownerState = owner.states.get(pos);
            channelStates.put(pos, ownerState == null ? NodeState.NEUTRAL : ownerState);
        }
    }

    private static void assignAll(TransportNodeTileEntity owner,
                                  Map<BlockPosLite, NodeState> map, NodeState state) {
        for (BlockPosLite pos : map.keySet()) {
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

    private static void reverse(Map<BlockPosLite, NodeState> map) {
        for (Map.Entry<BlockPosLite, NodeState> entry : map.entrySet()) {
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
    public boolean linkTo(WorldServer level, BlockPosLite otherPos) {
        if (isLinked() || otherPos.equals(getPos())) {
            return false;
        }
        TileEntity otherEntity = level.getBlockTileEntity(otherPos.getX(), otherPos.getY(), otherPos.getZ());
        if (!(otherEntity instanceof TransportNodeTileEntity)) {
            return false;
        }
        TransportNodeTileEntity other = (TransportNodeTileEntity) otherEntity;
        if (other.isLinked()) {
            return false;
        }

        UUID id = UUID.randomUUID();
        Integer dimension = Integer.valueOf(level.provider.dimensionId);

        this.linkPos = otherPos;
        this.linkDim = dimension;
        this.linkId = id;
        this.setChanged();

        other.linkPos = getPos();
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
        BlockPosLite targetPos = linkPos;
        Integer targetDim = linkDim;
        UUID id = linkId;

        this.linkPos = null;
        this.linkDim = null;
        this.linkId = null;
        this.setChanged();

        if (this.getWorld() instanceof WorldServer && targetPos != null && targetDim != null
                && targetDim.intValue() == ((WorldServer) this.getWorld()).provider.dimensionId) {
            WorldServer serverLevel = (WorldServer) this.getWorld();
            TileEntity target = serverLevel.getBlockTileEntity(targetPos.getX(), targetPos.getY(), targetPos.getZ());
            if (target instanceof TransportNodeTileEntity && id != null
                    && id.equals(((TransportNodeTileEntity) target).linkId)) {
                TransportNodeTileEntity other = (TransportNodeTileEntity) target;
                other.linkPos = null;
                other.linkDim = null;
                other.linkId = null;
                other.setChanged();
            }
        }
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    private static void writeStates(NBTTagCompound parent, String key,
                                    Map<BlockPosLite, NodeState> map) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPosLite, NodeState> entry : map.entrySet()) {
            BlockPosLite pos = entry.getKey();
            if (pos == null || entry.getValue() == null) {
                continue;
            }
            list.appendTag(new NBTTagString(pos.getX() + "," + pos.getY() + "," + pos.getZ()
                    + "=" + entry.getValue().name()));
        }
        parent.setTag(key, list);
    }

    private static void readStates(NBTTagCompound parent, String key,
                                   Map<BlockPosLite, NodeState> map) {
        map.clear();
        if (!parent.hasKey(key)) {
            return;
        }
        NBTTagList list = parent.getTagList(key);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTBase base = list.tagAt(i);
            if (!(base instanceof NBTTagString)) {
                continue;
            }
            String entry = ((NBTTagString) base).data;
            int separator = entry.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String[] parts = entry.substring(0, separator).split(",");
            if (parts.length != 3) {
                continue;
            }
            try {
                BlockPosLite pos = new BlockPosLite(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                map.put(pos, NodeState.valueOf(entry.substring(separator + 1)));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed entries.
            }
        }
    }

    private static NBTTagList longList(Set<BlockPosLite> positions) {
        NBTTagList list = new NBTTagList();
        for (BlockPosLite pos : positions) {
            if (pos != null) {
                list.appendTag(new NBTTagString(Long.toString(pos.toLong())));
            }
        }
        return list;
    }

    private static void readLongList(NBTTagCompound tag, String key, Set<BlockPosLite> target) {
        target.clear();
        NBTTagList list = tag.getTagList(key);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTBase base = list.tagAt(i);
            if (!(base instanceof NBTTagString)) {
                continue;
            }
            try {
                target.add(BlockPosLite.fromLong(Long.parseLong(
                        ((NBTTagString) base).data)));
            } catch (NumberFormatException ignored) {
                // Ignore malformed entries.
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setString(TAG_OWNER, owner.toString());
        }
        if (isLinked()) {
            tag.setLong(TAG_LINK_POS, linkPos.toLong());
            tag.setInteger(TAG_LINK_DIM, linkDim.intValue());
            tag.setString(TAG_LINK_ID, linkId.toString());
        }
        tag.setInteger(TAG_RADIUS, radius);
        writeStates(tag, TAG_STATES, states);
        writeStates(tag, TAG_FLUID_STATES, fluidStates);
        writeStates(tag, TAG_ENERGY_STATES, energyStates);
        tag.setBoolean(TAG_FLUID_ENABLED, fluidEnabled);
        tag.setBoolean(TAG_ENERGY_ENABLED, energyEnabled);
        tag.setBoolean(TAG_VISUAL_ENABLED, visualEnabled);
        tag.setInteger(TAG_ITEM_RATE, itemRate);
        tag.setInteger(TAG_FLUID_RATE, fluidRate);
        tag.setInteger(TAG_ENERGY_RATE, energyRate);
        tag.setTag(TAG_HIDDEN, longList(hiddenVisual));
        tag.setTag(TAG_MANUAL_IGNORED, longList(manualIgnored));
        NBTTagList filterTag = new NBTTagList();
        for (String id : itemFilter) {
            if (id != null) {
                filterTag.appendTag(new NBTTagString(id));
            }
        }
        tag.setTag(TAG_ITEM_FILTER, filterTag);
    }

    private static UUID readUuid(NBTTagCompound tag, String key) {
        if (!tag.hasKey(key)) {
            return null;
        }
        try {
            return UUID.fromString(tag.getString(key));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = readUuid(tag, TAG_OWNER);
        linkPos = tag.hasKey(TAG_LINK_POS)
                ? BlockPosLite.fromLong(tag.getLong(TAG_LINK_POS)) : null;
        linkDim = tag.hasKey(TAG_LINK_DIM) ? Integer.valueOf(tag.getInteger(TAG_LINK_DIM)) : null;
        linkId = readUuid(tag, TAG_LINK_ID);
        if (linkPos == null || linkDim == null || linkId == null) {
            linkPos = null;
            linkDim = null;
            linkId = null;
        }
        radius = Math.max(1, Math.min(16, tag.hasKey(TAG_RADIUS) ? tag.getInteger(TAG_RADIUS) : 8));
        readStates(tag, TAG_STATES, states);
        readStates(tag, TAG_FLUID_STATES, fluidStates);
        readStates(tag, TAG_ENERGY_STATES, energyStates);
        fluidEnabled = tag.getBoolean(TAG_FLUID_ENABLED);
        energyEnabled = tag.getBoolean(TAG_ENERGY_ENABLED);
        visualEnabled = !tag.hasKey(TAG_VISUAL_ENABLED) || tag.getBoolean(TAG_VISUAL_ENABLED);
        itemRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportItemRate(),
                tag.hasKey(TAG_ITEM_RATE) ? tag.getInteger(TAG_ITEM_RATE) : 8));
        fluidRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportFluidRate(),
                tag.hasKey(TAG_FLUID_RATE) ? tag.getInteger(TAG_FLUID_RATE) : 1000));
        energyRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportEnergyRate(),
                tag.hasKey(TAG_ENERGY_RATE) ? tag.getInteger(TAG_ENERGY_RATE) : 1000));
        readLongList(tag, TAG_HIDDEN, hiddenVisual);
        readLongList(tag, TAG_MANUAL_IGNORED, manualIgnored);
        itemFilter.clear();
        if (tag.hasKey(TAG_ITEM_FILTER)) {
            NBTTagList filterTag = tag.getTagList(TAG_ITEM_FILTER);
            for (int i = 0; i < filterTag.tagCount() && itemFilter.size() < 9; i++) {
                NBTBase base = filterTag.tagAt(i);
                if (base instanceof NBTTagString) {
                    String id = ((NBTTagString) base).data;
                    if (id != null) {
                        itemFilter.add(id);
                    }
                }
            }
        }
    }
}
