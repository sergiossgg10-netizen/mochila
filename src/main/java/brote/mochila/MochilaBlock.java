package brote.mochila;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La mochila colocada en el suelo. */
public class MochilaBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Diseno> DISENO = EnumProperty.create("diseno", Diseno.class);
    private static final VoxelShape NORTE = Block.box(2, 0, 5, 14, 14, 12);
    private static final VoxelShape SUR = Block.box(2, 0, 4, 14, 14, 11);
    private static final VoxelShape OESTE = Block.box(5, 0, 2, 12, 14, 14);
    private static final VoxelShape ESTE = Block.box(4, 0, 2, 11, 14, 14);

    public MochilaBlock(Properties propiedades) {
        super(propiedades);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DISENO, Diseno.EXPLORADOR));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(MochilaBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DISENO);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return this.defaultBlockState().setValue(FACING, contexto.getHorizontalDirection().getOpposite())
                .setValue(DISENO, Diseno.de(contexto.getItemInHand()));
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos pos, CollisionContext contexto) {
        return switch (estado.getValue(FACING)) {
            case SOUTH -> SUR;
            case WEST -> OESTE;
            case EAST -> ESTE;
            default -> NORTE;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new MochilaBlockEntity(pos, estado);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level mundo, BlockState estado, BlockEntityType<T> tipo) {
        return mundo.isClientSide() ? null : createTickerHelper(tipo, Mochila.ENTIDAD, MochilaBlockEntity::tic);
    }

    @Override
    public void setPlacedBy(Level mundo, BlockPos pos, BlockState estado, LivingEntity quien, ItemStack objeto) {
        super.setPlacedBy(mundo, pos, estado, quien, objeto);
        if (!mundo.isClientSide() && mundo.getBlockEntity(pos) instanceof MochilaBlockEntity mochila) {
            mochila.poner(Contenido.deObjeto(objeto));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos pos, Player jugador, BlockHitResult golpe) {
        if (!mundo.isClientSide() && mundo.getBlockEntity(pos) instanceof MochilaBlockEntity mochila) {
            jugador.openMenu(mochila);
        }
        return InteractionResult.SUCCESS;
    }

    /** Al romperla se lleva todo dentro. */
    @Override
    public List<ItemStack> getDrops(BlockState estado, LootParams.Builder parametros) {
        if (parametros.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MochilaBlockEntity mochila) {
            return List.of(mochila.contenido().aObjeto());
        }
        return List.of(estado.getValue(DISENO).objeto());
    }

    /** En creativo los bloques no sueltan nada: si lleva cosas dentro, la soltamos igualmente. */
    @Override
    public BlockState playerWillDestroy(Level mundo, BlockPos pos, BlockState estado, Player jugador) {
        if (!mundo.isClientSide() && jugador.isCreative() && mundo.getBlockEntity(pos) instanceof MochilaBlockEntity mochila && !mochila.contenido().isEmpty()) {
            Block.popResource(mundo, pos, mochila.contenido().aObjeto());
        }
        return super.playerWillDestroy(mundo, pos, estado, jugador);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader mundo, BlockPos pos, BlockState estado, boolean conDatos) {
        return estado.getValue(DISENO).objeto();
    }
}
