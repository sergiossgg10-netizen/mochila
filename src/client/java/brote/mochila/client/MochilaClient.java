package brote.mochila.client;

import brote.mochila.AbrirMochila;
import brote.mochila.Mochila;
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
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

public class MochilaClient implements ClientModInitializer {
    /** Si el jugador que se va a dibujar lleva mochila. */
    public static final RenderStateDataKey<Boolean> LLEVA_MOCHILA = RenderStateDataKey.create(() -> "lleva mochila");

    private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(Mochila.id("mochila"));
    private static final KeyMapping ABRIR = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.mochila.abrir", InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORIA));

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void onInitializeClient() {
        MenuScreens.register(Mochila.MENU, MochilaScreen::new);
        ModelLayerRegistry.registerModelLayer(MochilaModel.CAPA, MochilaModel::crear);

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((tipo, dibujante, registro, contexto) -> {
            if (dibujante instanceof AvatarRenderer) {
                registro.register(new MochilaLayer((AvatarRenderer) dibujante, new MochilaModel(contexto.bakeLayer(MochilaModel.CAPA))));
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
