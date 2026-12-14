package com.bandybus.infwhat.transport;

import com.bandybus.infwhat.block.entity.ModBlockEntities;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.TransportNodeMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2487;
import net.minecraft.class_2499;
import net.minecraft.class_2519;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_3000;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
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
public class TransportNodeBlockEntity extends class_2586
        implements ExtendedScreenHandlerFactory, class_3000 {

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
    private class_2338 linkPos;
    @Nullable
    private class_2960 linkDim;
    @Nullable
    private UUID linkId;
    private int radius = 8;
    private final Map<class_2338, NodeState> states = new LinkedHashMap<>();
    private final Map<class_2338, NodeState> fluidStates = new LinkedHashMap<>();
    private final Map<class_2338, NodeState> energyStates = new LinkedHashMap<>();
    private final List<String> itemFilter = new ArrayList<>();
    private boolean fluidEnabled;
    private boolean energyEnabled;
    private boolean visualEnabled = true;
    private int transferCursor;
    private int itemRate = 8;
    private int fluidRate = 1000;
    private int energyRate = 1000;
    private final Set<class_2338> hiddenVisual = new HashSet<>();
    private final Set<class_2338> manualIgnored = new HashSet<>();

    public TransportNodeBlockEntity() {
        super(ModBlockEntities.TRANSPORT_NODE);
    }

    @Override
    public void method_16896() {
        if (this.field_11863 == null || this.field_11863.field_9236) {
            return;
        }
        serverTick(this.field_11863, this.field_11867, this.method_11010(), this);
    }

    public static void serverTick(class_1937 level, class_2338 pos, class_2680 state,
                                  TransportNodeBlockEntity node) {
        if (!(level instanceof class_3218)) {
            return;
        }
        class_3218 serverLevel = (class_3218) level;
        if (node.isLinked() && node.linkPos() != null && serverLevel.method_8477(node.linkPos())) {
            class_2586 linked = serverLevel.method_8321(node.linkPos());
            if (!(linked instanceof TransportNodeBlockEntity)
                    || !node.isMutuallyLinked((TransportNodeBlockEntity) linked)) {
                node.unlink();
            }
        }
        if (serverLevel.method_8510() % 200L == 0L) {
            node.scanContainers(serverLevel);
        }
        if (node.isLinked() && node.method_11016().method_10265(node.linkPos()) < 0
                && serverLevel.method_8510() % 10L == 0L) {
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
    public class_2561 method_5476() {
        return new class_2588("screen.infwhat.transport_node");
    }

    @Override
    public void writeScreenOpeningData(class_3222 player, class_2540 buffer) {
        buffer.method_10807(this.field_11867);
    }

    @Override
    public class_1703 createMenu(int containerId, class_1661 inventory, class_1657 player) {
        return new TransportNodeMenu(containerId, inventory, this.field_11867);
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
        method_5431();
    }

    public boolean isLinked() {
        return linkPos != null && linkDim != null && linkId != null;
    }

    @Nullable
    public class_2338 linkPos() {
        return linkPos;
    }

    @Nullable
    public class_2960 linkDim() {
        return linkDim;
    }

    @Nullable
    public UUID linkId() {
        return linkId;
    }

    public boolean isMutuallyLinked(TransportNodeBlockEntity other) {
        return isLinked() && other.isLinked()
                && linkPos.equals(other.method_11016())
                && other.linkPos != null && other.linkPos.equals(method_11016())
                && linkId != null && linkId.equals(other.linkId);
    }

    public int radius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = Math.max(1, Math.min(16, radius));
        method_5431();
    }

    public Map<class_2338, NodeState> states() {
        return states;
    }

    public NodeState stateAt(class_2338 pos) {
        return states.getOrDefault(pos, NodeState.NEUTRAL);
    }

    public void setState(class_2338 pos, NodeState state) {
        states.put(pos.method_10062(), state);
        if (fluidStates.containsKey(pos)) {
            fluidStates.put(pos.method_10062(), state);
        }
        if (energyStates.containsKey(pos)) {
            energyStates.put(pos.method_10062(), state);
        }
        method_5431();
    }

    public void removeState(class_2338 pos) {
        states.remove(pos);
        method_5431();
    }

    public Map<class_2338, NodeState> fluidStates() {
        return fluidStates;
    }

    public Map<class_2338, NodeState> energyStates() {
        return energyStates;
    }

    public boolean fluidEnabled() {
        return fluidEnabled;
    }

    public void setFluidEnabled(boolean enabled) {
        this.fluidEnabled = enabled;
        method_5431();
    }

    public boolean energyEnabled() {
        return energyEnabled;
    }

    public void setEnergyEnabled(boolean enabled) {
        // No energy API exists for Fabric 1.16.5; keep the channel disabled.
        this.energyEnabled = enabled && EnergyAccess.AVAILABLE;
        method_5431();
    }

    public boolean visualEnabled() {
        return visualEnabled;
    }

    public void setVisualEnabled(boolean enabled) {
        this.visualEnabled = enabled;
        method_5431();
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
        method_5431();
    }

    public int fluidRate() {
        return fluidRate;
    }

    public void setFluidRate(int rate) {
        this.fluidRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportFluidRate(), rate));
        method_5431();
    }

    public int energyRate() {
        return energyRate;
    }

    public void setEnergyRate(int rate) {
        this.energyRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportEnergyRate(), rate));
        method_5431();
    }

    public boolean isVisualHidden(class_2338 pos) {
        return hiddenVisual.contains(pos);
    }

    public void toggleVisualHidden(class_2338 pos) {
        if (!hiddenVisual.remove(pos)) {
            hiddenVisual.add(pos.method_10062());
        }
        method_5431();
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
        method_5431();
    }

    /**
     * Create's fluid tank exposes a storage from every segment. The tank itself has one
     * controller block; dedupe by that position so one multiblock becomes one node entry.
     * Reflection keeps Create optional (no compile/runtime dependency).
     */
    @Nullable
    public static class_2338 multiblockController(class_2586 be) {
        try {
            Class<?> tankClass = Class.forName(
                    "com.simibubi.create.content.fluids.tank.FluidTankBlockEntity");
            if (!tankClass.isInstance(be)) {
                return null;
            }
            Object controller = tankClass.getMethod("getControllerBE").invoke(be);
            if (controller instanceof class_2586) {
                return ((class_2586) controller).method_11016();
            }
            Object pos = tankClass.getMethod("getController").invoke(be);
            return pos instanceof class_2338 ? (class_2338) pos : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    /**
     * Scans the configured cube for item/fluid/energy containers and updates the connected
     * block map. Existing per-block states are preserved; new containers start Neutral;
     * invalid containers are removed. Only loaded chunks are touched.
     */
    public void scanContainers(class_3218 level) {
        Set<class_2338> foundItems = new HashSet<>();
        Set<class_2338> foundFluids = new HashSet<>();
        Set<class_2338> foundEnergy = new HashSet<>();
        Set<class_2338> foundAll = new HashSet<>();
        Set<class_2338> unloaded = new HashSet<>();
        Set<class_2338> createTankControllers = new HashSet<>();
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    class_2338 pos = method_11016().method_10069(dx, dy, dz);
                    if (pos.equals(method_11016()) || pos.equals(linkPos)) {
                        continue;
                    }
                    if (manualIgnored.contains(pos)) {
                        continue;
                    }
                    if (!level.method_8477(pos)) {
                        unloaded.add(pos.method_10062());
                        continue;
                    }
                    class_2586 be = level.method_8321(pos);
                    if (be == null || be instanceof TransportNodeBlockEntity) {
                        continue;
                    }
                    boolean item = ContainerAccess.hasItem(be);
                    boolean fluid = ContainerAccess.hasFluid(be);
                    boolean energy = ContainerAccess.hasEnergy(be);
                    if (item) {
                        foundItems.add(pos.method_10062());
                    }
                    if (fluid) {
                        class_2338 fluidPos = pos.method_10062();
                        class_2338 tankController = multiblockController(be);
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
                        foundEnergy.add(pos.method_10062());
                    }
                    if (item || fluid || energy) {
                        foundAll.add(pos.method_10062());
                    }
                }
            }
        }

        boolean changed = updateFound(states, foundAll, unloaded);
        changed |= updateFound(fluidStates, foundFluids, unloaded);
        changed |= updateFound(energyStates, foundEnergy, unloaded);
        if (changed) {
            method_5431();
        }
    }

    /** Cheap request-time cleanup: only remove entries whose chunk is loaded and block is gone. */
    public void pruneMissing(class_3218 level) {
        boolean changed = states.keySet().removeIf(pos -> level.method_8477(pos) && level.method_8321(pos) == null);
        changed |= fluidStates.keySet().removeIf(pos -> level.method_8477(pos) && level.method_8321(pos) == null);
        changed |= energyStates.keySet().removeIf(pos -> level.method_8477(pos) && level.method_8321(pos) == null);
        if (changed) {
            method_5431();
        }
    }

    public boolean isBlockConnected(class_2338 pos) {
        return states.containsKey(pos) || fluidStates.containsKey(pos) || energyStates.containsKey(pos);
    }

    /** True if this node already has this multiblock (any segment maps to its controller). */
    public boolean isMultiblockConnected(class_3218 level, class_2338 controller) {
        if (isBlockConnected(controller)) {
            return true;
        }
        for (class_2338 pos : states.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (class_2338 pos : fluidStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        for (class_2338 pos : energyStates.keySet()) {
            if (sameMultiblock(level, pos, controller)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameMultiblock(class_3218 level, class_2338 pos, class_2338 controller) {
        class_2586 be = level.method_8321(pos);
        return be != null && controller.equals(multiblockController(be));
    }

    public boolean isWithinRange(class_2338 pos) {
        return Math.abs(pos.method_10263() - method_11016().method_10263()) <= radius
                && Math.abs(pos.method_10264() - method_11016().method_10264()) <= radius
                && Math.abs(pos.method_10260() - method_11016().method_10260()) <= radius;
    }

    /**
     * Explicitly connects a supported block to this node. The block still has to be within
     * the node radius; the item/fluid/energy role is added as Neutral until the player edits it.
     */
    public boolean attachBlock(class_3218 level, class_2338 pos) {
        if (pos.equals(method_11016()) || pos.equals(linkPos) || !isWithinRange(pos)) {
            return false;
        }
        class_2586 be = level.method_8321(pos);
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
            states.put(pos.method_10062(), NodeState.NEUTRAL);
            changed = true;
        }
        if (fluid && !fluidStates.containsKey(pos)) {
            fluidStates.put(pos.method_10062(), NodeState.NEUTRAL);
            changed = true;
        }
        if (energy && !energyStates.containsKey(pos)) {
            energyStates.put(pos.method_10062(), NodeState.NEUTRAL);
            changed = true;
        }
        if (changed) {
            method_5431();
        }
        return changed;
    }

    /** Explicitly disconnects a block and remembers it until it is manually re-attached. */
    public void detachBlock(class_2338 pos) {
        boolean changed = states.remove(pos) != null;
        changed |= fluidStates.remove(pos) != null;
        changed |= energyStates.remove(pos) != null;
        changed |= hiddenVisual.remove(pos);
        changed |= manualIgnored.add(pos.method_10062());
        if (changed) {
            method_5431();
        }
    }

    private static boolean updateFound(Map<class_2338, NodeState> map, Set<class_2338> found,
                                       Set<class_2338> unloaded) {
        boolean changed = false;
        for (class_2338 pos : found) {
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

    public boolean canSend(Map<class_2338, NodeState> map) {
        return map.values().stream().anyMatch(s -> s == NodeState.INPUT || s == NodeState.MIXED);
    }

    public boolean canReceive(Map<class_2338, NodeState> map) {
        return map.values().stream().anyMatch(s -> s == NodeState.OUTPUT || s == NodeState.MIXED);
    }

    public boolean hasMixed(Map<class_2338, NodeState> map) {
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
                                   Map<class_2338, NodeState> first,
                                   Map<class_2338, NodeState> second) {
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
                method_5431();
                secondNode.method_5431();
                return;
            }
            if (first != states && (hasMixed(states) || secondNode.hasMixed(secondNode.states))) {
                return;
            }
            assignAll(this, first, NodeState.INPUT);
            assignAll(secondNode, second, NodeState.OUTPUT);
            method_5431();
            secondNode.method_5431();
        }
    }

    private static void copyDirections(TransportNodeBlockEntity owner,
                                       Map<class_2338, NodeState> channelStates) {
        for (class_2338 pos : channelStates.keySet()) {
            channelStates.put(pos, owner.states.getOrDefault(pos, NodeState.NEUTRAL));
        }
    }

    private static void assignAll(TransportNodeBlockEntity owner,
                                  Map<class_2338, NodeState> map, NodeState state) {
        for (class_2338 pos : map.keySet()) {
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
        method_5431();
    }

    private static void reverse(Map<class_2338, NodeState> map) {
        for (Map.Entry<class_2338, NodeState> entry : map.entrySet()) {
            entry.setValue(entry.getValue().reversed());
        }
    }

    public void assignAll(NodeState state) {
        assignAll(this, states, state);
        method_5431();
    }

    /**
     * Links this node to another node in the same dimension.
     *
     * <p>Pair distance is intentionally unbounded; both chunks must be loaded for transfer.</p>
     */
    public boolean linkTo(class_3218 level, class_2338 otherPos) {
        if (isLinked() || otherPos.equals(method_11016())) {
            return false;
        }
        class_2586 otherEntity = level.method_8321(otherPos);
        if (!(otherEntity instanceof TransportNodeBlockEntity)) {
            return false;
        }
        TransportNodeBlockEntity other = (TransportNodeBlockEntity) otherEntity;
        if (other.isLinked()) {
            return false;
        }

        UUID id = UUID.randomUUID();
        class_2960 dimension = level.method_27983().method_29177();

        this.linkPos = otherPos.method_10062();
        this.linkDim = dimension;
        this.linkId = id;
        this.method_5431();

        other.linkPos = method_11016().method_10062();
        other.linkDim = dimension;
        other.linkId = id;
        other.method_5431();
        return true;
    }

    /** Clears the pair link on both sides if the other node is still loaded. */
    public void unlink() {
        if (!isLinked()) {
            return;
        }
        class_2338 targetPos = linkPos;
        class_2960 targetDim = linkDim;
        UUID id = linkId;

        this.linkPos = null;
        this.linkDim = null;
        this.linkId = null;
        this.method_5431();

        if (field_11863 instanceof class_3218 && targetPos != null && targetDim != null
                && targetDim.equals(((class_3218) field_11863).method_27983().method_29177())) {
            class_3218 serverLevel = (class_3218) field_11863;
            class_2586 target = serverLevel.method_8321(targetPos);
            if (target instanceof TransportNodeBlockEntity && id != null
                    && id.equals(((TransportNodeBlockEntity) target).linkId)) {
                TransportNodeBlockEntity other = (TransportNodeBlockEntity) target;
                other.linkPos = null;
                other.linkDim = null;
                other.linkId = null;
                other.method_5431();
            }
        }
    }

    private static void writeStates(class_2487 parent, String key, Map<class_2338, NodeState> map) {
        class_2487 stateTag = new class_2487();
        for (Map.Entry<class_2338, NodeState> entry : map.entrySet()) {
            class_2338 pos = entry.getKey();
            stateTag.method_10582(pos.method_10263() + "," + pos.method_10264() + "," + pos.method_10260(), entry.getValue().name());
        }
        parent.method_10566(key, stateTag);
    }

    private static void readStates(class_2487 parent, String key, Map<class_2338, NodeState> map) {
        map.clear();
        if (!parent.method_10573(key, 10)) {
            return;
        }
        class_2487 stateTag = parent.method_10562(key);
        for (String stateKey : stateTag.method_10541()) {
            String[] parts = stateKey.split(",");
            if (parts.length != 3) {
                continue;
            }
            try {
                class_2338 pos = new class_2338(Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                map.put(pos, NodeState.valueOf(stateTag.method_10558(stateKey)));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed entries.
            }
        }
    }

    @Override
    public class_2487 method_11007(class_2487 tag) {
        super.method_11007(tag);
        if (owner != null) {
            tag.method_25927(TAG_OWNER, owner);
        }
        if (isLinked()) {
            tag.method_10544(TAG_LINK_POS, linkPos.method_10063());
            tag.method_10582(TAG_LINK_DIM, linkDim.toString());
            tag.method_25927(TAG_LINK_ID, linkId);
        }
        tag.method_10569(TAG_RADIUS, radius);
        class_2487 stateTag = new class_2487();
        for (Map.Entry<class_2338, NodeState> entry : states.entrySet()) {
            class_2338 pos = entry.getKey();
            stateTag.method_10582(pos.method_10263() + "," + pos.method_10264() + "," + pos.method_10260(), entry.getValue().name());
        }
        tag.method_10566(TAG_STATES, stateTag);
        writeStates(tag, TAG_FLUID_STATES, fluidStates);
        writeStates(tag, TAG_ENERGY_STATES, energyStates);
        tag.method_10556(TAG_FLUID_ENABLED, fluidEnabled);
        tag.method_10556(TAG_ENERGY_ENABLED, energyEnabled);
        tag.method_10556(TAG_VISUAL_ENABLED, visualEnabled);
        tag.method_10569(TAG_ITEM_RATE, itemRate);
        tag.method_10569(TAG_FLUID_RATE, fluidRate);
        tag.method_10569(TAG_ENERGY_RATE, energyRate);
        tag.method_10564(TAG_HIDDEN, hiddenVisual.stream().mapToLong(class_2338::method_10063).toArray());
        tag.method_10564(TAG_MANUAL_IGNORED,
                manualIgnored.stream().mapToLong(class_2338::method_10063).toArray());
        class_2499 filterTag = new class_2499();
        for (String id : itemFilter) {
            filterTag.add(class_2519.method_23256(id));
        }
        tag.method_10566(TAG_ITEM_FILTER, filterTag);
        return tag;
    }

    @Override
    public void method_11014(class_2680 state, class_2487 tag) {
        super.method_11014(state, tag);
        owner = tag.method_25928(TAG_OWNER) ? tag.method_25926(TAG_OWNER) : null;
        linkPos = tag.method_10545(TAG_LINK_POS) ? class_2338.method_10092(tag.method_10537(TAG_LINK_POS)) : null;
        linkDim = tag.method_10545(TAG_LINK_DIM)
                ? class_2960.method_12829(tag.method_10558(TAG_LINK_DIM)) : null;
        linkId = tag.method_25928(TAG_LINK_ID) ? tag.method_25926(TAG_LINK_ID) : null;
        if (linkPos == null || linkDim == null || linkId == null) {
            linkPos = null;
            linkDim = null;
            linkId = null;
        }
        radius = Math.max(1, Math.min(16, tag.method_10545(TAG_RADIUS) ? tag.method_10550(TAG_RADIUS) : 8));
        readStates(tag, TAG_STATES, states);
        readStates(tag, TAG_FLUID_STATES, fluidStates);
        readStates(tag, TAG_ENERGY_STATES, energyStates);
        fluidEnabled = tag.method_10577(TAG_FLUID_ENABLED);
        energyEnabled = tag.method_10577(TAG_ENERGY_ENABLED);
        visualEnabled = !tag.method_10545(TAG_VISUAL_ENABLED) || tag.method_10577(TAG_VISUAL_ENABLED);
        itemRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportItemRate(),
                tag.method_10545(TAG_ITEM_RATE) ? tag.method_10550(TAG_ITEM_RATE) : 8));
        fluidRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportFluidRate(),
                tag.method_10545(TAG_FLUID_RATE) ? tag.method_10550(TAG_FLUID_RATE) : 1000));
        energyRate = Math.max(1, Math.min(InfinityWhatConfig.maxTransportEnergyRate(),
                tag.method_10545(TAG_ENERGY_RATE) ? tag.method_10550(TAG_ENERGY_RATE) : 1000));
        hiddenVisual.clear();
        for (long packed : tag.method_10565(TAG_HIDDEN)) {
            hiddenVisual.add(class_2338.method_10092(packed));
        }
        manualIgnored.clear();
        for (long packed : tag.method_10565(TAG_MANUAL_IGNORED)) {
            manualIgnored.add(class_2338.method_10092(packed));
        }
        itemFilter.clear();
        if (tag.method_10573(TAG_ITEM_FILTER, 9)) {
            class_2499 filterTag = tag.method_10554(TAG_ITEM_FILTER, 8);
            for (int i = 0; i < filterTag.size() && itemFilter.size() < 9; i++) {
                itemFilter.add(filterTag.method_10608(i));
            }
        }
    }
}
