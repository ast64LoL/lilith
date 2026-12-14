package ru.lilith;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LilithState extends PersistentState {
    public static class Data {
        public int ticksLeft = LilithMod.INTERVAL;
        public int toasts, gifts, hearts, items;
        public boolean summoned = true, met, pending;
    }

    private final Map<UUID, Data> players = new HashMap<>();

    public static LilithState get(MinecraftServer server) {
        return server.getWorld(World.OVERWORLD).getPersistentStateManager()
                .getOrCreate(LilithState::read, LilithState::new, "lilith");
    }

    public Data of(UUID id) {
        markDirty();
        return players.computeIfAbsent(id, k -> new Data());
    }

    private static LilithState read(NbtCompound nbt) {
        LilithState state = new LilithState();
        for (String key : nbt.getKeys()) {
            NbtCompound n = nbt.getCompound(key);
            Data d = new Data();
            d.ticksLeft = n.getInt("ticks");
            d.toasts = n.getInt("toasts");
            d.gifts = n.getInt("gifts");
            d.hearts = n.getInt("hearts");
            // в старом сохранении клинок и жемчужина выдавались за 2-й и 4-й тосты
            d.items = n.contains("items") ? n.getInt("items") : Math.min(d.toasts / 2, 2);
            d.summoned = n.getBoolean("summoned");
            d.met = n.getBoolean("met");
            state.players.put(UUID.fromString(key), d);
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        players.forEach((id, d) -> {
            NbtCompound n = new NbtCompound();
            n.putInt("ticks", d.ticksLeft);
            n.putInt("toasts", d.toasts);
            n.putInt("gifts", d.gifts);
            n.putInt("hearts", d.hearts);
            n.putInt("items", d.items);
            n.putBoolean("summoned", d.summoned);
            n.putBoolean("met", d.met);
            nbt.put(id.toString(), n);
        });
        return nbt;
    }
}
