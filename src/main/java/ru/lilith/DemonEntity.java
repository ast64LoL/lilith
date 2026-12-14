package ru.lilith;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import java.util.UUID;

public class DemonEntity extends PathAwareEntity {
    private static final TrackedData<Boolean> DRINKING =
            DataTracker.registerData(DemonEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    public UUID owner;
    public int drinkTicks;

    public DemonEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setCustomName(Text.literal("§dЛилит"));
        setCustomNameVisible(true);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(DRINKING, false);
    }

    public boolean isDrinking() { return dataTracker.get(DRINKING); }
    public void setDrinking(boolean value) { dataTracker.set(DRINKING, value); }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (drinkTicks > 0 && --drinkTicks == 0) setDrinking(false);
        ServerPlayerEntity player = owner == null ? null : getServer().getPlayerManager().getPlayer(owner);
        if (player == null || Companions.get(owner) != this) {
            discard();
            return;
        }
        if (player.getWorld() != getWorld()) return;
        getLookControl().lookAt(player, 30f, 30f);
        double dist = squaredDistanceTo(player);
        if (dist > 256) {
            refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0);
            getNavigation().stop();
        } else if (dist > 9) {
            if (age % 10 == 0) getNavigation().startMovingTo(player, 1.0);
        } else {
            getNavigation().stop();
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.damage(source, amount);
    }

    /** Не сохраняется в мир: мод сам призывает её заново, поэтому дублей не бывает. */
    @Override
    public boolean shouldSave() { return false; }
}
