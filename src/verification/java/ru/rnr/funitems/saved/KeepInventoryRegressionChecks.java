package ru.rnr.funitems.saved;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Checks legacy NBT compatibility and pending snapshots across a save/load cycle. */
public final class KeepInventoryRegressionChecks {
    public static void main(String[] args) {
        UUID uuid = UUID.fromString("12345678-1234-1234-1234-123456789abc");
        GameProfile profile = new GameProfile(uuid, "TestPlayer");
        CompoundTag legacy = new CompoundTag();
        ListTag enabled = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putUUID("Uuid", uuid);
        entry.putString("Name", "TestPlayer");
        enabled.add(entry);
        legacy.put("Enabled", enabled);
        CompoundTag snapshot = new CompoundTag();
        ListTag inventory = new ListTag();
        CompoundTag item = new CompoundTag();
        item.putByte("Slot", (byte) 0);
        item.putString("id", "minecraft:diamond");
        item.putInt("count", 32);
        inventory.add(item);
        snapshot.put("Inventory", inventory);
        snapshot.putInt("Selected", 0);
        snapshot.putInt("XpLevel", 17);
        snapshot.putInt("XpTotal", 394);
        snapshot.putFloat("XpProgress", 0.5F);
        ListTag curios = new ListTag();
        CompoundTag curio = new CompoundTag();
        curio.putString("TestMarker", "preserve");
        curios.add(curio);
        snapshot.put("Curios", curios);
        ListTag pending = new ListTag();
        CompoundTag death = new CompoundTag();
        death.putUUID("Uuid", uuid);
        death.put("Snapshot", snapshot.copy());
        pending.add(death);
        legacy.put("Pending", pending);

        var data = KeepInventorySavedData.load(legacy, RegistryAccess.EMPTY);
        require(data.isEnabled(uuid), "Legacy enabled entry loads");
        require(data.enabledEntries().iterator().next().getValue().equals("TestPlayer"), "Legacy name loads");
        require(data.setEnabled(profile, false), "Disable succeeds");
        CompoundTag saved = data.save(new CompoundTag(), RegistryAccess.EMPTY);
        require(saved.getList("Enabled", Tag.TAG_COMPOUND).isEmpty(), "Disable persists");
        require(saved.getList("Pending", Tag.TAG_COMPOUND).equals(pending), "Disable preserves complete pending snapshot");
        data = KeepInventorySavedData.load(saved, RegistryAccess.EMPTY);
        require(!data.isEnabled(uuid), "Disabled state survives reload");
        require(data.save(new CompoundTag(), RegistryAccess.EMPTY).getList("Pending", Tag.TAG_COMPOUND).equals(pending),
            "Inventory, XP and Curios NBT survive reload");
        require(data.setEnabled(profile, true), "Re-enable succeeds");
        saved = data.save(new CompoundTag(), RegistryAccess.EMPTY);
        data = KeepInventorySavedData.load(saved, RegistryAccess.EMPTY);
        require(data.isEnabled(uuid), "Re-enable survives reload");
        require(data.save(new CompoundTag(), RegistryAccess.EMPTY).getList("Pending", Tag.TAG_COMPOUND).equals(pending),
            "Re-enable does not modify pending data");
        data.discardPending(uuid);
        require(data.save(new CompoundTag(), RegistryAccess.EMPTY).getList("Pending", Tag.TAG_COMPOUND).isEmpty(),
            "Explicit stale snapshot cleanup works");
        System.out.println("KeepInventory persistence regression checks passed.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
