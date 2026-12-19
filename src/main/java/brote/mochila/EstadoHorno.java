package brote.mochila;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Cuánto le queda al horno. Se guarda dentro del objeto mochila. */
public record EstadoHorno(int fuego, int fuegoTotal, int cocinado, int cocinadoTotal, float experiencia) {
    public static final EstadoHorno APAGADO = new EstadoHorno(0, 0, 0, 0, 0.0F);

    public static final Codec<EstadoHorno> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("fuego").forGetter(EstadoHorno::fuego),
            Codec.INT.fieldOf("fuego_total").forGetter(EstadoHorno::fuegoTotal),
            Codec.INT.fieldOf("cocinado").forGetter(EstadoHorno::cocinado),
            Codec.INT.fieldOf("cocinado_total").forGetter(EstadoHorno::cocinadoTotal),
            Codec.FLOAT.fieldOf("experiencia").forGetter(EstadoHorno::experiencia)
    ).apply(i, EstadoHorno::new));

    public static final StreamCodec<ByteBuf, EstadoHorno> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EstadoHorno::fuego,
            ByteBufCodecs.VAR_INT, EstadoHorno::fuegoTotal,
            ByteBufCodecs.VAR_INT, EstadoHorno::cocinado,
            ByteBufCodecs.VAR_INT, EstadoHorno::cocinadoTotal,
            ByteBufCodecs.FLOAT, EstadoHorno::experiencia,
            EstadoHorno::new);
}
