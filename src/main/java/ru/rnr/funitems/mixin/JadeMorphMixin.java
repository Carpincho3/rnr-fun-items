package ru.rnr.funitems.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.client.ClientMorphs;
import ru.rnr.funitems.morph.MorphState;

@Pseudo
@Mixin(targets = "snownee.jade.addon.core.ObjectNameProvider", remap = false)
abstract class JadeMorphMixin {
    @Inject(method = "getEntityName(Lnet/minecraft/world/entity/Entity;Z)Lnet/minecraft/network/chat/Component;",
        at = @At("HEAD"), cancellable = true, require = 0)
    private static void rnr$maskPlayer(Entity entity, boolean detail, CallbackInfoReturnable<Component> result) {
        if (entity instanceof Player player && !ClientMorphs.showName(player)) {
            var form = MorphState.of(player);
            if (form != null) result.setReturnValue(form.getDescription());
        }
    }
}
