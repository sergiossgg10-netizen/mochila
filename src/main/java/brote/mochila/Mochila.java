package brote.mochila;

import brote.mochila.mono.Monos;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

public class Mochila implements ModInitializer {
    public static final String MOD_ID = "mochila";

    /** Cómo iba el horno, guardado en el objeto. */
    public static final DataComponentType<EstadoHorno> HORNO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("horno"),
            DataComponentType.<EstadoHorno>builder().persistent(EstadoHorno.CODEC).networkSynchronized(EstadoHorno.STREAM_CODEC).build());

    /** El aspecto de la mochila; si no lo lleva, es la de siempre. */
    public static final DataComponentType<Diseno> DISENO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("diseno"),
            DataComponentType.<Diseno>builder().persistent(Diseno.CODEC).networkSynchronized(Diseno.STREAM_CODEC).build());

    private static final ResourceKey<Block> CLAVE_BLOQUE = ResourceKey.create(Registries.BLOCK, id("mochila"));
    private static final ResourceKey<Item> CLAVE_OBJETO = ResourceKey.create(Registries.ITEM, id("mochila"));

    /** La resistencia tan alta hace que ninguna explosión la rompa. */
    public static final Block BLOQUE = Registry.register(BuiltInRegistries.BLOCK, CLAVE_BLOQUE, new MochilaBlock(BlockBehaviour.Properties.of()
            .setId(CLAVE_BLOQUE).strength(0.8F, 3600000.0F).sound(SoundType.WOOL).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)));

    public static final Item OBJETO = Registry.register(BuiltInRegistries.ITEM, CLAVE_OBJETO, new MochilaItem(BLOQUE, new Item.Properties()
            .setId(CLAVE_OBJETO).useBlockDescriptionPrefix().stacksTo(1).fireResistant()));

    public static final BlockEntityType<MochilaBlockEntity> ENTIDAD = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mochila"),
            FabricBlockEntityTypeBuilder.<MochilaBlockEntity>create(MochilaBlockEntity::new, BLOQUE).build());

    public static final MenuType<MochilaMenu> MENU = Registry.register(BuiltInRegistries.MENU, id("mochila"),
            new MenuType<MochilaMenu>(MochilaMenu::new, FeatureFlagSet.of()));

    /** La mochila que llevas puesta. Se guarda con tu partida. */
    public static final AttachmentType<Contenido> PUESTA = AttachmentRegistry.create(id("puesta"), b -> b
            .persistent(Contenido.CODEC).copyOnDeath());

    /** Aviso a todos los jugadores de que llevas mochila, para dibujarla. */
    public static final AttachmentType<Boolean> SE_VE = AttachmentRegistry.create(id("se_ve"), b -> b
            .persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    /** Qué diseño lleva, si no es el de siempre. */
    public static final AttachmentType<Diseno> DISENO_PUESTO = AttachmentRegistry.create(id("diseno_puesto"), b -> b
            .persistent(Diseno.CODEC).copyOnDeath().syncWith(Diseno.STREAM_CODEC, AttachmentSyncPredicate.all()));

    public static Identifier id(String nombre) {
        return Identifier.fromNamespaceAndPath(MOD_ID, nombre);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(AbrirMochila.TYPE, AbrirMochila.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AbrirMochila.TYPE, (aviso, contexto) -> Puesta.abrir(contexto.player()));

        ServerTickEvents.END_SERVER_TICK.register(servidor -> {
            for (ServerPlayer jugador : servidor.getPlayerList().getPlayers()) {
                Puesta.tic(jugador);
                Monos.tic(jugador);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entidad, causa) -> {
            if (entidad instanceof ServerPlayer jugador) {
                Puesta.alMorir(jugador);
            }
        });

        // Tirada al suelo como objeto: ni se quema, ni explota, ni desaparece con el tiempo
        ServerEntityEvents.ENTITY_LOAD.register((entidad, mundo) -> {
            if (entidad instanceof ItemEntity objeto && objeto.getItem().getItem() instanceof MochilaItem) {
                objeto.setInvulnerable(true);
                objeto.setUnlimitedLifetime();
            }
        });

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(salida -> {
            for (Diseno diseno : Diseno.values()) {
                salida.accept(diseno.objeto());
            }
        });
        Monos.iniciar();
    }
}
