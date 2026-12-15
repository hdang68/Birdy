package birdy.network;

import birdy.BirdyMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record HorseSprintPayload(boolean sprinting) implements CustomPayload {
    public static final CustomPayload.Id<HorseSprintPayload> ID = new CustomPayload.Id<>(Identifier.of(BirdyMod.MOD_ID, "horse_sprint"));

    public static final PacketCodec<RegistryByteBuf, HorseSprintPayload> CODEC = PacketCodec.of(
            (packet, buf) -> buf.writeBoolean(packet.sprinting()),
            buf -> new HorseSprintPayload(buf.readBoolean())
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
