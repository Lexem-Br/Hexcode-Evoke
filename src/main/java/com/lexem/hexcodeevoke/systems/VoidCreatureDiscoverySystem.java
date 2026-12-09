package com.lexem.hexcodeevoke.systems;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.spatial.SpatialResource;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.NotificationUtil;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.lexem.hexcodeevoke.components.EvokerComponent;
import com.lexem.hexcodeevoke.memories.VoidCreatureMemoryProvider;
import com.lexem.hexcodeevoke.utils.voidarena.VoidCreatures;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VoidCreatureDiscoverySystem extends DelayedEntitySystem<EntityStore> {
    private static final float CHECK_INTERVAL = 1.0f;
    private static final double DISCOVERY_RANGE = 16.0;
    private static final String NOTIFICATION_ITEM = "Evoke_Book";

    public VoidCreatureDiscoverySystem() {
        super(CHECK_INTERVAL);
    }

    @Override
    public void tick(
            float dt,
            int index,
            @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
            @Nonnull Store<EntityStore> store,
            @Nonnull CommandBuffer<EntityStore> commandBuffer
    ) {
        EvokerComponent evoker = archetypeChunk.getComponent(index, EvokerComponent.getComponentType());
        TransformComponent transform = archetypeChunk.getComponent(index, TransformComponent.getComponentType());
        if (evoker == null || transform == null) return;

        SpatialResource<Ref<EntityStore>, EntityStore> npcSpatial = store.getResource(NPCPlugin.get().getNpcSpatialResource());
        List<Ref<EntityStore>> results = SpatialResource.getThreadLocalReferenceList();
        npcSpatial.getSpatialStructure().collect(transform.getPosition(), DISCOVERY_RANGE, results);
        if (results.isEmpty()) return;

        Ref<EntityStore> playerRef = archetypeChunk.getReferenceTo(index);
        PlayerRef playerRefComponent = archetypeChunk.getComponent(index, PlayerRef.getComponentType());
        Set<String> handled = new HashSet<>();
        for (Ref<EntityStore> npcRef : new ArrayList<>(results)) {
            NPCComponent npc = commandBuffer.getComponent(npcRef, NPCComponent.getComponentType());
            VoidCreatures.VoidCreature creature = npc != null ? VoidCreatures.byRole(npc.getRoleName()) : null;
            if (creature == null || !handled.add(creature.id())) continue;

            if (evoker.discoverVoidCreature(creature.id())) notifyDiscovered(playerRefComponent, creature);

            commandBuffer.run(s -> {
                if (playerRef.isValid() && npcRef.isValid() && VoidCreatureMemoryProvider.canAward(s, playerRef, creature)) {
                    VoidCreatureMemoryProvider.award(s, playerRef, creature, npcRef);
                }
            });
        }
    }

    private static void notifyDiscovered(PlayerRef playerRef, @Nonnull VoidCreatures.VoidCreature creature) {
        if (playerRef == null) return;

        NotificationUtil.sendNotification(
                playerRef.getPacketHandler(),
                Message.translation("evoke.book.void_creatures.discovered.title"),
                Message.translation("evoke.book.void_creatures.discovered.description").param("name", Message.translation(creature.nameKey())),
                new ItemStack(NOTIFICATION_ITEM, 1).toPacket(),
                NotificationStyle.Success
        );
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(
                Player.getComponentType(),
                PlayerRef.getComponentType(),
                TransformComponent.getComponentType(),
                EvokerComponent.getComponentType()
        );
    }
}
