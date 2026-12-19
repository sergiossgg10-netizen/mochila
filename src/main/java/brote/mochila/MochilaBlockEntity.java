package brote.mochila;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Guarda lo que hay en la mochila del suelo. No es un contenedor normal: las tolvas no la vacían. */
public class MochilaBlockEntity extends BlockEntity implements MenuProvider {
    private Contenido contenido;

    public MochilaBlockEntity(BlockPos pos, BlockState estado) {
        super(Mochila.ENTIDAD, pos, estado);
        this.contenido = new Contenido();
        this.contenido.alCambiar(this::setChanged);
    }

    public Contenido contenido() {
        return this.contenido;
    }

    public void poner(Contenido nuevo) {
        this.contenido = nuevo;
        this.contenido.alCambiar(this::setChanged);
        this.setChanged();
    }

    public static void tic(Level mundo, BlockPos pos, BlockState estado, MochilaBlockEntity mochila) {
        if (mundo instanceof ServerLevel servidor) {
            mochila.contenido.cocinar(servidor);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput salida) {
        super.saveAdditional(salida);
        salida.store("mochila", Contenido.CODEC, this.contenido);
    }

    @Override
    protected void loadAdditional(ValueInput entrada) {
        super.loadAdditional(entrada);
        this.contenido = entrada.read("mochila", Contenido.CODEC).orElseGet(Contenido::new);
        this.contenido.alCambiar(this::setChanged);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.mochila.mochila");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventario, Player jugador) {
        return new MochilaMenu(id, inventario, this.contenido, this.worldPosition);
    }
}
