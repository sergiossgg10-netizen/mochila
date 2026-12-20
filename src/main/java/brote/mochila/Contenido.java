package brote.mochila;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;

/**
 * Todo lo que lleva una mochila: 27 casillas y el horno (crudo, combustible y resultado).
 * La usan igual la mochila puesta y la que está en el suelo.
 */
public class Contenido implements Container {
    public static final int CASILLAS = 27;
    public static final int CRUDO = 27;
    public static final int COMBUSTIBLE = 28;
    public static final int RESULTADO = 29;
    public static final int TOTAL = 30;

    /** Se guarda como un objeto mochila normal. */
    public static final Codec<Contenido> CODEC = ItemStack.CODEC.xmap(Contenido::deObjeto, Contenido::aObjeto);

    private final NonNullList<ItemStack> objetos = NonNullList.withSize(TOTAL, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> recetas = RecipeManager.createCheck(RecipeType.SMELTING);
    /** La mochila vacía, para conservar el nombre que le hayas puesto en el yunque. */
    private ItemStack base = ItemStack.EMPTY;
    private int fuego;
    private int fuegoTotal;
    private int cocinado;
    private int cocinadoTotal;
    private float experiencia;
    private Runnable alCambiar = () -> {};

    /** Último suelo firme que pisaste con ella puesta, por si mueres en lava o en el vacío. */
    public BlockPos ultimoSuelo;
    public ResourceKey<Level> ultimoMundo;

    public final ContainerData datos = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> fuego;
                case 1 -> fuegoTotal;
                case 2 -> cocinado;
                default -> cocinadoTotal;
            };
        }

        @Override
        public void set(int i, int valor) {
            switch (i) {
                case 0 -> fuego = valor;
                case 1 -> fuegoTotal = valor;
                case 2 -> cocinado = valor;
                default -> cocinadoTotal = valor;
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public static Contenido deObjeto(ItemStack mochila) {
        Contenido c = new Contenido();
        ItemContainerContents dentro = mochila.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        dentro.copyInto(c.objetos);
        EstadoHorno e = mochila.getOrDefault(Mochila.HORNO, EstadoHorno.APAGADO);
        c.fuego = e.fuego();
        c.fuegoTotal = e.fuegoTotal();
        c.cocinado = e.cocinado();
        c.cocinadoTotal = e.cocinadoTotal();
        c.experiencia = e.experiencia();
        c.base = mochila.copyWithCount(1);
        c.base.remove(DataComponents.CONTAINER);
        c.base.remove(Mochila.HORNO);
        return c;
    }

    public Diseno diseno() {
        return Diseno.de(this.base);
    }

    public ItemStack aObjeto() {
        ItemStack mochila = this.base.isEmpty() ? new ItemStack(Mochila.OBJETO) : this.base.copy();
        if (!this.isEmpty()) {
            mochila.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.objetos));
        }
        if (this.fuego > 0 || this.cocinado > 0 || this.experiencia > 0.0F) {
            mochila.set(Mochila.HORNO, new EstadoHorno(this.fuego, this.fuegoTotal, this.cocinado, this.cocinadoTotal, this.experiencia));
        }
        return mochila;
    }

    /** Una mochila no puede ir dentro de otra. */
    public static boolean cabe(ItemStack objeto) {
        return !(objeto.getItem() instanceof MochilaItem);
    }

    public void alCambiar(Runnable aviso) {
        this.alCambiar = aviso;
    }

    public float sacarExperiencia() {
        float e = this.experiencia;
        this.experiencia = 0.0F;
        this.setChanged();
        return e;
    }

    public boolean encendido() {
        return this.fuego > 0;
    }

    // ---------------------------------------------------------------- horno

    /** Un paso del horno. Se llama en cada tic, esté el menú abierto o cerrado. */
    public void cocinar(ServerLevel mundo) {
        boolean cambio = false;
        if (this.fuego > 0) {
            this.fuego--;
            cambio = true;
        }

        ItemStack crudo = this.objetos.get(CRUDO);
        ItemStack combustible = this.objetos.get(COMBUSTIBLE);

        if (!crudo.isEmpty() && (this.fuego > 0 || !combustible.isEmpty())) {
            SingleRecipeInput entrada = new SingleRecipeInput(crudo);
            RecipeHolder<SmeltingRecipe> receta = this.recetas.getRecipeFor(entrada, mundo).orElse(null);
            ItemStack hecho = receta == null ? ItemStack.EMPTY : receta.value().assemble(entrada);

            if (receta != null && this.hayHueco(hecho)) {
                if (this.fuego <= 0) {
                    this.encender(mundo, combustible);
                }
                if (this.fuego > 0) {
                    this.cocinadoTotal = receta.value().cookingTime();
                    this.cocinado++;
                    if (this.cocinado >= this.cocinadoTotal) {
                        this.cocinado = 0;
                        this.terminar(crudo, hecho);
                        this.experiencia += receta.value().experience();
                    }
                    cambio = true;
                }
            } else if (this.cocinado > 0) {
                this.cocinado = 0;
                cambio = true;
            }
        } else if (this.cocinado > 0) {
            this.cocinado = crudo.isEmpty() ? 0 : Math.max(0, this.cocinado - 2);
            cambio = true;
        }

        if (cambio) {
            this.setChanged();
        }
    }

    private boolean hayHueco(ItemStack hecho) {
        if (hecho.isEmpty()) {
            return false;
        }
        ItemStack salida = this.objetos.get(RESULTADO);
        return salida.isEmpty()
                || ItemStack.isSameItemSameComponents(salida, hecho) && salida.getCount() + hecho.getCount() <= salida.getMaxStackSize();
    }

    private void encender(ServerLevel mundo, ItemStack combustible) {
        if (combustible.isEmpty() || !mundo.fuelValues().isFuel(combustible)) {
            return;
        }
        this.fuego = mundo.fuelValues().burnDuration(combustible);
        this.fuegoTotal = this.fuego;
        if (this.fuego > 0) {
            // el cubo de lava deja el cubo vacío
            if (combustible.getCount() == 1 && combustible.getCraftingRemainder() != null) {
                this.objetos.set(COMBUSTIBLE, combustible.getCraftingRemainder().create());
            } else {
                combustible.shrink(1);
            }
        }
    }

    private void terminar(ItemStack crudo, ItemStack hecho) {
        ItemStack salida = this.objetos.get(RESULTADO);
        if (salida.isEmpty()) {
            this.objetos.set(RESULTADO, hecho.copy());
        } else {
            salida.grow(hecho.getCount());
        }
        crudo.shrink(1);
    }

    // ---------------------------------------------------------------- casillas

    @Override
    public int getContainerSize() {
        return TOTAL;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack o : this.objetos) {
            if (!o.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int i) {
        return this.objetos.get(i);
    }

    @Override
    public ItemStack removeItem(int i, int cantidad) {
        ItemStack o = ContainerHelper.removeItem(this.objetos, i, cantidad);
        if (!o.isEmpty()) {
            this.setChanged();
        }
        return o;
    }

    @Override
    public ItemStack removeItemNoUpdate(int i) {
        return ContainerHelper.takeItem(this.objetos, i);
    }

    @Override
    public void setItem(int i, ItemStack nuevo) {
        if (i == CRUDO && !ItemStack.isSameItemSameComponents(this.objetos.get(i), nuevo)) {
            this.cocinado = 0;
        }
        this.objetos.set(i, nuevo);
        this.setChanged();
    }

    @Override
    public void setChanged() {
        this.alCambiar.run();
    }

    @Override
    public boolean stillValid(Player jugador) {
        return true;
    }

    @Override
    public boolean canPlaceItem(int i, ItemStack objeto) {
        return i != RESULTADO && cabe(objeto);
    }

    @Override
    public void clearContent() {
        this.objetos.clear();
        this.setChanged();
    }
}
