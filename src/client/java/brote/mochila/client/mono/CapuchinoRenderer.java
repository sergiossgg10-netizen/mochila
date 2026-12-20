package brote.mochila.client.mono;

import brote.mochila.Mochila;
import brote.mochila.mono.Capuchino;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class CapuchinoRenderer extends MobRenderer<Capuchino, CapuchinoState, CapuchinoModel> {
    public static final float TAMANO = 0.8F;
    public static final Identifier PANUELO = Mochila.id("textures/entity/capuchino_panuelo.png");
    private static final Identifier[] TEXTURAS = {
            Mochila.id("textures/entity/capuchino_blanco.png"),
            Mochila.id("textures/entity/capuchino_pardo.png"),
            Mochila.id("textures/entity/capuchino_dorado.png")};

    public CapuchinoRenderer(EntityRendererProvider.Context contexto) {
        super(contexto, new CapuchinoModel(contexto.bakeLayer(CapuchinoModel.CAPA)), 0.25F);
        this.addLayer(new Panuelo(this));
    }

    public static Identifier textura(int variante) {
        return TEXTURAS[Math.floorMod(variante, TEXTURAS.length)];
    }

    @Override
    public CapuchinoState createRenderState() {
        return new CapuchinoState();
    }

    @Override
    public void extractRenderState(Capuchino mono, CapuchinoState estado, float parcial) {
        super.extractRenderState(mono, estado, parcial);
        estado.variante = mono.variante();
        estado.sentado = mono.isInSittingPose();
        estado.comiendo = mono.comiendo() > 0;
        estado.miniMochila = mono.llevaMochila();
        estado.panuelo = mono.isTame() ? mono.panuelo().getTextureDiffuseColor() : 0;
    }

    @Override
    public Identifier getTextureLocation(CapuchinoState estado) {
        return textura(estado.variante);
    }

    @Override
    protected void scale(CapuchinoState estado, PoseStack pose) {
        float t = estado.isBaby ? TAMANO * 0.55F : TAMANO;
        pose.scale(t, t, t);
    }

    /** El pañuelo de los domesticados, teñido de su color. */
    private static class Panuelo extends RenderLayer<CapuchinoState, CapuchinoModel> {
        Panuelo(RenderLayerParent<CapuchinoState, CapuchinoModel> dibujante) {
            super(dibujante);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector cola, int luz, CapuchinoState estado, float giro, float inclinacion) {
            if (estado.panuelo != 0 && !estado.isInvisible) {
                cola.order(1).submitModel(this.getParentModel(), estado, pose, RenderTypes.entityCutout(PANUELO), luz, OverlayTexture.NO_OVERLAY, estado.panuelo, null, estado.outlineColor, null);
            }
        }
    }
}
