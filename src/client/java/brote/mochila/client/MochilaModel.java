package brote.mochila.client;

import brote.mochila.Diseno;
import brote.mochila.Mochila;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/** Las cajas de la mochila puesta, medidas desde el cuello del jugador. Todos los diseños comparten las mismas. */
public class MochilaModel extends EntityModel<AvatarRenderState> {
    public MochilaModel(ModelPart raiz) {
        super(raiz);
    }

    public static Identifier textura(Diseno diseno) {
        return Mochila.id("textures/entity/mochila" + diseno.sufijo() + ".png");
    }

    public static ModelLayerLocation capa(Diseno diseno) {
        return new ModelLayerLocation(Mochila.id("mochila" + diseno.sufijo()), "main");
    }

    public static LayerDefinition crear(Diseno diseno) {
        CubeListBuilder cajas = CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, 1.5F, 3.15F, 9.0F, 10.0F, 4.0F, new CubeDeformation(0F))
                .texOffs(38, 14).addBox(-3.5F, 7F, 6.95F, 7.0F, 4.0F, 2.0F, new CubeDeformation(0F))
                .texOffs(32, 0).addBox(-5F, 0.9F, 2.85F, 10.0F, 3.0F, 5.0F, new CubeDeformation(0F))
                .texOffs(0, 14).addBox(4.35F, 6F, 3.75F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0F))
                .texOffs(10, 14).addBox(-6.35F, 6F, 3.75F, 2.0F, 5.0F, 3.0F, new CubeDeformation(0F))
                .texOffs(0, 22).addBox(-5.5F, -2F, 3.75F, 11.0F, 3.0F, 3.0F, new CubeDeformation(0F))
                .texOffs(20, 14).addBox(2.05F, -1.7F, -3.5F, 2.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F))
                .texOffs(26, 0).addBox(2.05F, -1.5F, -3.9F, 2.0F, 11.0F, 1.0F, new CubeDeformation(-0.15F))
                .texOffs(20, 14).addBox(2.05F, 8.9F, -3.05F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F))
                .texOffs(20, 14).addBox(-4.05F, -1.7F, -3.5F, 2.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F))
                .texOffs(26, 0).addBox(-4.05F, -1.5F, -3.9F, 2.0F, 11.0F, 1.0F, new CubeDeformation(-0.15F))
                .texOffs(20, 14).addBox(-4.05F, 8.9F, -3.05F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F))
                .texOffs(28, 22).addBox(-4F, 4.4F, -4F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F));
        switch (diseno) {
            case SELVA -> cajas
                    .texOffs(32, 8).addBox(0.8F, -2.75F, 4.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F))
                    .texOffs(44, 8).addBox(0.0F, -3.15F, 4.9F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.2F, -0.25F, 0.0F))
                    .texOffs(52, 8).addBox(-5.0F, 5.6F, 7.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, -0.15F));
            case TEMPLO -> cajas
                    .texOffs(32, 8).addBox(4.95F, 1.3F, 4.2F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.15F, 0.1F, 0.0F))
                    .texOffs(38, 8).addBox(-5.95F, 1.3F, 4.2F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.15F, 0.1F, 0.0F));
            case CAPUCHINO -> cajas
                    .texOffs(32, 8).addBox(4.4F, 2.0F, 4.6F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.2F))
                    .texOffs(38, 8).addBox(-6.4F, 2.0F, 4.6F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.2F))
                    .texOffs(44, 8).addBox(5.4F, -1.4F, 3.95F, 1.0F, 4.0F, 2.0F, new CubeDeformation(0.2F, 0.2F, -0.25F));
            case MINERO -> cajas
                    .texOffs(46, 20).addBox(6.7F, 4.8F, 3.4F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, 0.0F))
                    .texOffs(56, 8).addBox(6.7F, 5.8F, 6.45F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F))
                    .texOffs(32, 8).addBox(-3.7F, 3.8F, 6.9F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.1F, -0.2F, -0.25F));
            case NETHER -> cajas
                    .texOffs(32, 8).addBox(-6.0F, -1.6F, 4.8F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.2F, 0.2F))
                    .texOffs(38, 8).addBox(-6.5F, -3.6F, 4.8F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.2F, 0.2F, 0.2F))
                    .texOffs(42, 8).addBox(4.0F, -1.6F, 4.8F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.2F, 0.2F))
                    .texOffs(48, 8).addBox(5.5F, -3.6F, 4.8F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.2F, 0.2F, 0.2F));
            case END -> cajas
                    .texOffs(32, 8).addBox(-1.5F, -3.9F, 3.9F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                    .texOffs(44, 8).addBox(-0.5F, -4.7F, 4.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F, -0.1F, 0.2F));
            case TORTUGA -> cajas
                    .texOffs(32, 8).addBox(1.6F, -3.1F, 4.4F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.2F, 0.1F, -0.2F))
                    .texOffs(44, 8).addBox(2.6F, -4.2F, 5.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, 0.0F))
                    .texOffs(48, 8).addBox(-3.6F, -3.9F, 4.8F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                    .texOffs(52, 8).addBox(-4.6F, -3.1F, 5.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.1F, 0.0F));
            default -> { }
        }
        MeshDefinition malla = new MeshDefinition();
        malla.getRoot().addOrReplaceChild("mochila", cajas, PartPose.ZERO);
        return LayerDefinition.create(malla, 64, 64);
    }
}
