package brote.mochila.prueba;

import brote.mochila.Contenido;
import brote.mochila.Mochila;
import brote.mochila.MochilaBlockEntity;
import brote.mochila.Puesta;
import brote.mochila.client.MochilaScreen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

@SuppressWarnings("UnstableApiUsage")
public class PruebaMochila implements FabricClientGameTest {
    private final List<String> fallos = new ArrayList<>();
    private ClientGameTestContext ctx;
    private TestSingleplayerContext mundo;

    private void comprobar(String que, boolean bien) {
        System.out.println("PRUEBA " + (bien ? "OK    " : "FALLO ") + que);
        if (!bien) fallos.add(que);
    }

    private <T> T sv(Function<ServerPlayer, T> f) {
        return mundo.getServer().computeOnServer(s -> f.apply(s.getPlayerList().getPlayers().get(0)));
    }

    private void cmd(String c) {
        mundo.getServer().runCommand(c);
        ctx.waitTicks(3);
    }

    private void camara(CameraType t) {
        ctx.runOnClient(c -> c.options.setCameraType(t));
        ctx.waitTicks(3);
    }

    private void usar(boolean shift) {
        if (shift) ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(4);
        ctx.getInput().pressKey(o -> o.keyUse);
        ctx.waitTicks(6);
        if (shift) ctx.getInput().releaseKey(o -> o.keyShift);
        ctx.waitTicks(4);
    }

    private void cerrar() {
        ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
        ctx.waitTicks(5);
    }

    private int contar(ServerPlayer p, net.minecraft.world.item.Item i) {
        int n = 0;
        for (int k = 0; k < 36; k++) if (p.getInventory().getItem(k).is(i)) n += p.getInventory().getItem(k).getCount();
        return n;
    }

    private void boton() {
        double[] xy = ctx.computeOnClient(c -> {
            double e = c.getWindow().getGuiScale();
            return new double[]{((c.getWindow().getGuiScaledWidth() - 300) / 2 + 150) * e, ((c.getWindow().getGuiScaledHeight() - 222) / 2 + 117) * e};
        });
        ctx.getInput().setCursorPos(xy[0], xy[1]);
        ctx.waitTicks(3);
        ctx.takeScreenshot("05_boton");
        ctx.getInput().pressMouse(0);
        ctx.waitTicks(6);
    }

    private BlockPos buscarBloque(BlockPos centro, int r) {
        return sv(p -> {
            for (BlockPos q : BlockPos.betweenClosed(centro.offset(-r, -r, -r), centro.offset(r, r, r)))
                if (p.level().getBlockState(q).is(Mochila.BLOQUE)) return q.immutable();
            return null;
        });
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        ctx = context;
        context.getInput().resizeWindow(1280, 900);
        TestWorldSave partida;
        try (TestSingleplayerContext m = context.worldBuilder().create()) {
            mundo = m;
            partida = m.getWorldSave();
            m.getClientLevel().waitForChunksRender();
            cmd("gamemode survival @a");
            cmd("time set noon");
            BlockPos inicio = sv(p -> p.blockPosition());

            // ponérsela
            sv(p -> { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Mochila.OBJETO)); return 0; });
            context.getInput().lookAt(0F, 0F);
            usar(true);
            comprobar("Shift+clic derecho al aire se la pone", sv(p -> Puesta.de(p) != null && p.getMainHandItem().isEmpty()));
            sv(p -> { p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Mochila.OBJETO)); return 0; });
            usar(true);
            comprobar("no deja ponerse dos", sv(p -> p.getMainHandItem().is(Mochila.OBJETO)));
            sv(p -> { p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); return 0; });

            context.runOnClient(c -> c.options.hideGui = true);
            camara(CameraType.THIRD_PERSON_BACK);
            context.takeScreenshot("01_detras_sin_armadura");
            cmd("item replace entity @p armor.chest with minecraft:iron_chestplate");
            cmd("item replace entity @p armor.legs with minecraft:iron_leggings");
            cmd("item replace entity @p armor.feet with minecraft:iron_boots");
            cmd("item replace entity @p armor.head with minecraft:iron_helmet");
            context.waitTicks(10);
            context.takeScreenshot("02_detras_con_armadura");
            camara(CameraType.THIRD_PERSON_FRONT);
            context.takeScreenshot("03_delante_con_armadura");
            camara(CameraType.FIRST_PERSON);
            context.runOnClient(c -> c.options.hideGui = false);

            // interfaz y horno
            sv(p -> {
                Contenido c = Puesta.de(p);
                c.setItem(Contenido.CRUDO, new ItemStack(Items.RAW_IRON, 5));
                c.setItem(Contenido.COMBUSTIBLE, new ItemStack(Items.COAL, 4));
                c.setItem(0, new ItemStack(Items.DIAMOND, 3));
                c.setItem(26, new ItemStack(Items.BREAD, 12));
                return 0;
            });
            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitForScreen(MochilaScreen.class);
            sv(p -> { p.containerMenu.getSlot(1).set(new ItemStack(Items.OAK_LOG, 2)); return 0; });
            context.waitTicks(90);
            context.takeScreenshot("04_interfaz");
            comprobar("el horno enciende", sv(p -> Puesta.de(p).encendido()));
            comprobar("la mesa saca 4 tablones", sv(p -> p.containerMenu.getSlot(0).getItem().is(Items.OAK_PLANKS) && p.containerMenu.getSlot(0).getItem().getCount() == 4));
            sv(p -> { p.containerMenu.quickMoveStack(p, 0); return 0; });
            context.waitTicks(3);
            comprobar("fabricar gasta un tronco y da 4 tablones", sv(p -> contar(p, Items.OAK_PLANKS) == 4 && p.containerMenu.getSlot(1).getItem().getCount() == 1));
            comprobar("no entra una mochila en otra", sv(p -> !p.containerMenu.getSlot(10).mayPlace(new ItemStack(Mochila.OBJETO)) && !new ItemStack(Mochila.OBJETO).getItem().canFitInsideContainerItems()));
            cerrar();
            comprobar("al cerrar, el tronco vuelve al inventario", sv(p -> contar(p, Items.OAK_LOG) == 1));
            int antes = sv(p -> Puesta.de(p).getItem(Contenido.RESULTADO).getCount());
            context.waitTicks(420);
            comprobar("el horno sigue con el menú cerrado", sv(p -> Puesta.de(p).getItem(Contenido.RESULTADO).getCount()) >= antes + 2);

            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitForScreen(MochilaScreen.class);
            sv(p -> { p.containerMenu.quickMoveStack(p, 39); return 0; });
            context.waitTicks(40);
            comprobar("saca los lingotes y da experiencia", sv(p -> contar(p, Items.IRON_INGOT) >= 2 && p.totalExperience > 0));

            // quitársela con el botón
            boton();
            comprobar("el botón la quita y la guarda en el inventario", sv(p -> Puesta.de(p) == null && contar(p, Mochila.OBJETO.asItem()) == 1));
            comprobar("conserva lo de dentro", sv(p -> {
                for (int k = 0; k < 36; k++) if (p.getInventory().getItem(k).is(Mochila.OBJETO)) {
                    Contenido c = Contenido.deObjeto(p.getInventory().getItem(k));
                    return c.getItem(0).getCount() == 3 && c.getItem(26).getCount() == 12;
                }
                return false;
            }));

            // ponerla en el suelo
            sv(p -> {
                for (int k = 0; k < 36; k++) if (p.getInventory().getItem(k).is(Mochila.OBJETO)) {
                    ItemStack s = p.getInventory().getItem(k).copy();
                    p.getInventory().setItem(k, ItemStack.EMPTY);
                    p.setItemInHand(InteractionHand.MAIN_HAND, s);
                    break;
                }
                return 0;
            });
            context.waitTicks(4);
            context.getInput().lookAt(0F, 40F);
            usar(false);
            BlockPos bloque = buscarBloque(inicio, 5);
            comprobar("clic derecho la pone en el suelo", bloque != null);
            if (bloque != null) {
                context.waitTicks(5);
                context.takeScreenshot("06_bloque");
                comprobar("el bloque conserva lo de dentro", sv(p -> p.level().getBlockEntity(bloque) instanceof MochilaBlockEntity b && b.contenido().getItem(0).getCount() == 3));
                context.getInput().lookAt(bloque);
                usar(false);
                context.waitForScreen(MochilaScreen.class);
                context.takeScreenshot("07_interfaz_bloque");
                cerrar();
                cmd("gamemode creative @a");
                cmd("setblock " + (bloque.getX() + 1) + " " + (bloque.getY() + 1) + " " + bloque.getZ() + " minecraft:air");
                sv(p -> { p.level().explode(null, bloque.getX() + 0.5, bloque.getY() + 1.5, bloque.getZ() + 0.5, 4F, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return 0; });
                context.waitTicks(5);
                comprobar("una explosión no la rompe", sv(p -> p.level().getBlockState(bloque).is(Mochila.BLOQUE)));
                cmd("gamemode survival @a");
                boolean roto = sv(p -> p.gameMode.destroyBlock(bloque));
                context.waitTicks(2);
                comprobar("al picarla suelta la mochila con todo, invulnerable", roto && sv(p -> {
                    for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, new AABB(bloque).inflate(6)))
                        if (e.getItem().is(Mochila.OBJETO)) return e.isInvulnerable() && Contenido.deObjeto(e.getItem()).getItem(0).getCount() == 3;
                    for (int k = 0; k < 36; k++) if (p.getInventory().getItem(k).is(Mochila.OBJETO)) return true;
                    return false;
                }));
            }

            // morir en lava
            System.out.println("PRUEBA DATO keep_inventory del mundo de prueba = " + sv(p -> ((net.minecraft.server.level.ServerLevel) p.level()).getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)));
            cmd("gamerule minecraft:keep_inventory false");
            System.out.println("PRUEBA DATO keep_inventory ahora = " + sv(p -> ((net.minecraft.server.level.ServerLevel) p.level()).getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY)));
            BlockPos z = inicio.offset(40, 0, 0);
            cmd("tp @p " + (z.getX() + 0.5) + " " + z.getY() + " " + (z.getZ() + 0.5));
            context.waitTicks(60);
            sv(p -> { Puesta.quitar(p); ItemStack s = new ItemStack(Mochila.OBJETO); Contenido c = Contenido.deObjeto(s); c.setItem(5, new ItemStack(Items.EMERALD, 7)); Puesta.poner(p, c.aObjeto()); return 0; });
            context.waitTicks(10);
            BlockPos l = z.offset(6, 0, 0);
            cmd("fill " + (l.getX() - 2) + " " + (l.getY() - 2) + " " + (l.getZ() - 2) + " " + (l.getX() + 2) + " " + (l.getY() - 1) + " " + (l.getZ() + 2) + " minecraft:lava");
            cmd("tp @p " + (l.getX() + 0.5) + " " + (l.getY() - 2) + " " + (l.getZ() + 0.5));
            cmd("kill @p");
            context.waitTicks(10);
            BlockPos muerta = buscarBloque(l, 9);
            comprobar("al morir en lava queda un bloque en sitio seco con todo dentro", muerta != null && sv(p ->
                    p.level().getFluidState(muerta).isEmpty() && p.level().getBlockEntity(muerta) instanceof MochilaBlockEntity b && b.contenido().getItem(5).getCount() == 7));

            context.waitForScreen(DeathScreen.class);
            context.waitTicks(30);
            context.clickScreenButton("deathScreen.respawn");
            context.waitTicks(40);
            comprobar("al reaparecer ya no la lleva", sv(p -> Puesta.de(p) == null));

            // morir en el vacío
            sv(p -> { Puesta.poner(p, new ItemStack(Mochila.OBJETO)); return 0; });
            context.waitTicks(20);
            BlockPos suelo = sv(p -> p.blockPosition());
            cmd("execute as @p at @s run tp @s ~ -150 ~");
            cmd("kill @p");
            context.waitTicks(10);
            comprobar("al morir en el vacío queda junto al último suelo", buscarBloque(suelo, 7) != null);
            context.waitForScreen(DeathScreen.class);
            context.waitTicks(30);
            context.clickScreenButton("deathScreen.respawn");
            context.waitTicks(40);

            // peor caso: sin haber pisado nunca suelo
            sv(p -> { Puesta.quitar(p); Puesta.poner(p, new ItemStack(Mochila.OBJETO)); Puesta.de(p).ultimoSuelo = null; p.teleportTo(300.5, -150, 0.5); Puesta.de(p).ultimoSuelo = null; Puesta.alMorir(p); return 0; });
            context.waitTicks(5);
            comprobar("en el vacío sin suelo previo tampoco se pierde", buscarBloque(new BlockPos(300, -62, 0), 8) != null);
            cmd("kill @p");
            context.waitForScreen(DeathScreen.class);
            context.waitTicks(30);
            context.clickScreenButton("deathScreen.respawn");
            context.waitTicks(40);

            // con keepInventory la conserva
            cmd("gamerule minecraft:keep_inventory true");
            sv(p -> { Contenido c = Contenido.deObjeto(new ItemStack(Mochila.OBJETO)); c.setItem(1, new ItemStack(Items.CLAY_BALL, 6)); Puesta.poner(p, c.aObjeto()); return 0; });
            context.waitTicks(10);
            cmd("kill @p");
            context.waitForScreen(DeathScreen.class);
            context.waitTicks(30);
            context.clickScreenButton("deathScreen.respawn");
            context.waitTicks(40);
            comprobar("con keepInventory la conserva puesta y llena", sv(p -> Puesta.de(p) != null && Puesta.de(p).getItem(1).getCount() == 6));

            // guardar la partida con ella puesta
            sv(p -> { Contenido c = Contenido.deObjeto(new ItemStack(Mochila.OBJETO)); c.setItem(3, new ItemStack(Items.APPLE, 9)); Puesta.quitar(p); Puesta.poner(p, c.aObjeto()); return 0; });
            context.waitTicks(10);
        }
        try (TestSingleplayerContext m = partida.open()) {
            mundo = m;
            m.getClientLevel().waitForChunksRender();
            comprobar("al salir y volver a entrar sigue puesta y llena", sv(p -> Puesta.de(p) != null && Puesta.de(p).getItem(3).getCount() == 9));
            comprobar("el cliente sabe que la llevas", context.computeOnClient(c -> c.player.getAttachedOrElse(Mochila.SE_VE, false)));
        }
        System.out.println("PRUEBA FIN fallos=" + fallos.size() + " " + fallos);
        if (!fallos.isEmpty()) throw new AssertionError(fallos.toString());
    }
}
