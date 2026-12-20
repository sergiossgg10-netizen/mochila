package brote.mochila;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/** Lo que pasa con la mochila mientras la llevas en la espalda. */
public final class Puesta {
    private static final int RADIO = 6;

    private Puesta() {
    }

    public static Contenido de(Player jugador) {
        return jugador.getAttached(Mochila.PUESTA);
    }

    public static boolean poner(Player jugador, ItemStack objeto) {
        if (de(jugador) != null) {
            jugador.sendOverlayMessage(Component.translatable("mochila.ya_llevas"));
            return false;
        }
        jugador.setAttached(Mochila.PUESTA, Contenido.deObjeto(objeto));
        jugador.setAttached(Mochila.SE_VE, true);
        if (Diseno.de(objeto) != Diseno.EXPLORADOR) {
            jugador.setAttached(Mochila.DISENO_PUESTO, Diseno.de(objeto));
        }
        objeto.shrink(1);
        sonido(jugador);
        return true;
    }

    public static void quitar(Player jugador) {
        jugador.removeAttached(Mochila.PUESTA);
        jugador.removeAttached(Mochila.SE_VE);
        jugador.removeAttached(Mochila.DISENO_PUESTO);
    }

    public static void sonido(Player jugador) {
        jugador.level().playSound(null, jugador.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void abrir(ServerPlayer jugador) {
        Contenido c = de(jugador);
        if (c == null || !jugador.isAlive() || jugador.isSpectator()) {
            return;
        }
        jugador.openMenu(new SimpleMenuProvider((id, inventario, j) -> new MochilaMenu(id, inventario, c, null), Component.translatable("block.mochila.mochila")));
    }

    /** En cada tic: el horno sigue cocinando y se apunta el último suelo seguro. */
    public static void tic(ServerPlayer jugador) {
        Contenido c = de(jugador);
        if (c == null || !jugador.isAlive() || !(jugador.level() instanceof ServerLevel mundo)) {
            return;
        }
        c.cocinar(mundo);
        BlockPos aqui = jugador.blockPosition();
        // se mira también el bloque de debajo: justo después de un teletransporte el juego aún cree que pisas suelo
        if (jugador.onGround() && !jugador.isInLava() && aqui.getY() >= mundo.getMinY()
                && !(mundo.getBlockState(aqui).isAir() && mundo.getBlockState(aqui.below()).isAir())) {
            c.ultimoSuelo = aqui;
            c.ultimoMundo = mundo.dimension();
        }
    }

    /** Al morir aparece como bloque, con todo dentro. */
    public static void alMorir(ServerPlayer jugador) {
        Contenido c = de(jugador);
        if (c == null || !(jugador.level() instanceof ServerLevel mundo)) {
            return;
        }
        if (mundo.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }
        quitar(jugador);

        BlockPos muerte = jugador.blockPosition();
        ServerLevel sueloMundo = mundo;
        BlockPos suelo = muerte;
        if (c.ultimoSuelo != null && c.ultimoMundo != null) {
            ServerLevel otro = mundo.getServer().getLevel(c.ultimoMundo);
            if (otro != null) {
                sueloMundo = otro;
                suelo = c.ultimoSuelo;
            }
        }

        // 1) junto a donde has muerto  2) junto al último suelo que pisaste  3) flotando, antes que perderla
        ServerLevel donde = mundo;
        BlockPos sitio = buscar(mundo, muerte, true);
        if (sitio == null) {
            donde = sueloMundo;
            sitio = buscar(sueloMundo, suelo, true);
        }
        if (sitio == null) {
            sitio = buscar(sueloMundo, suelo, false);
        }

        if (sitio != null) {
            BlockState estado = Mochila.BLOQUE.defaultBlockState().setValue(MochilaBlock.FACING, jugador.getDirection().getOpposite())
                    .setValue(MochilaBlock.DISENO, c.diseno());
            donde.setBlockAndUpdate(sitio, estado);
            if (donde.getBlockEntity(sitio) instanceof MochilaBlockEntity bloque) {
                bloque.poner(c);
                jugador.sendSystemMessage(Component.translatable("mochila.muerte", sitio.getX(), sitio.getY(), sitio.getZ()));
                return;
            }
        }
        // no debería pasar nunca: la soltamos como objeto, que tampoco se rompe ni desaparece
        sueloMundo.addFreshEntity(new ItemEntity(sueloMundo, suelo.getX() + 0.5, suelo.getY() + 0.5, suelo.getZ() + 0.5, c.aObjeto()));
        jugador.sendSystemMessage(Component.translatable("mochila.muerte", suelo.getX(), suelo.getY(), suelo.getZ()));
    }

    /** El hueco libre más cercano. Con {@code firme}, además con suelo debajo y sin lava al lado. */
    private static BlockPos buscar(ServerLevel mundo, BlockPos centro, boolean firme) {
        int abajo = mundo.getMinY();
        int arriba = abajo + mundo.getHeight() - 1;
        // si el centro está fuera del mundo (en el vacío), se busca desde el borde
        if (centro.getY() < abajo || centro.getY() > arriba) {
            centro = new BlockPos(centro.getX(), centro.getY() < abajo ? abajo : arriba, centro.getZ());
        }
        BlockPos mejor = null;
        double distancia = Double.MAX_VALUE;
        for (int dx = -RADIO; dx <= RADIO; dx++) {
            for (int dy = -RADIO; dy <= RADIO; dy++) {
                for (int dz = -RADIO; dz <= RADIO; dz++) {
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d >= distancia) {
                        continue;
                    }
                    BlockPos p = centro.offset(dx, dy, dz);
                    if (p.getY() < abajo || p.getY() > arriba || !vale(mundo, p, firme)) {
                        continue;
                    }
                    mejor = p;
                    distancia = d;
                }
            }
        }
        return mejor;
    }

    private static boolean vale(ServerLevel mundo, BlockPos p, boolean firme) {
        BlockState aqui = mundo.getBlockState(p);
        if (!(aqui.isAir() || aqui.canBeReplaced()) || !mundo.getFluidState(p).isEmpty()) {
            return false;
        }
        if (!firme) {
            return true;
        }
        for (Direction d : Direction.values()) {
            if (mundo.getFluidState(p.relative(d)).is(FluidTags.LAVA)) {
                return false;
            }
        }
        return mundo.getBlockState(p.below()).isFaceSturdy(mundo, p.below(), Direction.UP);
    }
}
