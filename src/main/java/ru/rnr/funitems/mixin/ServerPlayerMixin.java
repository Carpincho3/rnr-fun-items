package ru.rnr.funitems.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.ModConfig;
import ru.rnr.funitems.morph.Morphs;
import ru.rnr.funitems.effect.EquipmentEffectManager;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void rnr$allowCamera(ServerPlayer observer, CallbackInfoReturnable<Boolean> result) {
        if (ru.rnr.funitems.live.LiveServer.camera(observer) == (Object) this) result.setReturnValue(true);
    }

    @Inject(method = "onUpdateAbilities", at = @At("HEAD"))
    private void rnr$applyEquippedFlightSpeed(CallbackInfo callback) {
        Morphs.updateFlight((ServerPlayer) (Object) this);
        EquipmentEffectManager.updateFlightBeforeSync((ServerPlayer) (Object) this);
    }

    @Inject(method = "calculateGameModeForNewPlayer", at = @At("HEAD"), cancellable = true)
    private void rnr$rememberMode(GameType saved, CallbackInfoReturnable<GameType> callback) {
        if (saved != null && ModConfig.REMEMBER_GAME_MODE.get()) callback.setReturnValue(saved);
    }

    @Inject(method = "loadGameTypes", at = @At("RETURN"))
    private void rnr$restoreFlight(CompoundTag tag, CallbackInfo callback) {
        if (tag == null || !ModConfig.REMEMBER_GAME_MODE.get()) return;
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.isSpectator() || (player.isCreative() && tag.getCompound("abilities").getBoolean("flying"))) {
            player.getAbilities().flying = true;
            player.fallDistance = 0;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void rnr$saveOnlyBaseEffects(CompoundTag tag, CallbackInfo callback) {
        Morphs.cleanSavedData((ServerPlayer) (Object) this, tag);
        EquipmentEffectManager.cleanSavedData((ServerPlayer) (Object) this, tag);
    }
}
