package brote.mochila;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Clic derecho la pone en el suelo; Shift + clic derecho te la pone en la espalda. */
public class MochilaItem extends BlockItem {
    public MochilaItem(Block bloque, Properties propiedades) {
        super(bloque, propiedades);
    }

    @Override
    public InteractionResult use(Level mundo, Player jugador, InteractionHand mano) {
        return jugador.isShiftKeyDown() ? ponersela(mundo, jugador, mano) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext contexto) {
        Player jugador = contexto.getPlayer();
        if (jugador != null && jugador.isShiftKeyDown()) {
            return ponersela(contexto.getLevel(), jugador, contexto.getHand());
        }
        return super.useOn(contexto);
    }

    @Override
    public Component getName(ItemStack objeto) {
        Diseno diseno = Diseno.de(objeto);
        return diseno == Diseno.EXPLORADOR ? super.getName(objeto) : Component.translatable("block.mochila.mochila." + diseno.getSerializedName());
    }

    private static InteractionResult ponersela(Level mundo, Player jugador, InteractionHand mano) {
        if (mundo.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack objeto = jugador.getItemInHand(mano);
        return Puesta.poner(jugador, objeto) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    /** Ni en cajas de shulker ni en sacos. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
