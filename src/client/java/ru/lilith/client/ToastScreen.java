package ru.lilith.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import ru.lilith.LilithMod;

public class ToastScreen extends Screen {
    private final int number;

    public ToastScreen(int number) {
        super(Text.literal("Тост с Лилит"));
        this.number = number;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("§dВыпить вместе"), b -> {
            ClientPlayNetworking.send(LilithMod.DRINK, PacketByteBufs.create());
            close();
        }).dimensions(width / 2 - 75, height / 2 + 55, 150, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int x = width / 2, y = height / 2;
        ctx.fill(x - 110, y - 85, x + 110, y + 85, 0xF0140A1E);
        ctx.drawBorder(x - 110, y - 85, 220, 170, 0xFFB060E0);
        ctx.drawCenteredTextWithShadow(textRenderer, "§dЛилит: §fПей со мной! §7Тост №" + number, x, y - 74, 0xFFFFFF);
        ctx.drawTexture(LilithClient.TEXTURE, x - 24, y - 58, 48, 48, 32f, 32f, 32, 32, 512, 256);
        glass(ctx, x - 55, y + 5);
        glass(ctx, x + 31, y + 5);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void glass(DrawContext ctx, int x, int y) {
        ctx.fill(x + 2, y + 8, x + 22, y + 34, 0xFF9B30D9);
        ctx.fill(x + 2, y + 8, x + 22, y + 11, 0xFFD890FF);
        ctx.drawBorder(x, y, 24, 36, 0xFFE8E0FF);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean shouldPause() { return false; }
}
