package brote.mochila.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dibuja la mochila pegada al cuerpo, por fuera de la armadura. */
public class MochilaLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final MochilaModel modelo;

    public MochilaLayer(RenderLayerParent<AvatarRenderState, PlayerModel> dibujante, MochilaModel modelo) {
        super(dibujante);
        this.modelo = modelo;
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector cola, int luz, AvatarRenderState estado, float giro, float inclinacion) {
        if (!Boolean.TRUE.equals(estado.getData(MochilaClient.LLEVA_MOCHILA))) {
            return;
        }
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        cola.submitModel(this.modelo, estado, pose, RenderTypes.armorCutoutNoCull(MochilaModel.TEXTURA), luz, OverlayTexture.NO_OVERLAY, estado.outlineColor, null);
        pose.popPose();
    }
}
