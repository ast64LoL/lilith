package ru.lilith.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import ru.lilith.DemonEntity;
import ru.lilith.Gift;
import ru.lilith.LilithMod;

public class LilithClient implements ClientModInitializer {
    public static final Identifier TEXTURE = new Identifier(LilithMod.ID, "textures/entity/demon.png");
    private static final EntityModelLayer LAYER = new EntityModelLayer(new Identifier(LilithMod.ID, "demon"), "main");
    private int airTicks;
    private boolean jumped, wasDown;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, DemonModel::data);
        EntityRendererRegistry.register(LilithMod.DEMON, ctx ->
                new MobEntityRenderer<DemonEntity, DemonModel>(ctx, new DemonModel(ctx.getPart(LAYER)), 0.5f) {
                    @Override
                    public Identifier getTexture(DemonEntity entity) { return TEXTURE; }
                });

        ClientPlayNetworking.registerGlobalReceiver(LilithMod.OFFER, (client, handler, buf, sender) -> {
            int number = buf.readInt();
            client.execute(() -> {
                if (!(client.currentScreen instanceof ToastScreen)) client.setScreen(new ToastScreen(number));
            });
        });

        // подсказки у предметов
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            Identifier id = Registries.ITEM.getId(stack.getItem());
            if (id.getNamespace().equals(LilithMod.ID)) {
                lines.add(Text.translatable("tooltip.lilith." + id.getPath()).formatted(Formatting.GRAY));
            }
        });

        // двойной прыжок
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientPlayerEntity p = client.player;
            if (p == null) return;
            boolean down = client.options.jumpKey.isPressed();
            if (p.isOnGround()) {
                airTicks = 0;
                jumped = false;
            } else {
                airTicks++;
            }
            if (down && !wasDown && airTicks > 2 && !jumped && !p.getAbilities().allowFlying
                    && p.hasStatusEffect(Gift.DOUBLE_JUMP.effect)) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, 0.6, v.z);
                jumped = true;
            }
            wasDown = down;
        });
    }
}
