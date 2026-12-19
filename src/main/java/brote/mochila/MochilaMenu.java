package brote.mochila;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/** Casillas de la interfaz. Las posiciones coinciden con el dibujo de textures/gui/mochila.png. */
public class MochilaMenu extends AbstractContainerMenu {
    public static final int BOTON_QUITAR = 0;

    private static final int CREADO = 0;
    private static final int MESA = 1;            // 1-9
    private static final int ESPACIO = 10;        // 10-36
    private static final int CRUDO = 37;
    private static final int COMBUSTIBLE = 38;
    private static final int COCINADO = 39;
    private static final int INVENTARIO = 40;     // 40-66, y la barra 67-75
    private static final int FIN = 76;

    private final Player jugador;
    private final Contenido contenido;
    private final BlockPos bloque;                // null si la llevas puesta
    private final ContainerData datos;
    private final TransientCraftingContainer mesa = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer creado = new ResultContainer();

    /** En el cliente: vacía, el servidor manda lo que hay. */
    public MochilaMenu(int id, Inventory inventario) {
        this(id, inventario, new Contenido(), null, new SimpleContainerData(4));
    }

    public MochilaMenu(int id, Inventory inventario, Contenido contenido, BlockPos bloque) {
        this(id, inventario, contenido, bloque, contenido.datos);
    }

    private MochilaMenu(int id, Inventory inventario, Contenido contenido, BlockPos bloque, ContainerData datos) {
        super(Mochila.MENU, id);
        this.jugador = inventario.player;
        this.contenido = contenido;
        this.bloque = bloque;
        this.datos = datos;

        this.addSlot(new ResultSlot(inventario.player, this.mesa, this.creado, 0, 24, 106));
        for (int f = 0; f < 3; f++) {
            for (int c = 0; c < 3; c++) {
                this.addSlot(new Slot(this.mesa, c + f * 3, 7 + c * 18, 28 + f * 18));
            }
        }
        for (int f = 0; f < 3; f++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Casilla(contenido, c + f * 9, 70 + c * 18, 42 + f * 18));
            }
        }
        this.addSlot(new Casilla(contenido, Contenido.CRUDO, 245, 39));
        this.addSlot(new Casilla(contenido, Contenido.COMBUSTIBLE, 245, 77) {
            @Override
            public boolean mayPlace(ItemStack objeto) {
                return super.mayPlace(objeto) && esCombustible(objeto);
            }
        });
        this.addSlot(new SalidaHorno(contenido, Contenido.RESULTADO, 272, 75));

        for (int f = 0; f < 3; f++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(inventario, 9 + c + f * 9, 70 + c * 18, 140 + f * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inventario, c, 70 + c * 18, 198));
        }
        this.addDataSlots(datos);
    }

    private boolean esCombustible(ItemStack objeto) {
        return this.jugador.level().fuelValues().isFuel(objeto);
    }

    // ---------------------------------------------------------------- dibujo del horno

    public boolean encendido() {
        return this.datos.get(0) > 0;
    }

    /** Altura de la llama, de 0 a 14. */
    public int llama() {
        int total = this.datos.get(1) == 0 ? 200 : this.datos.get(1);
        return Mth.clamp(this.datos.get(0) * 14 / total, 1, 14);
    }

    /** Largo de la flecha, de 0 a 22. */
    public int flecha() {
        int total = this.datos.get(3);
        return total == 0 ? 0 : Mth.clamp(this.datos.get(2) * 22 / total, 0, 22);
    }

    // ---------------------------------------------------------------- mesa de crafteo

    @Override
    public void slotsChanged(Container cambiado) {
        if (cambiado == this.mesa && this.jugador instanceof ServerPlayer servidor && this.jugador.level() instanceof ServerLevel mundo) {
            CraftingInput entrada = this.mesa.asCraftInput();
            ItemStack hecho = ItemStack.EMPTY;
            RecipeHolder<CraftingRecipe> receta = mundo.recipeAccess().getRecipeFor(RecipeType.CRAFTING, entrada, mundo).orElse(null);
            if (receta != null && this.creado.setRecipeUsed(servidor, receta)) {
                hecho = receta.value().assemble(entrada);
            }
            this.creado.setItem(0, hecho);
        }
        super.slotsChanged(cambiado);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack objeto, Slot casilla) {
        return casilla.container != this.creado && super.canTakeItemForPickAll(objeto, casilla);
    }

    /** Al cerrar, lo que quede en la mesa vuelve a tu inventario. */
    @Override
    public void removed(Player quien) {
        super.removed(quien);
        this.creado.clearContent();
        if (!quien.level().isClientSide()) {
            this.clearContainer(quien, this.mesa);
        }
    }

    // ---------------------------------------------------------------- Shift + clic

    @Override
    public ItemStack quickMoveStack(Player quien, int i) {
        Slot casilla = this.slots.get(i);
        if (!casilla.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack objeto = casilla.getItem();
        ItemStack antes = objeto.copy();

        if (i == CREADO) {
            if (!this.moveItemStackTo(objeto, INVENTARIO, FIN, true) && !this.moveItemStackTo(objeto, ESPACIO, CRUDO, false)) {
                return ItemStack.EMPTY;
            }
            casilla.onQuickCraft(objeto, antes);
        } else if (i == COCINADO) {
            if (!this.moveItemStackTo(objeto, INVENTARIO, FIN, true) && !this.moveItemStackTo(objeto, ESPACIO, CRUDO, false)) {
                return ItemStack.EMPTY;
            }
            casilla.onQuickCraft(objeto, antes);
        } else if (i < INVENTARIO) {
            if (!this.moveItemStackTo(objeto, INVENTARIO, FIN, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(objeto, ESPACIO, CRUDO, false)) {
            return ItemStack.EMPTY;
        }

        if (objeto.isEmpty()) {
            casilla.setByPlayer(ItemStack.EMPTY);
        } else {
            casilla.setChanged();
        }
        if (objeto.getCount() == antes.getCount()) {
            return ItemStack.EMPTY;
        }
        casilla.onTake(quien, objeto);
        if (i == CREADO) {
            quien.drop(objeto, false);
        }
        return antes;
    }

    // ---------------------------------------------------------------- botón de quitarse la mochila

    @Override
    public boolean clickMenuButton(Player quien, int boton) {
        if (boton != BOTON_QUITAR || !(quien instanceof ServerPlayer servidor) || !this.stillValid(quien)) {
            return false;
        }
        servidor.closeContainer();      // primero vuelve lo que hubiera en la mesa
        if (servidor.getInventory().getFreeSlot() < 0) {
            servidor.sendOverlayMessage(Component.translatable("mochila.sin_hueco"));
            return true;
        }
        ItemStack objeto = this.contenido.aObjeto();
        if (this.bloque == null) {
            Puesta.quitar(servidor);
        } else {
            servidor.level().removeBlock(this.bloque, false);
        }
        servidor.getInventory().add(objeto);
        Puesta.sonido(servidor);
        return true;
    }

    /** Solo vale mientras sea la misma mochila: así nadie puede duplicar nada. */
    @Override
    public boolean stillValid(Player quien) {
        if (quien.level().isClientSide()) {
            return true;
        }
        if (this.bloque == null) {
            return quien.isAlive() && Puesta.de(quien) == this.contenido;
        }
        return quien.level().getBlockEntity(this.bloque) instanceof MochilaBlockEntity mochila
                && mochila.contenido() == this.contenido
                && quien.distanceToSqr(this.bloque.getX() + 0.5, this.bloque.getY() + 0.5, this.bloque.getZ() + 0.5) <= 64.0;
    }

    private static class Casilla extends Slot {
        Casilla(Container contenedor, int i, int x, int y) {
            super(contenedor, i, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack objeto) {
            return Contenido.cabe(objeto);
        }
    }

    /** Resultado del horno: solo se saca, y da la experiencia. */
    private static class SalidaHorno extends Slot {
        SalidaHorno(Container contenedor, int i, int x, int y) {
            super(contenedor, i, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack objeto) {
            return false;
        }

        @Override
        public void onTake(Player quien, ItemStack objeto) {
            super.onTake(quien, objeto);
            if (quien.level() instanceof ServerLevel mundo && this.container instanceof Contenido contenido) {
                float experiencia = contenido.sacarExperiencia();
                int puntos = Mth.floor(experiencia);
                if (mundo.getRandom().nextFloat() < experiencia - puntos) {
                    puntos++;
                }
                if (puntos > 0) {
                    ExperienceOrb.award(mundo, quien.position(), puntos);
                }
            }
        }
    }
}
