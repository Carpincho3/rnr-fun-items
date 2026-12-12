package ru.rnr.funitems.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import ru.rnr.funitems.registry.ModBlockEntities;

public final class DiscoBallBlockEntity extends BlockEntity {
    private float clientAngle;
    private long lastClientGameTime = Long.MIN_VALUE;

    public DiscoBallBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISCO_BALL.get(), pos, state);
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
            clientAngle = (clientAngle + (gameTime - lastClientGameTime) * 1.5F) % 360.0F;
        }
        lastClientGameTime = gameTime;
        return rotating ? (clientAngle + partialTick * 1.5F) % 360.0F : clientAngle;
    }
}
