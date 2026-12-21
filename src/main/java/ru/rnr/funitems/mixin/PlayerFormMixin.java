package ru.rnr.funitems.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.rnr.funitems.morph.MorphState;

@Mixin(Player.class)
abstract class PlayerFormMixin implements MorphState {
    @Unique private EntityType<? extends Mob> rnr$form;

    @Unique private boolean rnr$flight;
    public boolean rnr$ownsFlight() { return rnr$flight; }
    public void rnr$ownsFlight(boolean owned) { rnr$flight = owned; }

    public EntityType<? extends Mob> rnr$form() { return rnr$form; }
    public void rnr$setForm(EntityType<? extends Mob> type) { rnr$form = type; }

    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void rnr$formSize(Pose pose, CallbackInfoReturnable<EntityDimensions> result) {
        if (rnr$form != null && pose != Pose.DYING && pose != Pose.SLEEPING) {
            result.setReturnValue(rnr$form.getDimensions());
        }
    }
}
