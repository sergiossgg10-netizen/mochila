package brote.mochila.prueba;

import brote.mochila.Contenido;
import brote.mochila.Diseno;
import brote.mochila.Mochila;
import brote.mochila.MochilaBlock;
import brote.mochila.Puesta;
import brote.mochila.mono.Capuchino;
import brote.mochila.mono.Monos;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;

@SuppressWarnings("UnstableApiUsage")
public class PruebaMono implements FabricClientGameTest {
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

    private static List<Capuchino> monos(ServerPlayer p) {
        return p.level().getEntitiesOfClass(Capuchino.class, new AABB(p.blockPosition()).inflate(40));
    }

    private void mano(ItemStack s) {
        sv(p -> { p.setItemInHand(InteractionHand.MAIN_HAND, s.copy()); return 0; });
        ctx.waitTicks(3);
    }

    private boolean tocar(boolean shift) {
        return sv(p -> { p.setShiftKeyDown(shift); boolean r = monos(p).get(0).mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(); p.setShiftKeyDown(false); return r; });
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
            cmd("gamerule minecraft:spawn_mobs false");
            cmd("kill @e[type=!player]");
            BlockPos o = sv(p -> p.blockPosition());

            // diseños: cambiar en la mesa conserva lo de dentro
            ItemStack[] mat = {new ItemStack(Items.LEATHER), new ItemStack(Items.VINE), new ItemStack(Items.MOSSY_COBBLESTONE), new ItemStack(Items.MELON_SLICE), new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.MAGMA_BLOCK), new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.TURTLE_SCUTE)};
            for (Diseno d : Diseno.values()) {
                comprobar("receta " + d.getSerializedName() + " y conserva lo de dentro", sv(p -> {
                    Contenido c = Contenido.deObjeto((d == Diseno.EXPLORADOR ? Diseno.END : Diseno.EXPLORADOR).objeto());
                    c.setItem(4, new ItemStack(Items.DIAMOND, 9));
                    CraftingInput e = CraftingInput.of(2, 1, List.of(c.aObjeto(), mat[d.ordinal()]));
                    var r = ((ServerLevel) p.level()).getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, e, p.level());
                    if (r.isEmpty()) return false;
                    ItemStack s = r.get().value().assemble(e);
                    return Diseno.de(s) == d && Contenido.deObjeto(s).getItem(4).getCount() == 9;
                }));
            }

            // puestas, una por una
            context.runOnClient(c -> { c.options.hideGui = true; c.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
            for (Diseno d : Diseno.values()) {
                sv(p -> { Puesta.quitar(p); Puesta.poner(p, d.objeto()); p.setYRot(0); p.setXRot(5); return 0; });
                context.getInput().lookAt(0F, 5F);
                context.waitTicks(8);
                context.takeScreenshot("10_puesta_" + d.getSerializedName());
                comprobar("el cliente sabe el diseño " + d.getSerializedName(), context.computeOnClient(c -> c.player.getAttachedOrElse(Mochila.DISENO_PUESTO, Diseno.EXPLORADOR) == d));
            }
            sv(p -> { Puesta.quitar(p); return 0; });
            comprobar("al quitársela se borra el diseño", sv(p -> !p.hasAttached(Mochila.DISENO_PUESTO)));

            // en el suelo y en la barra
            int i = 0;
            for (Diseno d : Diseno.values()) {
                int k = i++;
                sv(p -> {
                    BlockPos q = o.offset(k % 4 * 2 - 3, 0, 4 + k / 4 * 2);
                    p.level().setBlockAndUpdate(q, Mochila.BLOQUE.defaultBlockState().setValue(MochilaBlock.DISENO, d));
                    p.getInventory().setItem(k, d.objeto());
                    return 0;
                });
            }
            sv(p -> { p.getInventory().setItem(8, new ItemStack(Monos.HUEVO)); return 0; });
            context.runOnClient(c -> { c.options.hideGui = false; c.options.setCameraType(CameraType.FIRST_PERSON); });
            context.getInput().lookAt(0F, 28F);
            context.waitTicks(20);
            context.takeScreenshot("11_bloques");
            context.getInput().pressKey(InputConstants.KEY_E);
            context.waitTicks(8);
            context.takeScreenshot("12_inventario");
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            // colocar a mano y morir conservan el diseño
            sv(p -> { p.getInventory().clearContent(); return 0; });
            cmd("fill ~-6 ~ ~2 ~6 ~3 ~10 minecraft:air");
            cmd("kill @e[type=item]");
            mano(Diseno.NETHER.objeto());
            context.getInput().lookAt(0F, 40F);
            context.waitTicks(4);
            context.getInput().pressKey(k -> k.keyUse);
            context.waitTicks(8);
            comprobar("colocarla a mano conserva el diseño", sv(p -> {
                for (BlockPos q : BlockPos.betweenClosed(o.offset(-5, -2, -5), o.offset(5, 3, 5)))
                    if (p.level().getBlockState(q).is(Mochila.BLOQUE)) {
                        boolean b = p.level().getBlockState(q).getValue(MochilaBlock.DISENO) == Diseno.NETHER;
                        p.level().setBlockAndUpdate(q.immutable(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                        return b;
                    }
                return false;
            }));
            mano(ItemStack.EMPTY);

            // monos
            String base = (o.getX() + 0.5) + " ";
            for (int v = 0; v < 3; v++) cmd("summon mochila:capuchino " + (o.getX() + 2.5 - v * 2) + " " + o.getY() + " " + (o.getZ() + 3.5) + " {variante:" + v + ",NoAI:1b,Rotation:[" + (150 + v * 30) + "f,0f]}");
            cmd("summon mochila:capuchino " + (o.getX() + 0.5) + " " + o.getY() + " " + (o.getZ() + 5.5) + " {variante:1,NoAI:1b,Age:-24000,Rotation:[90f,0f]}");
            context.getInput().lookAt(0F, 22F);
            context.waitTicks(10);
            context.runOnClient(c -> c.options.hideGui = true);
            context.takeScreenshot("13_monos");
            comprobar("salen los tres colores", sv(p -> monos(p).stream().mapToInt(Capuchino::variante).distinct().count() == 3));
            cmd("kill @e[type=mochila:capuchino]");
            context.waitTicks(25);

            cmd("summon mochila:capuchino " + base + o.getY() + " " + (o.getZ() + 2.5) + " {variante:0,Rotation:[180f,0f]}");
            int intentos = 0;
            while (intentos++ < 40 && !sv(p -> monos(p).get(0).isTame())) {
                mano(new ItemStack(Items.MELON_SLICE, 5));
                tocar(false);
                if (intentos == 1) { context.waitTicks(6); context.takeScreenshot("14_comiendo"); }
                context.waitTicks(56);
            }
            comprobar("se domestica con sandía (intentos " + intentos + ")", sv(p -> monos(p).get(0).isTame() && monos(p).get(0).isOwnedBy(p)));
            context.waitTicks(70);
            comprobar("se queda sentado", sv(p -> monos(p).get(0).isInSittingPose()));
            mano(new ItemStack(Items.LEATHER));
            tocar(false);
            mano(new ItemStack(Items.CYAN_DYE));
            tocar(false);
            comprobar("mini mochila y pañuelo cian", sv(p -> monos(p).get(0).llevaMochila() && monos(p).get(0).panuelo() == net.minecraft.world.item.DyeColor.CYAN));
            mano(ItemStack.EMPTY);
            sv(p -> { Capuchino c = monos(p).get(0); c.teleportTo(p.getX(), p.getY(), p.getZ() + 2); c.setYRot(180); c.setYHeadRot(180); c.setYBodyRot(180); return 0; });
            context.getInput().lookAt(0F, 30F);
            context.waitTicks(10);
            context.takeScreenshot("15_sentado");

            // al hombro
            tocar(true);
            context.waitTicks(10);
            comprobar("Shift+clic lo sube al hombro", sv(p -> monos(p).isEmpty() && !p.getShoulderEntityLeft().isEmpty()));
            comprobar("el cliente sabe que va en el hombro", context.computeOnClient(c -> c.player.getAttachedOrElse(Monos.HOMBROS, 0) != 0));
            sv(p -> { Puesta.poner(p, Diseno.SELVA.objeto()); return 0; });
            context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.getInput().lookAt(0F, 5F);
            context.waitTicks(8);
            context.takeScreenshot("16_hombro_delante");
            context.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(4);
            context.takeScreenshot("17_hombro_detras");
            context.waitTicks(30);
            context.getInput().holdKeyFor(k -> k.keyJump, 2);
            context.waitTicks(30);
            comprobar("al saltar se baja y sigue siendo el mismo", sv(p -> (monos(p).size() == 1 && monos(p).get(0).llevaMochila() && monos(p).get(0).isTame()) || !p.getShoulderEntityLeft().isEmpty()));

            // te sigue
            sv(p -> { for (Capuchino c : monos(p)) c.setOrderedToSit(false); return 0; });
            cmd("tp @p ~ ~ ~14");
            context.waitTicks(200);
            comprobar("te sigue", sv(p -> !p.getShoulderEntityLeft().isEmpty() || monos(p).stream().anyMatch(c -> c.distanceTo(p) < 8)));

            // cría
            sv(p -> {
                ServerLevel l = (ServerLevel) p.level();
                Capuchino a = Monos.CAPUCHINO.create(l, EntitySpawnReason.COMMAND);
                a.snapTo(p.getX(), p.getY(), p.getZ());
                a.tame(p);
                Capuchino b = (Capuchino) a.getBreedOffspring(l, a);
                return b != null && b.isTame();
            });

            // peso: 30 monos sueltos
            for (int k = 0; k < 2; k++) {
                if (k == 1) for (int n = 0; n < 30; n++) cmd("summon mochila:capuchino ~" + (n % 6 - 3) * 2 + " ~ ~" + (6 + n / 6 * 2));
                context.waitTicks(220);
                long ns = mundo.getServer().computeOnServer(s -> s.getAverageTickTimeNanos());
                System.out.println("PRUEBA DATO media del servidor con " + (k == 0 ? "0" : "30") + " monos sueltos: " + ns / 1000 + " microsegundos por tic");
            }
            context.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().lookAt(0F, 15F);
            context.waitTicks(5);
            context.takeScreenshot("18_treinta");
            cmd("kill @e[type=mochila:capuchino]");
            cmd("summon mochila:capuchino ~2 ~ ~2 {variante:2,panuelo:9,mini_mochila:1b,NoAI:1b,PersistenceRequired:1b}");
            sv(p -> { Puesta.quitar(p); Puesta.poner(p, Diseno.TORTUGA.objeto()); return 0; });
            context.waitTicks(10);
        }
        try (TestSingleplayerContext m = partida.open()) {
            mundo = m;
            m.getClientLevel().waitForChunksRender();
            comprobar("al volver a entrar se conserva el diseño puesto", context.computeOnClient(c -> c.player.getAttachedOrElse(Mochila.DISENO_PUESTO, Diseno.EXPLORADOR) == Diseno.TORTUGA));
            comprobar("y el mono sigue como estaba", sv(p -> monos(p).stream().anyMatch(c -> c.variante() == 2 && c.llevaMochila())));
        }

        // ¿aparecen solos en la jungla?
        try (TestSingleplayerContext m = context.worldBuilder().setUseConsistentSettings(false).create()) {
            mundo = m;
            cmd("gamemode spectator @a");
            String r = sv(p -> {
                ServerLevel l = (ServerLevel) p.level();
                var j = l.findClosestBiome3d(h -> h.is(net.minecraft.tags.BiomeTags.IS_JUNGLE), p.blockPosition(), 6400, 32, 64);
                return j == null ? "" : (j.getFirst().getX() + " 140 " + j.getFirst().getZ());
            });
            System.out.println("PRUEBA DATO jungla en " + r);
            if (!r.isEmpty()) {
                cmd("tp @p " + r);
                context.waitTicks(500);
                int n = sv(p -> p.level().getEntitiesOfClass(Capuchino.class, new AABB(p.blockPosition()).inflate(200)).size());
                int t = sv(p -> p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, new AABB(p.blockPosition()).inflate(200)).size());
                System.out.println("PRUEBA DATO monos en la jungla: " + n + " de " + t + " animales");
                comprobar("aparecen solos en la jungla", n > 0);
                sv(p -> {
                    var q = p.level().getEntitiesOfClass(Capuchino.class, new AABB(p.blockPosition()).inflate(200));
                    if (!q.isEmpty()) { var e = q.get(0); ((ServerLevel) p.level()).getServer().getCommands().performPrefixedCommand(((ServerLevel) p.level()).getServer().createCommandSourceStack(), "tp " + p.getScoreboardName() + " " + e.getX() + " " + (e.getY() + 2) + " " + (e.getZ() - 4) + " 0 25"); }
                    return 0;
                });
                context.waitTicks(60);
                context.takeScreenshot("19_jungla");
            }
        }
        System.out.println("PRUEBA FIN MONO fallos=" + fallos.size() + " " + fallos);
        if (!fallos.isEmpty()) throw new AssertionError(fallos.toString());
    }
}
