package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.brewing.PotionFormRules;
import com.bandybus.infwhat.brewing.PotionMixer;
import com.bandybus.infwhat.block.InfSuperBrewingStandBlock;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.inventory.LargeStackNbt;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Arrays;

/** Initial B4 tier 1 super brewing stand. Bottle slots are infinite potion templates. */
public class InfSuperBrewingStandBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStack[] bottles = new ItemStack[3];
    private final ItemStackHandler ingredient = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return level == null || level.isClientSide || level.potionBrewing().isIngredient(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler transformInput = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return PotionFormRules.canTransform(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler formEssence = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModItems.FORM_ESSENCE.get());
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler mixInputA = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return PotionFormRules.priority(stack) >= 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler mixInputB = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return PotionFormRules.priority(stack) >= 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler mixOutput = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public InfSuperBrewingStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_SUPER_BREWING_STAND.get(), pos, state);
        Arrays.fill(bottles, waterBottle());
    }

    private static ItemStack waterBottle() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    public ItemStack getBottle(int index) {
        return index >= 0 && index < bottles.length ? bottles[index].copy() : ItemStack.EMPTY;
    }

    /** Taking from a bottle slot copies the potion and leaves the infinite template intact. */
    public ItemStack takeBottle(int index, int amount) {
        if (index < 0 || index >= bottles.length || bottles[index].isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int count = Math.min(amount, Math.max(1, bottles[index].getMaxStackSize()));
        return bottles[index].copyWithCount(count);
    }

    public ItemStackHandler getIngredientHandler() {
        return ingredient;
    }

    public ItemStackHandler getTransformInput() {
        return transformInput;
    }

    public ItemStackHandler getFormEssence() {
        return formEssence;
    }

    public ItemStackHandler getMixInputA() {
        return mixInputA;
    }

    public ItemStackHandler getMixInputB() {
        return mixInputB;
    }

    public ItemStackHandler getMixOutput() {
        return mixOutput;
    }

    public int tier() {
        return getBlockState().getBlock() instanceof InfSuperBrewingStandBlock block ? block.tier() : 1;
    }

    /** Tier 2: consume one form essence and change a whole potion stack to the chosen form. */
    public boolean transformTo(int targetPriority) {
        if (tier() < 2) {
            return false;
        }
        ItemStack potion = transformInput.getStackInSlot(0);
        ItemStack essence = formEssence.getStackInSlot(0);
        if (potion.isEmpty() || PotionFormRules.priority(potion) == targetPriority
                || essence.isEmpty() || !essence.is(ModItems.FORM_ESSENCE.get())) {
            return false;
        }
        ItemStack result = PotionFormRules.transform(potion, targetPriority);
        if (result.isEmpty() || PotionFormRules.priority(result) != targetPriority) {
            return false;
        }
        transformInput.setStackInSlot(0, result);
        essence.shrink(1);
        if (essence.isEmpty()) {
            formEssence.setStackInSlot(0, ItemStack.EMPTY);
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return true;
    }

    /** Tier 3: consume one potion from each input and add one merged potion to the output. */
    public boolean mixPotions() {
        if (tier() < 3) {
            return false;
        }
        ItemStack first = mixInputA.getStackInSlot(0);
        ItemStack second = mixInputB.getStackInSlot(0);
        if (first.isEmpty() || second.isEmpty()) {
            return false;
        }
        ItemStack result = PotionMixer.mix(first, second);
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = mixOutput.getStackInSlot(0);
        if (!output.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(output, result)
                    || output.getCount() >= output.getMaxStackSize()) {
                return false;
            }
            output.grow(1);
            mixOutput.setStackInSlot(0, output);
        } else {
            mixOutput.setStackInSlot(0, result);
        }
        first.shrink(1);
        if (first.isEmpty()) {
            mixInputA.setStackInSlot(0, ItemStack.EMPTY);
        }
        second.shrink(1);
        if (second.isEmpty()) {
            mixInputB.setStackInSlot(0, ItemStack.EMPTY);
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfSuperBrewingStandBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (tryLightningUpgrade()) {
            return;
        }
        ItemStack reagent = ingredient.getStackInSlot(0);
        if (reagent.isEmpty()) {
            return;
        }
        PotionBrewing brewing = level.potionBrewing();
        if (!brewing.isIngredient(reagent)) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < bottles.length; i++) {
            if (!bottles[i].isEmpty() && brewing.hasMix(bottles[i], reagent)) {
                bottles[i] = brewing.mix(reagent, bottles[i]);
                changed = true;
            }
        }
        if (changed) {
            reagent.shrink(1);
            if (reagent.isEmpty()) {
                ingredient.setStackInSlot(0, ItemStack.EMPTY);
            }
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** Tier 2 -> 3: an exposed tier-2 stand directly struck by lightning becomes tier 3. */
    private boolean tryLightningUpgrade() {
        if (tier() != 2 || !level.getBlockState(worldPosition.above()).isAir()) {
            return false;
        }
        AABB area = new AABB(worldPosition).inflate(1.5D, 2.5D, 1.5D);
        for (LightningBolt bolt : level.getEntitiesOfClass(LightningBolt.class, area)) {
            BlockPos boltPos = bolt.blockPosition();
            if (boltPos.equals(worldPosition) || boltPos.equals(worldPosition.above())) {
                upgradeTo(ModBlocks.INF_SUPER_BREWING_STAND_III.get().defaultBlockState());
                return true;
            }
        }
        return false;
    }

    private void upgradeTo(BlockState newState) {
        if (level instanceof ServerLevel serverLevel) {
            upgradeBlock(serverLevel, worldPosition, newState);
        }
    }

    /** Replaces the block while preserving the old stand's stored contents. */
    public static void upgradeBlock(ServerLevel serverLevel, BlockPos pos, BlockState newState) {
        if (!(serverLevel.getBlockEntity(pos) instanceof InfSuperBrewingStandBlockEntity old)) {
            return;
        }
        CompoundTag saved = new CompoundTag();
        old.saveAdditional(saved, serverLevel.registryAccess());
        serverLevel.setBlock(pos, newState, Block.UPDATE_ALL);
        if (serverLevel.getBlockEntity(pos) instanceof InfSuperBrewingStandBlockEntity upgraded
                && upgraded != old) {
            upgraded.loadAdditional(saved, serverLevel.registryAccess());
            upgraded.setChanged();
            serverLevel.sendBlockUpdated(pos, newState, newState, Block.UPDATE_ALL);
        }
    }

    @Override
    public Component getDisplayName() {
        String suffix = tier() >= 3 ? "_iii" : tier() == 2 ? "_ii" : "";
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_super_brewing_stand" + suffix);
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfSuperBrewingStandMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < bottles.length; i++) {
            if (!bottles[i].isEmpty()) {
                tag.put("Bottle" + i, LargeStackNbt.save(bottles[i], registries));
            }
        }
        ItemStack stack = ingredient.getStackInSlot(0);
        if (!stack.isEmpty()) {
            tag.put("Ingredient", LargeStackNbt.save(stack, registries));
        }
        saveOptional(tag, "TransformInput", transformInput.getStackInSlot(0), registries);
        saveOptional(tag, "FormEssence", formEssence.getStackInSlot(0), registries);
        saveOptional(tag, "MixInputA", mixInputA.getStackInSlot(0), registries);
        saveOptional(tag, "MixInputB", mixInputB.getStackInSlot(0), registries);
        saveOptional(tag, "MixOutput", mixOutput.getStackInSlot(0), registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < bottles.length; i++) {
            ItemStack bottle = tag.contains("Bottle" + i)
                    ? LargeStackNbt.load(registries, tag.getCompound("Bottle" + i))
                    : ItemStack.EMPTY;
            bottles[i] = bottle.isEmpty() ? waterBottle() : bottle;
        }
        ingredient.setStackInSlot(0, tag.contains("Ingredient")
                ? LargeStackNbt.load(registries, tag.getCompound("Ingredient"))
                : ItemStack.EMPTY);
        transformInput.setStackInSlot(0, tag.contains("TransformInput")
                ? LargeStackNbt.load(registries, tag.getCompound("TransformInput"))
                : ItemStack.EMPTY);
        formEssence.setStackInSlot(0, tag.contains("FormEssence")
                ? LargeStackNbt.load(registries, tag.getCompound("FormEssence"))
                : ItemStack.EMPTY);
        mixInputA.setStackInSlot(0, tag.contains("MixInputA")
                ? LargeStackNbt.load(registries, tag.getCompound("MixInputA"))
                : ItemStack.EMPTY);
        mixInputB.setStackInSlot(0, tag.contains("MixInputB")
                ? LargeStackNbt.load(registries, tag.getCompound("MixInputB"))
                : ItemStack.EMPTY);
        mixOutput.setStackInSlot(0, tag.contains("MixOutput")
                ? LargeStackNbt.load(registries, tag.getCompound("MixOutput"))
                : ItemStack.EMPTY);
    }

    private static void saveOptional(CompoundTag tag, String key, ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.isEmpty()) {
            tag.put(key, LargeStackNbt.save(stack, registries));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
