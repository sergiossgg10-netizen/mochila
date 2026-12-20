package brote.mochila.client;

import brote.mochila.Diseno;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Dibuja la mochila pegada al cuerpo, por fuera de la armadura. */
public class MochilaLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final Map<Diseno, MochilaModel> modelos = new EnumMap<>(Diseno.class);
    private final Map<Diseno, RenderType> texturas = new EnumMap<>(Diseno.class);

    public MochilaLayer(RenderLayerParent<AvatarRenderState, PlayerModel> dibujante, EntityRendererProvider.Context contexto) {
        super(dibujante);
        for (Diseno diseno : Diseno.values()) {
            this.modelos.put(diseno, new MochilaModel(contexto.bakeLayer(MochilaModel.capa(diseno))));
            this.texturas.put(diseno, RenderTypes.armorCutoutNoCull(MochilaModel.textura(diseno)));
        }
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector cola, int luz, AvatarRenderState estado, float giro, float inclinacion) {
        Diseno diseno = estado.getData(MochilaClient.LLEVA_MOCHILA);
        if (diseno == null) {
            return;
        }
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        cola.submitModel(this.modelos.get(diseno), estado, pose, this.texturas.get(diseno), luz, OverlayTexture.NO_OVERLAY, estado.outlineColor, null);
        pose.popPose();
    }
}
