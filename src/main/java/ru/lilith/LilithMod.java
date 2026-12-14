package ru.lilith;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class LilithMod implements ModInitializer {
    public static final String ID = "lilith";
    public static final int INTERVAL = 3 * 60 * 20;
    public static final Identifier OFFER = new Identifier(ID, "offer");
    public static final Identifier DRINK = new Identifier(ID, "drink");

    public static final EntityType<DemonEntity> DEMON = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(ID, "demon"),
            FabricEntityTypeBuilder.<DemonEntity>create(SpawnGroup.MISC, DemonEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f)).build());

    public static final Item BELL = item("demon_bell", new Items2.Bell(rare().maxCount(1)));
    public static final Item BLADE = item("lilith_blade", new Items2.Blade(rare()));
    public static final Item PEARL = item("shadow_pearl", new Items2.Pearl(rare().maxCount(1)));
    public static final Item HEART = item("demon_heart", new Items2.Heart(rare().maxCount(16)));
    public static final Item PICK = item("abyss_pickaxe", new Items2.Pick(rare()));
    public static final Item BOTTLE = item("endless_bottle", new Items2.Bottle(rare().maxCount(1)));
    public static final Item SCYTHE = item("abyss_scythe", new Items2.Scythe(rare()));
    public static final Item STAFF = item("star_staff", new Items2.Staff(rare().maxCount(1)));
    public static final Item AMULET = item("life_amulet", new Item(rare().maxCount(1)));

    /** Порядок выдачи предметов за тосты. */
    private static final Item[] LOOT = {BLADE, PEARL, PICK, BOTTLE, SCYTHE, STAFF, AMULET};

    private static Item.Settings rare() {
        return new Item.Settings().fireproof().rarity(Rarity.EPIC);
    }

    private static Item item(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(ID, name), item);
    }

    @Override
    public void onInitialize() {
        for (Gift g : Gift.values()) {
            Registry.register(Registries.STATUS_EFFECT, new Identifier(ID, g.id), g.effect);
        }
        FabricDefaultAttributeRegistry.register(DEMON, MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
            e.add(BELL);
            e.add(BLADE);
            e.add(PEARL);
            e.add(HEART);
            e.add(PICK);
            e.add(BOTTLE);
            e.add(SCYTHE);
            e.add(STAFF);
            e.add(AMULET);
        });
        Powers.register();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            LilithState.Data d = LilithState.get(server).of(p.getUuid());
            d.pending = false;
            if (!d.met) {
                d.met = true;
                p.getInventory().offerOrDrop(new ItemStack(BELL));
                p.sendMessage(Text.literal("§dЛилит: §fПривет! Каждые три минуты пьём вместе. Отказы не принимаются~"));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Companions.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Companions.clear());

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            LilithState state = LilithState.get(server);
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                LilithState.Data d = state.of(p.getUuid());
                if (!p.isAlive()) {
                    d.pending = false;
                    continue;
                }
                Powers.tick(p, d);
                if (!d.summoned || p.isSpectator()) continue;
                Companions.ensure(p);
                if (d.pending) {
                    if (server.getTicks() % 100 == 0) sendOffer(p, d);
                } else if (--d.ticksLeft <= 0) {
                    offer(p, d);
                }
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(DRINK, (server, player, handler, buf, sender) ->
                server.execute(() -> drink(player)));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("lilith")
                        .then(CommandManager.literal("toast").executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            LilithState.Data d = LilithState.get(p.getServer()).of(p.getUuid());
                            d.summoned = true;
                            Companions.ensure(p);
                            offer(p, d);
                            return 1;
                        }))
                        .then(CommandManager.literal("items").executes(c -> {
                            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                            for (Item item : LOOT) p.getInventory().offerOrDrop(new ItemStack(item));
                            return 1;
                        }))
                        .then(CommandManager.literal("bell").executes(c -> {
                            c.getSource().getPlayerOrThrow().getInventory().offerOrDrop(new ItemStack(BELL));
                            return 1;
                        }))));
    }

    private static void offer(ServerPlayerEntity p, LilithState.Data d) {
        d.pending = true;
        p.closeHandledScreen();
        DemonEntity demon = Companions.get(p.getUuid());
        if (demon != null) {
            demon.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), 0);
            demon.setDrinking(true);
            demon.drinkTicks = 0;
        }
        p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1f, 1.6f);
        sendOffer(p, d);
    }

    private static void sendOffer(ServerPlayerEntity p, LilithState.Data d) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(d.toasts + 1);
        ServerPlayNetworking.send(p, OFFER, buf);
    }

    private static void drink(ServerPlayerEntity p) {
        LilithState.Data d = LilithState.get(p.getServer()).of(p.getUuid());
        if (!d.pending || !p.isAlive()) return;
        d.pending = false;
        d.ticksLeft = INTERVAL;
        d.toasts++;
        DemonEntity demon = Companions.get(p.getUuid());
        if (demon != null) demon.drinkTicks = 40;
        p.getServerWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 1f, 1f);
        p.getServerWorld().spawnParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1.2, p.getZ(), 25, 0.5, 0.5, 0.5, 0);
        reward(p, d);
    }

    /** Нечётный тост даёт вечный дар, чётный даёт предмет. Когда дары кончились, только предметы. */
    private static void reward(ServerPlayerEntity p, LilithState.Data d) {
        if (d.toasts % 2 == 1) {
            for (Gift g : Gift.values()) {
                if ((d.gifts & (1 << g.ordinal())) == 0) {
                    d.gifts |= 1 << g.ordinal();
                    p.sendMessage(Text.literal("§dЛилит: §fДержи вечный дар: §d" + g.title + " §7(" + g.about + ")"));
                    return;
                }
            }
        }
        ItemStack stack;
        if (d.items < LOOT.length) stack = new ItemStack(LOOT[d.items++]);
        else if (p.getRandom().nextInt(3) == 0) stack = new ItemStack(Items.DIAMOND, 5);
        else stack = new ItemStack(HEART);
        p.sendMessage(Text.literal("§dЛилит: §fТвоя награда: ").append(stack.getName()));
        p.getInventory().offerOrDrop(stack);
    }
}
