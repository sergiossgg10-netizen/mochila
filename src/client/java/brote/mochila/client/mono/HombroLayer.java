package brote.mochila.client.mono;

import brote.mochila.client.MochilaClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.DyeColor;

/** Dibuja el mono sentado en el hombro del jugador. */
public class HombroLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final CapuchinoModel modelo;

    public HombroLayer(RenderLayerParent<AvatarRenderState, PlayerModel> dibujante, CapuchinoModel modelo) {
        super(dibujante);
        this.modelo = modelo;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector cola, int luz, AvatarRenderState jugador, float giro, float inclinacion) {
        Integer hombros = jugador.getData(MochilaClient.MONOS);
        if (hombros == null || hombros == 0 || jugador.isInvisible) {
            return;
        }
        this.mono(pose, cola, luz, jugador, hombros & 255, giro, inclinacion, 1);
        this.mono(pose, cola, luz, jugador, hombros >> 8 & 255, giro, inclinacion, -1);
    }

    private void mono(PoseStack pose, SubmitNodeCollector cola, int luz, AvatarRenderState jugador, int datos, float giro, float inclinacion, int lado) {
        if (datos == 0) {
            return;
        }
        CapuchinoState s = new CapuchinoState();
        s.variante = datos >> 1 & 3;
        s.miniMochila = (datos & 128) != 0;
        s.panuelo = DyeColor.byId(datos >> 3 & 15).getTextureDiffuseColor();
        s.sentado = true;
        s.ageInTicks = jugador.ageInTicks;
        s.yRot = giro * 0.6F;
        s.xRot = inclinacion * 0.5F;
        s.outlineColor = jugador.outlineColor;

        pose.pushPose();
        pose.translate(lado * 0.41F, jugador.isCrouching ? 0.17F : -0.03F, 0.0F);
        pose.scale(CapuchinoRenderer.TAMANO, CapuchinoRenderer.TAMANO, CapuchinoRenderer.TAMANO);
        pose.translate(0.0F, -1.5F, 0.0F);
        cola.submitModel(this.modelo, s, pose, RenderTypes.entityCutout(CapuchinoRenderer.textura(s.variante)), luz, OverlayTexture.NO_OVERLAY, s.outlineColor, null);
        cola.order(1).submitModel(this.modelo, s, pose, RenderTypes.entityCutout(CapuchinoRenderer.PANUELO), luz, OverlayTexture.NO_OVERLAY, s.panuelo, null, s.outlineColor, null);
        pose.popPose();
    }
}
