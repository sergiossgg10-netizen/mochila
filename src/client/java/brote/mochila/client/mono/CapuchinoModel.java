package brote.mochila.client.mono;

import brote.mochila.Mochila;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** El mono: de pie anda a cuatro patas; sentado y comiendo se pone derecho. */
public class CapuchinoModel extends EntityModel<CapuchinoState> {
    public static final ModelLayerLocation CAPA = new ModelLayerLocation(Mochila.id("capuchino"), "main");
    private static final float GRADO = Mth.DEG_TO_RAD;
    private static final float[] COLA_DE_PIE = {38, 24, 36, 62, 70};
    private static final float[] COLA_SENTADO = {4, 22, 52, 62, 60};

    private final ModelPart cuerpo;
    private final ModelPart miniMochila;
    private final ModelPart cabeza;
    private final ModelPart brazoDerecho;
    private final ModelPart brazoIzquierdo;
    private final ModelPart pataDerecha;
    private final ModelPart pataIzquierda;
    private final ModelPart piernas;
    private final ModelPart sandia;
    private final ModelPart[] cola = new ModelPart[5];

    public CapuchinoModel(ModelPart raiz) {
        super(raiz);
        this.cuerpo = raiz.getChild("cuerpo");
        this.miniMochila = this.cuerpo.getChild("mini_mochila");
        this.cabeza = raiz.getChild("cabeza");
        this.brazoDerecho = raiz.getChild("brazo_derecho");
        this.brazoIzquierdo = raiz.getChild("brazo_izquierdo");
        this.pataDerecha = raiz.getChild("pata_derecha");
        this.pataIzquierda = raiz.getChild("pata_izquierda");
        this.piernas = raiz.getChild("piernas");
        this.sandia = raiz.getChild("sandia");
        ModelPart tramo = raiz;
        for (int i = 0; i < 5; i++) {
            tramo = tramo.getChild("cola_" + i);
            this.cola[i] = tramo;
        }
    }

    public static LayerDefinition crear() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();

        PartDefinition cuerpo = raiz.addOrReplaceChild("cuerpo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, -7, -2, 4, 7, 4)
                .texOffs(42, 5).addBox(-2, -6.9F, -2, 4, 1, 4, new CubeDeformation(0.3F, 0.1F, 0.3F))
                .texOffs(58, 8).addBox(-1, -5.9F, -2.9F, 2, 1, 1, new CubeDeformation(0.1F, 0.15F, -0.15F)), PartPose.offset(0, 17.5F, 4));
        cuerpo.addOrReplaceChild("mini_mochila", CubeListBuilder.create()
                .texOffs(16, 9).addBox(-1.5F, -5.2F, 1.9F, 3, 3, 2, new CubeDeformation(0.1F, 0.2F, -0.2F))
                .texOffs(6, 11).addBox(-2, -6.5F, 2.4F, 4, 1, 1, new CubeDeformation(0, 0.1F, 0.2F)), PartPose.ZERO);

        raiz.addOrReplaceChild("cabeza", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-2.5F, -5, -3, 5, 5, 4)
                .texOffs(34, 6).addBox(-1.5F, -2.15F, -3.8F, 3, 2, 1)
                .texOffs(60, 0).addBox(-3.35F, -3.7F, -1.2F, 1, 2, 1, new CubeDeformation(-0.05F, -0.15F, 0))
                .texOffs(60, 0).mirror().addBox(2.35F, -3.7F, -1.2F, 1, 2, 1, new CubeDeformation(-0.05F, -0.15F, 0)), PartPose.offset(0, 17.6F, -3.6F));

        CubeDeformation gordo = new CubeDeformation(0.2F);
        CubeListBuilder brazo = CubeListBuilder.create().texOffs(34, 0).addBox(-0.5F, 0, -0.5F, 1, 5, 1, gordo);
        CubeListBuilder pata = CubeListBuilder.create().texOffs(38, 0).addBox(-0.5F, 0, -0.5F, 1, 5, 1, gordo);
        raiz.addOrReplaceChild("brazo_derecho", brazo, PartPose.offset(-1.25F, 18.8F, -1.9F));
        raiz.addOrReplaceChild("brazo_izquierdo", brazo, PartPose.offset(1.25F, 18.8F, -1.9F));
        raiz.addOrReplaceChild("pata_derecha", pata, PartPose.offset(-1.25F, 18.8F, 3));
        raiz.addOrReplaceChild("pata_izquierda", pata, PartPose.offset(1.25F, 18.8F, 3));

        // piernas dobladas: solo se ven al sentarse
        raiz.addOrReplaceChild("piernas", CubeListBuilder.create()
                .texOffs(42, 0).addBox(-2.5F, 22.8F, -4, 1, 1, 4, gordo)
                .texOffs(42, 0).addBox(1.5F, 22.8F, -4, 1, 1, 4, gordo)
                .texOffs(52, 0).addBox(-2.5F, 20.9F, -2.8F, 1, 2, 3, new CubeDeformation(0.2F, 0, 0))
                .texOffs(52, 0).addBox(1.5F, 20.9F, -2.8F, 1, 2, 3, new CubeDeformation(0.2F, 0, 0)), PartPose.ZERO);
        raiz.addOrReplaceChild("sandia", CubeListBuilder.create().texOffs(26, 9).addBox(-1.5F, -1.5F, -1, 3, 3, 2), PartPose.offset(0, 19, -5.2F));

        PartDefinition tramo = raiz;
        int[][] dibujo = {{36, 10}, {44, 10}, {52, 10}, {58, 5}, {0, 11}};
        int[] largo = {3, 3, 3, 2, 2};
        for (int i = 0; i < 5; i++) {
            tramo = tramo.addOrReplaceChild("cola_" + i, CubeListBuilder.create().texOffs(dibujo[i][0], dibujo[i][1])
                    .addBox(-0.5F, -0.5F, 0, 1, 1, largo[i], new CubeDeformation(-0.01F * i)), i == 0 ? PartPose.offset(0, 16.2F, 3.6F) : PartPose.offset(0, 0, largo[i - 1] - 0.35F));
        }
        return LayerDefinition.create(malla, 64, 64);
    }

    @Override
    public void setupAnim(CapuchinoState s) {
        super.setupAnim(s);
        boolean derecho = s.sentado || s.comiendo;
        this.miniMochila.visible = s.miniMochila;
        this.sandia.visible = s.comiendo;
        this.piernas.visible = derecho;
        this.pataDerecha.visible = !derecho;
        this.pataIzquierda.visible = !derecho;

        this.cabeza.yRot = s.yRot * GRADO;
        this.cabeza.xRot = s.xRot * GRADO;
        float vaiven = Mth.sin(s.ageInTicks * 0.07F);
        float[] curva = derecho ? COLA_SENTADO : COLA_DE_PIE;
        for (int i = 0; i < 5; i++) {
            this.cola[i].xRot = curva[i] * GRADO;
        }
        this.cola[0].yRot = vaiven * 0.22F;
        this.cola[2].xRot += vaiven * 0.12F;

        if (!derecho) {
            this.cuerpo.xRot = Mth.HALF_PI;
            float paso = s.walkAnimationPos * 1.1F;
            float fuerza = Math.min(s.walkAnimationSpeed, 1.0F) * 1.1F;
            this.brazoDerecho.xRot = Mth.cos(paso) * fuerza;
            this.brazoIzquierdo.xRot = -Mth.cos(paso) * fuerza;
            this.pataDerecha.xRot = -Mth.cos(paso) * fuerza;
            this.pataIzquierda.xRot = Mth.cos(paso) * fuerza;
            return;
        }

        this.cuerpo.setPos(0, 24, 0);
        this.cuerpo.xRot = 10 * GRADO;
        this.cabeza.setPos(0, 17.4F, 0);
        this.cola[0].setPos(0, 23.2F, 1.6F);
        this.brazoDerecho.setPos(-2.2F, 17.8F, -0.6F);
        this.brazoIzquierdo.setPos(2.2F, 17.8F, -0.6F);
        if (s.comiendo) {
            float bocado = Mth.sin(s.ageInTicks * 0.8F);
            this.brazoDerecho.xRot = (-66 - bocado * 6) * GRADO;
            this.brazoIzquierdo.xRot = (-66 - bocado * 6) * GRADO;
            this.brazoDerecho.zRot = -14 * GRADO;
            this.brazoIzquierdo.zRot = 14 * GRADO;
            this.sandia.y -= 0.4F + bocado * 0.4F;
            this.cabeza.xRot = (8 + bocado * 5) * GRADO;
            this.cabeza.yRot = 0;
        } else {
            this.brazoDerecho.xRot = -22 * GRADO;
            this.brazoIzquierdo.xRot = -22 * GRADO;
        }
    }
}
