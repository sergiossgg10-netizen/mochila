package brote.mochila.client.mixin;

import brote.mochila.Diseno;
import brote.mochila.Mochila;
import brote.mochila.client.MochilaClient;
import brote.mochila.mono.Monos;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Apunta, antes de dibujar a cada jugador, si lleva la mochila puesta. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin<T extends Avatar & ClientAvatarEntity> {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("RETURN"))
    private void mochila$apuntar(T jugador, AvatarRenderState estado, float parcial, CallbackInfo ci) {
        estado.setData(MochilaClient.LLEVA_MOCHILA, jugador.getAttachedOrElse(Mochila.SE_VE, false) ? jugador.getAttachedOrElse(Mochila.DISENO_PUESTO, Diseno.EXPLORADOR) : null);
        estado.setData(MochilaClient.MONOS, jugador.getAttachedOrElse(Monos.HOMBROS, 0));
    }
}
