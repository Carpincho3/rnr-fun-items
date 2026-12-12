package ru.rnr.funitems.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Declarative data, NEVER a command string. Bounds apply to /give, saved items and network decoding. */
public record EquipmentEffect(String slot, String type, ResourceLocation id, int level,
                              double amount, String operation, float multiplier) {
    private static final Set<String> SLOTS = Set.of("mainhand", "offhand", "head", "chest", "legs", "feet");
    private static final Set<String> TYPES = Set.of("potion", "attribute", "flight_speed");
    private static final Set<String> OPERATIONS = Set.of("add_value", "add_multiplied_base", "add_multiplied_total");
    public static final int MAX_ENTRIES = 8;
    private static final Codec<EquipmentEffect> RAW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.string(1, 16).fieldOf("slot").forGetter(EquipmentEffect::slot),
        Codec.string(1, 20).fieldOf("type").forGetter(EquipmentEffect::type),
        ResourceLocation.CODEC.optionalFieldOf("id", ResourceLocation.withDefaultNamespace("night_vision")).forGetter(EquipmentEffect::id),
        Codec.intRange(1, 10).optionalFieldOf("level", 1).forGetter(EquipmentEffect::level),
        Codec.doubleRange(-64, 64).optionalFieldOf("amount", 0.0).forGetter(EquipmentEffect::amount),
        Codec.string(1, 24).optionalFieldOf("operation", "add_value").forGetter(EquipmentEffect::operation),
        Codec.floatRange(1, 4).optionalFieldOf("multiplier", 1F).forGetter(EquipmentEffect::multiplier)
    ).apply(instance, EquipmentEffect::new));
    public static final Codec<EquipmentEffect> CODEC = RAW_CODEC.validate(EquipmentEffect::validate);
    public static final Codec<List<EquipmentEffect>> LIST_CODEC = CODEC.listOf(0, MAX_ENTRIES);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<EquipmentEffect>> STREAM_CODEC =
        ByteBufCodecs.fromCodecWithRegistries(LIST_CODEC);

    public DataResult<EquipmentEffect> validate() {
        if (!SLOTS.contains(slot) || !TYPES.contains(type) || !OPERATIONS.contains(operation))
            return DataResult.error(() -> "Invalid equipment effect slot, type or operation");
        if (id.toString().length() > 128 || level < 1 || level > 10 || !Double.isFinite(amount)
            || Math.abs(amount) > 64 || !Float.isFinite(multiplier) || multiplier < 1 || multiplier > 4)
            return DataResult.error(() -> "Equipment effect exceeds safe bounds");
        if (type.equals("attribute") && !operation.equals("add_value") && (amount < -0.9 || amount > 3))
            return DataResult.error(() -> "Attribute multipliers must be between -0.9 and 3");
        return DataResult.success(this);
    }
}
