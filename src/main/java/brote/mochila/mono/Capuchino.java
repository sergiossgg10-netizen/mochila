package brote.mochila.mono;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LandOnOwnersShoulderGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.parrot.ShoulderRidingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Mono capuchino: vive en la jungla, se domestica con sandía y se te sube al hombro. */
public class Capuchino extends ShoulderRidingEntity {
    public static final int VARIANTES = 3;
    private static final int TICS_COMIENDO = 50;
    private static final byte AVISO_COMER = 90;

    private static final EntityDataAccessor<Integer> VARIANTE = SynchedEntityData.defineId(Capuchino.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PANUELO = SynchedEntityData.defineId(Capuchino.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MINI_MOCHILA = SynchedEntityData.defineId(Capuchino.class, EntityDataSerializers.BOOLEAN);

    /** Tics que le quedan comiendo. Se cuenta por separado en cada lado, sin mandar nada más por la red. */
    private int comiendo;

    public Capuchino(EntityType<? extends Capuchino> tipo, Level mundo) {
        super(tipo, mundo);
        this.setTame(false, false);
    }

    public static AttributeSupplier.Builder atributos() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.SAFE_FALL_DISTANCE, 12.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TamableAnimal.TamableAnimalPanicGoal(this, 1.4));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.15, this::isFood, false));
        this.goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.3, 7.0F, 2.0F));
        this.goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(7, new LandOnOwnersShoulderGoal(this));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    public static boolean puedeAparecer(EntityType<Capuchino> tipo, LevelAccessor mundo, EntitySpawnReason motivo, BlockPos pos, RandomSource azar) {
        return mundo.getBlockState(pos.below()).is(BlockTags.PARROTS_SPAWNABLE_ON) && mundo.getRawBrightness(pos, 0) > 8;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor mundo, DifficultyInstance dificultad, EntitySpawnReason motivo, SpawnGroupData grupo) {
        this.ponerVariante(this.random.nextInt(VARIANTES));
        return super.finalizeSpawn(mundo, dificultad, motivo, grupo);
    }

    // ---------------------------------------------------------------- datos

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, 0);
        builder.define(PANUELO, DyeColor.RED.getId());
        builder.define(MINI_MOCHILA, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putInt("variante", this.variante());
        salida.putInt("panuelo", this.panuelo().getId());
        salida.putBoolean("mini_mochila", this.llevaMochila());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        this.ponerVariante(entrada.getIntOr("variante", 0));
        this.entityData.set(PANUELO, entrada.getIntOr("panuelo", DyeColor.RED.getId()));
        this.entityData.set(MINI_MOCHILA, entrada.getBooleanOr("mini_mochila", false));
    }

    public int variante() {
        return this.entityData.get(VARIANTE);
    }

    public void ponerVariante(int variante) {
        this.entityData.set(VARIANTE, Math.floorMod(variante, VARIANTES));
    }

    public DyeColor panuelo() {
        return DyeColor.byId(this.entityData.get(PANUELO));
    }

    public boolean llevaMochila() {
        return this.entityData.get(MINI_MOCHILA);
    }

    public int comiendo() {
        return this.comiendo;
    }

    /** Resume cómo es el mono guardado en un hombro en un solo número; 0 si no hay mono. */
    public static int resumir(CompoundTag guardado) {
        if (guardado.isEmpty() || !Monos.ID_CAPUCHINO.equals(guardado.getStringOr("id", ""))) {
            return 0;
        }
        return 1 | guardado.getIntOr("variante", 0) << 1 | guardado.getIntOr("panuelo", 14) << 3 | (guardado.getBooleanOr("mini_mochila", false) ? 128 : 0);
    }

    // ---------------------------------------------------------------- comportamiento

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.comiendo > 0) {
            this.comiendo--;
            if (!this.level().isClientSide()) {
                this.getNavigation().stop();
                if (this.comiendo % 8 == 4) {
                    this.playSound(SoundEvents.GENERIC_EAT.value(), 0.4F, 1.5F);
                }
            }
        }
    }

    private void comer() {
        this.comiendo = TICS_COMIENDO;
        this.level().broadcastEntityEvent(this, AVISO_COMER);
    }

    @Override
    public void handleEntityEvent(byte aviso) {
        if (aviso == AVISO_COMER) {
            this.comiendo = TICS_COMIENDO;
        } else {
            super.handleEntityEvent(aviso);
        }
    }

    @Override
    public boolean isFood(ItemStack objeto) {
        return objeto.is(Items.MELON_SLICE);
    }

    @Override
    public InteractionResult mobInteract(Player jugador, InteractionHand mano) {
        ItemStack objeto = jugador.getItemInHand(mano);
        boolean cliente = this.level().isClientSide();

        if (!this.isTame()) {
            if (!this.isFood(objeto) || this.comiendo > 0) {
                return super.mobInteract(jugador, mano);
            }
            if (!cliente) {
                this.usePlayerItem(jugador, mano, objeto);
                this.comer();
                this.setPersistenceRequired();
                if (this.random.nextInt(3) == 0) {
                    this.tame(jugador);
                    this.getNavigation().stop();
                    this.setOrderedToSit(true);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    this.level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.SUCCESS;
        }

        if (!this.isOwnedBy(jugador)) {
            return super.mobInteract(jugador, mano);
        }

        DyeColor tinte = objeto.get(DataComponents.DYE);
        if (tinte != null) {
            if (tinte == this.panuelo()) {
                return InteractionResult.PASS;
            }
            if (!cliente) {
                this.entityData.set(PANUELO, tinte.getId());
                this.usePlayerItem(jugador, mano, objeto);
            }
            return InteractionResult.SUCCESS;
        }
        if (objeto.is(Items.LEATHER) && !this.llevaMochila() && !this.isBaby()) {
            if (!cliente) {
                this.entityData.set(MINI_MOCHILA, true);
                this.usePlayerItem(jugador, mano, objeto);
                this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (objeto.is(Items.SHEARS) && this.llevaMochila()) {
            if (this.level() instanceof ServerLevel servidor) {
                this.entityData.set(MINI_MOCHILA, false);
                this.spawnAtLocation(servidor, Items.LEATHER);
                this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (this.isFood(objeto)) {
            if (this.getHealth() < this.getMaxHealth()) {
                if (!cliente) {
                    this.heal(4.0F);
                    this.usePlayerItem(jugador, mano, objeto);
                    this.comer();
                }
                return InteractionResult.SUCCESS;
            }
            InteractionResult resultado = super.mobInteract(jugador, mano);
            if (resultado.consumesAction() && !cliente) {
                this.comer();
            }
            return resultado;
        }

        InteractionResult resultado = super.mobInteract(jugador, mano);
        if (resultado.consumesAction() || mano != InteractionHand.MAIN_HAND) {
            return resultado;
        }
        if (!cliente) {
            if (jugador.isShiftKeyDown() && objeto.isEmpty() && !this.isBaby() && jugador instanceof ServerPlayer dueno) {
                this.setOrderedToSit(false);
                this.setInSittingPose(false);
                this.setEntityOnShoulder(dueno);
            } else {
                this.setOrderedToSit(!this.isOrderedToSit());
                this.jumping = false;
                this.getNavigation().stop();
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canSitOnShoulder() {
        return super.canSitOnShoulder() && !this.isBaby() && this.comiendo == 0;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel mundo, AgeableMob otro) {
        Capuchino cria = Monos.CAPUCHINO.create(mundo, EntitySpawnReason.BREEDING);
        if (cria != null) {
            cria.ponerVariante(this.random.nextBoolean() || !(otro instanceof Capuchino pareja) ? this.variante() : pareja.variante());
            if (this.isTame()) {
                cria.setOwnerReference(this.getOwnerReference());
                cria.setTame(true, true);
                cria.entityData.set(PANUELO, this.panuelo().getId());
            }
        }
        return cria;
    }

    @Override
    protected void dropEquipment(ServerLevel mundo) {
        super.dropEquipment(mundo);
        if (this.llevaMochila()) {
            this.spawnAtLocation(mundo, Items.LEATHER);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Monos.HABLA;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource causa) {
        return Monos.HERIDO;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Monos.MUERE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    public float getVoicePitch() {
        return (this.random.nextFloat() - this.random.nextFloat()) * 0.15F + (this.isBaby() ? 1.95F : 1.7F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }
}
