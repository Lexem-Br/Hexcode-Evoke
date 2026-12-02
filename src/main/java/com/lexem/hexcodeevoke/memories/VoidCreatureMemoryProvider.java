package com.lexem.hexcodeevoke.memories;

import com.hypixel.hytale.builtin.adventure.memories.MemoriesPlugin;
import com.hypixel.hytale.builtin.adventure.memories.memories.Memory;
import com.hypixel.hytale.builtin.adventure.memories.memories.MemoryProvider;
import com.hypixel.hytale.builtin.adventure.memories.memories.npc.NPCMemory;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.lexem.hexcodeevoke.utils.voidarena.VoidCreatures;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class VoidCreatureMemoryProvider extends MemoryProvider<NPCMemory> {
    public static final String ID = "HexcodeEvoke_VoidCreature";
    public static final String CATEGORY = "VoidCreatures";
    private static final String LOCATION_KEY = "evoke.memories.location.void_arena";

    public VoidCreatureMemoryProvider() {
        super(ID, NPCMemory.CODEC, 0.0, 0.0);
    }

    public static void register() {
        if (!HexCreatureMemoryProvider.isAvailable()) return;
        MemoriesPlugin.get().registerMemoryProvider(new VoidCreatureMemoryProvider());
    }

    @Nonnull
    @Override
    public Map<String, Set<Memory>> getAllMemories() {
        Set<Memory> memories = new HashSet<>();
        for (VoidCreatures.VoidCreature creature : VoidCreatures.getAll()) {
            memories.add(new NPCMemory(creature.id(), creature.nameKey()));
        }

        Map<String, Set<Memory>> allMemories = new HashMap<>();
        allMemories.put(CATEGORY, memories);
        return allMemories;
    }

    public static boolean canAward(
            @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> playerRef,
            @Nonnull VoidCreatures.VoidCreature creature
    ) {
        return HexCreatureMemoryProvider.canAward(store, playerRef, creature.id(), creature.nameKey());
    }

    public static void award(
            @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> playerRef,
            @Nonnull VoidCreatures.VoidCreature creature,
            @Nonnull Ref<EntityStore> npcRef
    ) {
        HexCreatureMemoryProvider.award(store, playerRef, creature.id(), creature.nameKey(), npcRef, LOCATION_KEY);
    }
}
