package ru.rnr.funitems.morph;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/** Stored on the player instance. No global entity references survive a world switch. */
public interface MorphState {
    EntityType<? extends Mob> rnr$form();
    void rnr$setForm(EntityType<? extends Mob> type);

    boolean rnr$ownsFlight();
    void rnr$ownsFlight(boolean owned);

    static EntityType<? extends Mob> of(Player player) {
        return ((MorphState) player).rnr$form();
    }

    static void set(Player player, EntityType<? extends Mob> type) {
        ((MorphState) player).rnr$setForm(type);
        player.refreshDimensions();
    }
}
