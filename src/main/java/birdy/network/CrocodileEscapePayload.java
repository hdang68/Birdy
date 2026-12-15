package birdy.network;

import birdy.BirdyMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CrocodileEscapePayload() implements CustomPayload {
    public static final CustomPayload.Id<CrocodileEscapePayload> ID = new CustomPayload.Id<>(Identifier.of(BirdyMod.MOD_ID, "croc_escape"));

    public static final PacketCodec<RegistryByteBuf, CrocodileEscapePayload> CODEC = PacketCodec.unit(new CrocodileEscapePayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
