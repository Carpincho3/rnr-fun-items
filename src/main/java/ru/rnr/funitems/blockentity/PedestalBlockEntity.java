package ru.rnr.funitems.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ru.rnr.funitems.registry.ModBlockEntities;

public final class PedestalBlockEntity extends BlockEntity {
    private ItemStack displayedItem = ItemStack.EMPTY;
    private boolean glowing;
    private float clientAngle;
    private long lastClientGameTime = Long.MIN_VALUE;

    public PedestalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PEDESTAL.get(), pos, state);
    }

    public ItemStack getDisplayedItem() {
        return displayedItem;
    }

    public boolean isGlowing() {
        return glowing;
    }

    public void setDisplayedItem(ItemStack stack) {
        displayedItem = stack;
        if (stack.isEmpty()) {
            glowing = false;
        }
        sync();
    }

    public void setGlowing(boolean glowing) {
        this.glowing = glowing;
        sync();
    }

    public float clientAngle(boolean rotating, float partialTick) {
        if (level == null) {
            return clientAngle;
        }
        long gameTime = level.getGameTime();
        if (lastClientGameTime == Long.MIN_VALUE) {
            lastClientGameTime = gameTime;
        }
        if (rotating && gameTime > lastClientGameTime) {
            clientAngle = (clientAngle + (gameTime - lastClientGameTime) * 2.0F) % 360.0F;
        }
        lastClientGameTime = gameTime;
        return rotating ? (clientAngle + partialTick * 2.0F) % 360.0F : clientAngle;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        displayedItem = tag.contains("Item", CompoundTag.TAG_COMPOUND)
            ? ItemStack.parse(registries, tag.getCompound("Item")).orElse(ItemStack.EMPTY)
            : ItemStack.EMPTY;
        glowing = tag.getBoolean("Glowing");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!displayedItem.isEmpty()) {
            tag.put("Item", displayedItem.save(registries));
        }
        tag.putBoolean("Glowing", glowing);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
