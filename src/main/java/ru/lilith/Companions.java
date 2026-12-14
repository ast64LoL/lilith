package ru.lilith;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Companions {
    private static final Map<UUID, DemonEntity> ACTIVE = new HashMap<>();

    public static DemonEntity get(UUID owner) { return ACTIVE.get(owner); }

    public static void ensure(ServerPlayerEntity player) {
        DemonEntity demon = ACTIVE.get(player.getUuid());
        if (demon != null && !demon.isRemoved() && demon.getWorld() == player.getWorld()) return;
        remove(player.getUuid());
        demon = new DemonEntity(LilithMod.DEMON, player.getWorld());
        demon.owner = player.getUuid();
        demon.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0);
        ACTIVE.put(player.getUuid(), demon);
        player.getServerWorld().spawnEntity(demon);
        player.getServerWorld().spawnParticles(ParticleTypes.WITCH,
                player.getX(), player.getY() + 1, player.getZ(), 30, 0.4, 0.8, 0.4, 0);
    }

    public static void remove(UUID owner) {
        DemonEntity old = ACTIVE.remove(owner);
        if (old != null) old.discard();
    }

    public static void clear() { ACTIVE.clear(); }
}
