package brote.mochila.client;

import brote.mochila.AbrirMochila;
import brote.mochila.Diseno;
import brote.mochila.Mochila;
import brote.mochila.client.mono.CapuchinoModel;
import brote.mochila.client.mono.CapuchinoRenderer;
import brote.mochila.client.mono.HombroLayer;
import brote.mochila.mono.Monos;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public class MochilaClient implements ClientModInitializer {
    /** Qué mochila lleva el jugador que se va a dibujar; vacío si no lleva. */
    public static final RenderStateDataKey<Diseno> LLEVA_MOCHILA = RenderStateDataKey.create(() -> "lleva mochila");
    /** Los monos que lleva en los hombros. */
    public static final RenderStateDataKey<Integer> MONOS = RenderStateDataKey.create(() -> "monos en los hombros");

    private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(Mochila.id("mochila"));
    private static final KeyMapping ABRIR = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.mochila.abrir", InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORIA));

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitializeClient() {
        MenuScreens.register(Mochila.MENU, MochilaScreen::new);
        for (Diseno diseno : Diseno.values()) {
            ModelLayerRegistry.registerModelLayer(MochilaModel.capa(diseno), () -> MochilaModel.crear(diseno));
        }
        ModelLayerRegistry.registerModelLayer(CapuchinoModel.CAPA, CapuchinoModel::crear);
        EntityRenderers.register(Monos.CAPUCHINO, CapuchinoRenderer::new);

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((tipo, dibujante, registro, contexto) -> {
            if (dibujante instanceof AvatarRenderer) {
                registro.register(new MochilaLayer((AvatarRenderer) dibujante, contexto));
                registro.register(new HombroLayer((AvatarRenderer) dibujante, new CapuchinoModel(contexto.bakeLayer(CapuchinoModel.CAPA))));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            while (ABRIR.consumeClick()) {
                if (cliente.player != null && cliente.player.getAttachedOrElse(Mochila.SE_VE, false)) {
                    ClientPlayNetworking.send(AbrirMochila.AVISO);
                }
            }
        });
    }
}
