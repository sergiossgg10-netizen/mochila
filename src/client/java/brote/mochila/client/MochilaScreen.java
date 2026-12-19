package brote.mochila.client;

import brote.mochila.Mochila;
import brote.mochila.MochilaMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class MochilaScreen extends AbstractContainerScreen<MochilaMenu> {
    private static final Identifier TEXTURA = Mochila.id("textures/gui/mochila.png");
    private static final int ANCHO = 512;
    private static final int ALTO = 256;
    private static final int BOTON_X = 137;
    private static final int BOTON_Y = 105;
    private static final int BOTON_ANCHO = 26;
    private static final int BOTON_ALTO = 24;

    public MochilaScreen(MochilaMenu menu, Inventory inventario, Component titulo) {
        super(menu, inventario, titulo, 300, 222);
        // sin títulos encima del dibujo
        this.titleLabelY = -10000;
        this.inventoryLabelY = -10000;
    }

    private boolean sobreBoton(double x, double y) {
        double bx = x - this.leftPos - BOTON_X;
        double by = y - this.topPos - BOTON_Y;
        return bx >= 0 && by >= 0 && bx < BOTON_ANCHO && by < BOTON_ALTO;
    }

    private void trozo(GuiGraphicsExtractor g, int x, int y, int u, int v, int ancho, int alto) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURA, this.leftPos + x, this.topPos + y, (float) u, (float) v, ancho, alto, ANCHO, ALTO);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int ratonX, int ratonY, float parcial) {
        super.extractBackground(g, ratonX, ratonY, parcial);
        this.trozo(g, 0, 0, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.encendido()) {
            int alto = this.menu.llama();
            this.trozo(g, 246, 58 + 14 - alto, 304, 14 - alto, 14, alto);
        }
        int largo = this.menu.flecha();
        if (largo > 0) {
            this.trozo(g, 274, 42, 304, 16, 13, largo);
        }
        if (this.sobreBoton(ratonX, ratonY)) {
            this.trozo(g, BOTON_X, BOTON_Y, 304, 40, BOTON_ANCHO, BOTON_ALTO);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent clic, boolean doble) {
        if (clic.button() == 0 && this.sobreBoton(clic.x(), clic.y())) {
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(this.menu.containerId, MochilaMenu.BOTON_QUITAR);
            return true;
        }
        return super.mouseClicked(clic, doble);
    }
}
