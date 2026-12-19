package brote.mochila;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Aviso al servidor de que has pulsado la tecla de abrir la mochila. */
public record AbrirMochila() implements CustomPacketPayload {
    public static final AbrirMochila AVISO = new AbrirMochila();
    public static final CustomPacketPayload.Type<AbrirMochila> TYPE = new CustomPacketPayload.Type<>(Mochila.id("abrir"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirMochila> CODEC = StreamCodec.unit(AVISO);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
