package brote.mochila.mono;

import brote.mochila.Mochila;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

/** Registros del mono capuchino. */
public final class Monos {
    public static final String ID_CAPUCHINO = Mochila.MOD_ID + ":capuchino";

    private static final ResourceKey<EntityType<?>> CLAVE = ResourceKey.create(Registries.ENTITY_TYPE, Mochila.id("capuchino"));
    private static final ResourceKey<Item> CLAVE_HUEVO = ResourceKey.create(Registries.ITEM, Mochila.id("huevo_capuchino"));

    public static final SoundEvent HABLA = sonido("habla");
    public static final SoundEvent HERIDO = sonido("herido");
    public static final SoundEvent MUERE = sonido("muere");

    /** Va en el cupo de animales del juego: no añade criaturas de más, se reparte las que ya habría. */
    public static final EntityType<Capuchino> CAPUCHINO = Registry.register(BuiltInRegistries.ENTITY_TYPE, CLAVE,
            FabricEntityType.Builder.<Capuchino>createMob(Capuchino::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Capuchino::puedeAparecer)
                            .defaultAttributes(Capuchino::atributos))
                    .sized(0.5F, 0.65F).eyeHeight(0.5F).clientTrackingRange(6).noLootTable().build(CLAVE));

    public static final Item HUEVO = Registry.register(BuiltInRegistries.ITEM, CLAVE_HUEVO,
            new SpawnEggItem(new Item.Properties().setId(CLAVE_HUEVO).spawnEgg(CAPUCHINO)));

    /** Qué monos lleva cada jugador: los 8 primeros bits son el hombro izquierdo y los 8 siguientes el derecho. */
    public static final AttachmentType<Integer> HOMBROS = AttachmentRegistry.create(Mochila.id("hombros"), b -> b
            .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

    private Monos() {
    }

    private static SoundEvent sonido(String nombre) {
        var id = Mochila.id("entity.capuchino." + nombre);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void iniciar() {
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), MobCategory.CREATURE, CAPUCHINO, 30, 2, 3);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(salida -> salida.accept(HUEVO));
    }

    /** Avisa a los demás solo cuando cambia quién va en el hombro. */
    public static void tic(ServerPlayer jugador) {
        int ahora = Capuchino.resumir(jugador.getShoulderEntityLeft()) | Capuchino.resumir(jugador.getShoulderEntityRight()) << 8;
        if (ahora != jugador.getAttachedOrElse(HOMBROS, 0)) {
            if (ahora == 0) {
                jugador.removeAttached(HOMBROS);
            } else {
                jugador.setAttached(HOMBROS, ahora);
            }
        }
    }
}
