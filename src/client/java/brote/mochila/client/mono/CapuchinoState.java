package brote.mochila.client.mono;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class CapuchinoState extends LivingEntityRenderState {
    public int variante;
    public boolean sentado;
    public boolean comiendo;
    public boolean miniMochila;
    /** Color del pañuelo, o 0 si no lleva. */
    public int panuelo;
}
