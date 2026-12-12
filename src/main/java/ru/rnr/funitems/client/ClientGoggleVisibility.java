package ru.rnr.funitems.client;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import ru.rnr.funitems.RNRFunItems;
import ru.rnr.funitems.network.GoggleVisibilityPayload;

@EventBusSubscriber(modid = RNRFunItems.MOD_ID, value = Dist.CLIENT)
public final class ClientGoggleVisibility {
    private static final Set<UUID> HIDDEN = new HashSet<>();
    private static final TagKey<Item> GOGGLE = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("creategoggles", "goggle"));
    public static void receive(GoggleVisibilityPayload payload) {
        if (payload.hidden()) HIDDEN.add(payload.player()); else HIDDEN.remove(payload.player());
    }
    public static boolean hideAutomatic(LivingEntity entity) {
        if (!(entity instanceof Player player) || !player.isCreative() || !HIDDEN.contains(player.getUUID())) return false;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(GOGGLE)) return false;
        var trim = head.get(DataComponents.TRIM);
        // Real goggle trims stay visible, as do normal worn Create goggles (rendered by another layer).
        return trim == null || !(trim.pattern().unwrapKey().map(key -> key.location().getNamespace().equals("creategoggles"))
            .orElse(false));
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { HIDDEN.clear(); }
    private ClientGoggleVisibility() {}
}
