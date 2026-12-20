package brote.mochila;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** El aspecto de una mochila. Solo cambia el dibujo: por dentro son todas iguales. */
public enum Diseno implements StringRepresentable {
    EXPLORADOR("explorador"),
    SELVA("selva"),
    TEMPLO("templo"),
    CAPUCHINO("capuchino"),
    MINERO("minero"),
    NETHER("nether"),
    END("end"),
    TORTUGA("tortuga");

    public static final Codec<Diseno> CODEC = StringRepresentable.fromEnum(Diseno::values);
    public static final StreamCodec<ByteBuf, Diseno> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Diseno::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Diseno::ordinal);

    private final String nombre;

    Diseno(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String getSerializedName() {
        return this.nombre;
    }

    /** Lo que se añade al nombre de los archivos: nada para la mochila de siempre. */
    public String sufijo() {
        return this == EXPLORADOR ? "" : "_" + this.nombre;
    }

    public static Diseno de(ItemStack mochila) {
        return mochila.getOrDefault(Mochila.DISENO, EXPLORADOR);
    }

    public ItemStack objeto() {
        ItemStack mochila = new ItemStack(Mochila.OBJETO);
        if (this != EXPLORADOR) {
            mochila.set(Mochila.DISENO, this);
        }
        return mochila;
    }
}
