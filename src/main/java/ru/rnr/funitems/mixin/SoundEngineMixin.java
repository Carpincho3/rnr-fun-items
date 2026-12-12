package ru.rnr.funitems.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.AcousticSoundHandler;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float rnr$initialAcousticVolume(float volume, @Local(argsOnly = true) SoundInstance sound) {
        return AcousticSoundHandler.acousticVolume(sound, volume);
    }

    @Inject(method = "play", at = @At("RETURN"))
    private void rnr$trackMuffledSound(SoundInstance sound, CallbackInfo callback) {
        if (sound != null) AcousticSoundHandler.onStaticStarted(sound, instanceToChannel.get(sound));
    }

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void rnr$acousticVolume(SoundInstance sound, CallbackInfoReturnable<Float> callback) {
        float volume = callback.getReturnValueF();
        float adjusted = AcousticSoundHandler.acousticVolume(sound, volume);
        if (adjusted != volume) callback.setReturnValue(adjusted);
    }

    @Inject(method = "tickNonPaused", at = @At("RETURN"))
    private void rnr$updateMuffledSounds(CallbackInfo callback) {
        AcousticSoundHandler.updateStaticSounds(instanceToChannel);
    }
}
