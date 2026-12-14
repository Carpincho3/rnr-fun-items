package ru.rnr.funitems.saved;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.saveddata.SavedData;
import top.theillusivec4.curios.api.CuriosApi;

public final class KeepInventorySavedData extends SavedData {
    private static final String FILE_NAME = "rnr_fun_items_keep_inventory";
    private static final Factory<KeepInventorySavedData> FACTORY =
        new Factory<>(KeepInventorySavedData::new, KeepInventorySavedData::load);

    private final Map<UUID, String> enabledPlayers = new HashMap<>();
    private final Map<UUID, CompoundTag> pendingRestores = new HashMap<>();

    public static KeepInventorySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_NAME);
    }

    static KeepInventorySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        KeepInventorySavedData data = new KeepInventorySavedData();
        ListTag enabled = tag.getList("Enabled", Tag.TAG_COMPOUND);
        for (int i = 0; i < enabled.size(); i++) {
            CompoundTag entry = enabled.getCompound(i);
            if (entry.hasUUID("Uuid")) {
                data.enabledPlayers.put(entry.getUUID("Uuid"), entry.getString("Name"));
            }
        }
        ListTag pending = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < pending.size(); i++) {
            CompoundTag entry = pending.getCompound(i);
            if (entry.hasUUID("Uuid") && entry.contains("Snapshot", Tag.TAG_COMPOUND)) {
                data.pendingRestores.put(entry.getUUID("Uuid"), entry.getCompound("Snapshot"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag enabled = new ListTag();
        enabledPlayers.forEach((uuid, name) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Uuid", uuid);
            entry.putString("Name", name);
            enabled.add(entry);
        });
        tag.put("Enabled", enabled);

        ListTag pending = new ListTag();
        pendingRestores.forEach((uuid, snapshot) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Uuid", uuid);
            entry.put("Snapshot", snapshot.copy());
            pending.add(entry);
        });
        tag.put("Pending", pending);
        return tag;
    }

    public boolean isEnabled(UUID uuid) {
        return enabledPlayers.containsKey(uuid);
    }

    public boolean setEnabled(GameProfile profile, boolean enabled) {
        UUID uuid = profile.getId();
        if (uuid == null) {
            return false;
        }
        boolean changed;
        if (enabled) {
            String old = enabledPlayers.put(uuid, profile.getName());
            changed = old == null || !old.equals(profile.getName());
        } else {
            changed = enabledPlayers.remove(uuid) != null;
            // A protected death remains protected until its snapshot is restored.
        }
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public void discardPending(UUID uuid) {
        if (pendingRestores.remove(uuid) != null) setDirty();
    }

    public Collection<Map.Entry<UUID, String>> enabledEntries() {
        List<Map.Entry<UUID, String>> result = new ArrayList<>(enabledPlayers.entrySet());
        result.sort(Comparator.comparing(Map.Entry::getValue, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(result);
    }

    public void capture(ServerPlayer player) {
        CompoundTag snapshot = new CompoundTag();
        snapshot.put("Inventory", player.getInventory().save(new ListTag()));
        snapshot.putInt("Selected", player.getInventory().selected);
        snapshot.putInt("XpLevel", player.experienceLevel);
        snapshot.putInt("XpTotal", player.totalExperience);
        snapshot.putFloat("XpProgress", player.experienceProgress);
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> snapshot.put("Curios", handler.writeTag().copy()));
        pendingRestores.put(player.getUUID(), snapshot);
        setDirty();
    }

    public boolean restore(ServerPlayer player) {
        CompoundTag snapshot = pendingRestores.get(player.getUUID());
        if (snapshot == null) {
            return false;
        }
        {
            Inventory inventory = player.getInventory();
            inventory.load(snapshot.getList("Inventory", Tag.TAG_COMPOUND));
            inventory.selected = snapshot.getInt("Selected");
            player.experienceLevel = snapshot.getInt("XpLevel");
            player.totalExperience = snapshot.getInt("XpTotal");
            player.experienceProgress = snapshot.getFloat("XpProgress");
            if (snapshot.contains("Curios")) {
                CuriosApi.getCuriosInventory(player).ifPresent(handler -> handler.readTag(snapshot.get("Curios")));
            }
            player.inventoryMenu.broadcastChanges();
            pendingRestores.remove(player.getUUID());
            setDirty();
            return true;
        }
    }
}
