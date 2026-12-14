package ru.lilith;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Items2 {
    public static class Bell extends Item {
        public Bell(Settings s) { super(s); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (user instanceof ServerPlayerEntity p) {
                LilithState.Data d = LilithState.get(p.getServer()).of(p.getUuid());
                if (!d.pending) {
                    d.summoned = !d.summoned;
                    if (d.summoned) Companions.ensure(p); else Companions.remove(p.getUuid());
                    world.playSound(null, p.getBlockPos(), SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1f, 1.4f);
                    p.sendMessage(Text.literal(d.summoned ? "§dЛилит: я тут!" : "§7Лилит ушла. Таймер на паузе."), true);
                }
            }
            return TypedActionResult.success(user.getStackInHand(hand), world.isClient);
        }
    }

    public static class Blade extends SwordItem {
        public Blade(Settings s) { super(ToolMaterials.NETHERITE, 6, -2.2f, s); }
        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            attacker.heal(2f);
            target.setOnFireFor(4);
            return super.postHit(stack, target, attacker);
        }
    }

    public static class Pearl extends Item {
        public Pearl(Settings s) { super(s); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            HitResult hit = user.raycast(48, 0, false);
            if (!(hit instanceof BlockHitResult block) || hit.getType() == HitResult.Type.MISS) {
                return TypedActionResult.fail(stack);
            }
            if (!world.isClient) {
                BlockPos pos = block.getBlockPos().offset(block.getSide());
                user.requestTeleport(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                user.fallDistance = 0;
                user.getItemCooldownManager().set(this, 60);
                world.playSound(null, pos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 1.3f);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }

    public static class Heart extends Item {
        public Heart(Settings s) { super(s); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity p) {
                LilithState.Data d = LilithState.get(p.getServer()).of(p.getUuid());
                if (d.hearts >= 10) {
                    p.sendMessage(Text.literal("§7Больше сердец не вместить (максимум +10)"), true);
                    return TypedActionResult.fail(stack);
                }
                d.hearts++;
                stack.decrement(1);
                p.sendMessage(Text.literal("§c+1 сердце навсегда"), true);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }

    /** Ломает 3x3. Сама логика в Powers, с Shift копает по одному блоку. */
    public static class Pick extends PickaxeItem {
        public Pick(Settings s) { super(ToolMaterials.NETHERITE, 1, -2.8f, s); }
    }

    public static class Scythe extends SwordItem {
        public Scythe(Settings s) { super(ToolMaterials.NETHERITE, 7, -2.8f, s); }
        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            for (LivingEntity e : attacker.getWorld().getEntitiesByClass(LivingEntity.class,
                    target.getBoundingBox().expand(3), e -> e != target && e instanceof Monster)) {
                e.damage(attacker.getDamageSources().magic(), 8f);
            }
            return super.postHit(stack, target, attacker);
        }
    }

    public static class Staff extends Item {
        public Staff(Settings s) { super(s); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            HitResult hit = user.raycast(48, 0, false);
            if (hit.getType() == HitResult.Type.MISS) return TypedActionResult.fail(stack);
            if (world instanceof ServerWorld server) {
                double x = hit.getPos().x, y = hit.getPos().y, z = hit.getPos().z;
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(server);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(x, y, z);
                    bolt.setCosmetic(true);
                    server.spawnEntity(bolt);
                }
                for (LivingEntity e : server.getEntitiesByClass(LivingEntity.class,
                        new Box(x - 4, y - 3, z - 4, x + 4, y + 4, z + 4), e -> e instanceof Monster)) {
                    e.damage(user.getDamageSources().magic(), 20f);
                }
                user.getItemCooldownManager().set(this, 80);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }

    public static class Bottle extends Item {
        public Bottle(Settings s) { super(s); }
        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient) {
                user.heal(10f);
                user.getHungerManager().add(8, 0.8f);
                user.extinguish();
                user.getItemCooldownManager().set(this, 900);
                world.playSound(null, user.getBlockPos(), SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 1f, 1.2f);
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }
}
