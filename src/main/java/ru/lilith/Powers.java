package ru.lilith;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public final class Powers {
    private static final UUID HEARTS = UUID.fromString("6f1c2a70-9a2b-4c1e-8f0d-1a2b3c4d5e6f");

    private static boolean has(ServerPlayerEntity p, Gift g) { return p.hasStatusEffect(g.effect); }

    public static void tick(ServerPlayerEntity p, LilithState.Data d) {
        int age = p.age;
        if (age % 10 == 0) {
            for (Gift g : Gift.values()) {
                if ((d.gifts & (1 << g.ordinal())) != 0 && !has(p, g)) {
                    p.addStatusEffect(new StatusEffectInstance(g.effect, StatusEffectInstance.INFINITE, 0, true, false, true));
                }
            }
            hearts(p, d.hearts);
            if (has(p, Gift.WINGS) && !p.getAbilities().allowFlying) {
                p.getAbilities().allowFlying = true;
                p.sendAbilitiesUpdate();
            }
        }
        ServerWorld world = p.getServerWorld();
        if (has(p, Gift.MAGNET) && !p.isSneaking()) {
            for (Entity thing : world.getOtherEntities(p, p.getBoundingBox().expand(8),
                    e -> e instanceof ItemEntity i && !i.cannotPickup() || e instanceof ExperienceOrbEntity)) {
                Vec3d pull = p.getPos().add(0, 0.6, 0).subtract(thing.getPos()).normalize().multiply(0.35);
                thing.setVelocity(pull);
                thing.velocityModified = true;
            }
        }
        if (has(p, Gift.LAVA) && !p.isSneaking()) {
            BlockPos feet = p.getBlockPos().down();
            for (BlockPos pos : BlockPos.iterate(feet.add(-2, 0, -2), feet.add(2, 0, 2))) {
                BlockState state = world.getBlockState(pos);
                if (state.isOf(Blocks.LAVA) && state.getFluidState().isStill() && world.getBlockState(pos.up()).isAir()) {
                    world.setBlockState(pos, Blocks.OBSIDIAN.getDefaultState());
                }
            }
        }
        if (has(p, Gift.GARDEN) && age % 20 == 0) {
            for (int i = 0; i < 40; i++) {
                BlockPos pos = p.getBlockPos().add(world.random.nextInt(11) - 5,
                        world.random.nextInt(3) - 1, world.random.nextInt(11) - 5);
                BlockState state = world.getBlockState(pos);
                if (state.getBlock() instanceof CropBlock crop && !crop.isMature(state)) {
                    crop.applyGrowth(world, pos, state);
                }
            }
        }
    }

    private static void hearts(ServerPlayerEntity p, int count) {
        EntityAttributeInstance health = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health == null) return;
        EntityAttributeModifier old = health.getModifier(HEARTS);
        if (old != null && old.getValue() == count * 2) return;
        health.removeModifier(HEARTS);
        if (count > 0) {
            health.addPersistentModifier(new EntityAttributeModifier(HEARTS, "lilith_hearts",
                    count * 2, EntityAttributeModifier.Operation.ADDITION));
        }
    }

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity p) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return true;
            }
            // пока идёт тост, игрок неуязвим
            if (LilithState.get(p.getServer()).of(p.getUuid()).pending) return false;
            if (has(p, Gift.FEATHER) && source.isIn(DamageTypeTags.IS_FALL)) return false;
            if (has(p, Gift.THORNS) && source.getAttacker() instanceof LivingEntity enemy && enemy != p) {
                enemy.damage(p.getDamageSources().magic(), amount);
            }
            return true;
        });

        // амулет: вместо смерти возвращает половину здоровья, перезарядка 5 минут
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity p) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            if (!p.getInventory().contains(new ItemStack(LilithMod.AMULET))
                    || p.getItemCooldownManager().isCoolingDown(LilithMod.AMULET)) return true;
            p.setHealth(10f);
            p.extinguish();
            p.getItemCooldownManager().set(LilithMod.AMULET, 6000);
            p.sendMessage(net.minecraft.text.Text.literal("§dАмулет Лилит спас тебя!"), true);
            return false;
        });

        // кирка бездны: 3x3
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity p) || p.isSneaking() || p.isCreative()) return;
            ItemStack tool = p.getMainHandStack();
            if (!tool.isOf(LilithMod.PICK) || !tool.isSuitableFor(state)) return;
            Direction face = Math.abs(p.getPitch()) > 50 ? Direction.UP : p.getHorizontalFacing();
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    BlockPos next = switch (face.getAxis()) {
                        case Y -> pos.add(a, 0, b);
                        case X -> pos.add(0, a, b);
                        case Z -> pos.add(a, b, 0);
                    };
                    BlockState s = world.getBlockState(next);
                    if (next.equals(pos) || s.hasBlockEntity() || !tool.isSuitableFor(s) || s.getHardness(world, next) < 0) continue;
                    world.breakBlock(next, false, p);
                    Block.dropStacks(s, world, next, null, p, tool);
                }
            }
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity p && has(p, Gift.VAMPIRE)) p.heal(4f);
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity p) || !has(p, Gift.VEIN) || p.isCreative()) return;
            Block ore = state.getBlock();
            boolean isOre = Registries.BLOCK.getId(ore).getPath().endsWith("_ore") || ore == Blocks.ANCIENT_DEBRIS;
            ItemStack tool = p.getMainHandStack();
            if (!isOre || !p.canHarvest(state)) return;
            Deque<BlockPos> queue = new ArrayDeque<>();
            queue.add(pos);
            int broken = 0;
            while (!queue.isEmpty() && broken < 64) {
                BlockPos from = queue.poll();
                for (Direction dir : Direction.values()) {
                    BlockPos next = from.offset(dir);
                    BlockState s = world.getBlockState(next);
                    if (s.getBlock() != ore) continue;
                    world.breakBlock(next, false, p);
                    Block.dropStacks(s, world, next, null, p, tool);
                    queue.add(next);
                    broken++;
                }
            }
        });
    }
}
