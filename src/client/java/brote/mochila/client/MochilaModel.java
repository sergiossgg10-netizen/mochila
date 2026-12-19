package brote.mochila.client;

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

/** Las cajas de la mochila puesta, medidas desde el cuello del jugador. */
public class MochilaModel extends EntityModel<AvatarRenderState> {
    public static final Identifier TEXTURA = Mochila.id("textures/entity/mochila.png");
    public static final ModelLayerLocation CAPA = new ModelLayerLocation(Mochila.id("mochila"), "main");

    public MochilaModel(ModelPart raiz) {
        super(raiz);
    }

    public static LayerDefinition crear() {
        MeshDefinition malla = new MeshDefinition();
        malla.getRoot().addOrReplaceChild("mochila", CubeListBuilder.create()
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
                .texOffs(28, 22).addBox(-4F, 4.4F, -4F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        return LayerDefinition.create(malla, 64, 64);
    }
}
