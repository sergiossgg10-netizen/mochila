package brote.mochila.prueba;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.Heightmap;

@SuppressWarnings("UnstableApiUsage")
public class PruebaShader implements FabricClientGameTest {
    private ClientGameTestContext ctx;
    private TestSingleplayerContext mundo;

    private <T> T sv(Function<ServerPlayer, T> f) {
        return mundo.getServer().computeOnServer(s -> f.apply(s.getPlayerList().getPlayers().get(0)));
    }

    private void cmd(String c) {
        mundo.getServer().runCommand(c);
        ctx.waitTicks(2);
    }

    private void shaders(boolean si) {
        ctx.runOnClient(c -> {
            try {
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                Object cfg = iris.getMethod("getIrisConfig").invoke(null);
                cfg.getClass().getMethod("setShaderPackName", String.class).invoke(cfg, "Brote");
                cfg.getClass().getMethod("setShadersEnabled", boolean.class).invoke(cfg, si);
                cfg.getClass().getMethod("save").invoke(cfg);
                iris.getMethod("reload").invoke(null);
            } catch (Throwable e) {
                System.out.println("PRUEBA DATO no pude cambiar los shaders: " + e);
            }
        });
        ctx.waitTicks(60);
        boolean activo = ctx.computeOnClient(c -> {
            try {
                Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
                return (Boolean) api.getClass().getMethod("isShaderPackInUse").invoke(api);
            } catch (Throwable e) {
                return false;
            }
        });
        System.out.println("PRUEBA DATO shaders en uso: " + activo + " (pedido " + si + ")");
    }

    /** Pone al jugador sobre el suelo en el bioma pedido y devuelve dónde. */
    private BlockPos ir(java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> bioma, float giro, float mirada) {
        BlockPos p = sv(j -> {
            ServerLevel l = (ServerLevel) j.level();
            var r = l.findClosestBiome3d(bioma, j.blockPosition(), 4000, 32, 64);
            BlockPos b = r == null ? j.blockPosition() : r.getFirst();
            l.getChunk(b);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ());
            return new BlockPos(b.getX(), y, b.getZ());
        });
        cmd("tp @p " + (p.getX() + 0.5) + " " + (p.getY() + 1.6) + " " + (p.getZ() + 0.5) + " " + giro + " " + mirada);
        mundo.getClientLevel().waitForChunksRender(true, 4000);
        ctx.waitTicks(20);
        return p;
    }

    private void foto(String nombre, long hora, float giro, float mirada) {
        cmd("time set " + hora);
        cmd("tp @p ~ ~ ~ " + giro + " " + mirada);
        ctx.waitTicks(30);
        ctx.takeScreenshot(nombre);
    }

    private int fps(int tics) {
        ctx.waitTicks(tics);
        return ctx.computeOnClient(c -> c.getFps());
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        ctx = context;
        Path juego = FabricLoader.getInstance().getGameDir();
        System.out.println("PRUEBA DATO carpeta del juego " + juego.toAbsolutePath());
        try {
            Path destino = juego.resolve("shaderpacks/Brote");
            String origen = System.getenv("BROTE_PACK");
            if (!Files.exists(destino.resolve("shaders")) && origen != null) {
                try (var todo = Files.walk(Path.of(origen))) {
                    for (Path f : (Iterable<Path>) todo::iterator) {
                        Path d = destino.resolve(Path.of(origen).relativize(f).toString());
                        if (Files.isDirectory(f)) Files.createDirectories(d); else Files.copy(f, d);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("PRUEBA DATO no pude copiar el paquete: " + e);
        }
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(c -> { c.options.hideGui = true; });
        shaders(false);

        try (TestSingleplayerContext m = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("brote")).create()) {
            mundo = m;
            context.runOnClient(c -> c.options.renderDistance().set(6));
            m.getClientLevel().waitForChunksRender(true, 4000);
            cmd("gamemode spectator @a");
            cmd("gamerule minecraft:advance_time false");
            cmd("gamerule minecraft:advance_weather false");
            cmd("weather clear");
            shaders(true);
            m.getClientLevel().waitForChunksRender(true, 4000);

            ir(b -> b.is(BiomeTags.IS_FOREST), -150, 8);
            foto("01_bosque_manana", 1200, -150, 8);
            foto("02_bosque_mediodia", 6000, -150, 8);
            foto("03_bosque_mediodia_hierba", 6000, -150, 35);
            foto("04_bosque_atardecer", 12300, 90, 2);
            cmd("setblock ~2 ~-2 ~3 minecraft:lantern");
            cmd("setblock ~-2 ~-2 ~4 minecraft:campfire");
            cmd("setblock ~0 ~-2 ~6 minecraft:torch");
            foto("05_bosque_noche", 18000, 180, 20);
            cmd("weather rain");
            ctx.waitTicks(60);
            foto("06_bosque_lluvia", 6000, -150, 8);
            cmd("weather clear");
            ctx.waitTicks(60);

            ir(b -> b.is(BiomeTags.IS_RIVER), 90, 25);
            cmd("tp @p ~ ~2 ~");
            foto("07_rio_mediodia", 6000, -60, 25);
            foto("08_rio_atardecer", 12200, 90, 12);
            cmd("tp @p ~ ~-3 ~");
            foto("09_bajo_el_agua", 6000, 90, 0);
            cmd("tp @p ~ ~3 ~");

            ir(b -> b.is(BiomeTags.IS_JUNGLE), 30, 5);
            foto("10_jungla", 5000, 30, 5);

            // comparar con y sin shaders en el mismo sitio
            ir(b -> b.is(BiomeTags.IS_FOREST), -150, 8);
            cmd("time set 6000");
            int con = fps(200);
            context.takeScreenshot("11_con_shaders");
            shaders(false);
            mundo.getClientLevel().waitForChunksRender(true, 4000);
            int sin = fps(200);
            context.takeScreenshot("12_sin_shaders");
            System.out.println("PRUEBA DATO fps en este servidor sin gráfica (no es un PC real): con " + con + ", sin " + sin);
        }
        System.out.println("PRUEBA FIN SHADER");
    }
}
