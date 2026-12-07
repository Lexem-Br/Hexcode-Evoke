package com.lexem.hexcodeevoke.npc.actions.hexcreature;

import com.hypixel.hytale.common.util.StringUtil;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.asset.builder.BuilderSupport;
import com.hypixel.hytale.server.npc.corecomponents.ActionBase;
import com.hypixel.hytale.server.npc.instructions.ExecutionSupport;
import com.hypixel.hytale.server.npc.sensorinfo.InfoProvider;
import com.hypixel.hytale.server.npc.util.BlockPlacementHelper;
import com.lexem.hexcodeevoke.npc.actions.hexcreature.builders.BuilderActionLaySnow;
import com.lexem.hexcodeevoke.utils.block.BlockUtils;
import org.joml.Vector3d;
import org.joml.Vector3i;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class ActionLaySnow extends ActionBase {
    private static final double FEET_TOLERANCE = 0.05;

    protected final String block;
    protected final String[] skipBlocks;
    protected final double interval;
    protected double cooldown;

    public ActionLaySnow(@Nonnull BuilderActionLaySnow builder, @Nonnull BuilderSupport support) {
        super(builder);
        this.block = builder.getBlock(support);
        this.skipBlocks = builder.getSkipBlocks(support);
        this.interval = builder.getInterval(support);
    }

    @Override
    public boolean execute(@Nonnull Ref<EntityStore> npcRef, @Nonnull ExecutionSupport executionSupport, @Nullable InfoProvider sensorInfo, double dt, @Nonnull Store<EntityStore> store) {
        super.execute(npcRef, executionSupport, sensorInfo, dt, store);

        this.cooldown -= dt;
        if (this.cooldown > 0) return true;
        this.cooldown = this.interval;

        TransformComponent transformComponent = store.getComponent(npcRef, TransformComponent.getComponentType());
        if (transformComponent == null) return true;

        Vector3d position = transformComponent.getPosition();
        int x = MathUtil.floor(position.x);
        int y = MathUtil.floor(position.y + FEET_TOLERANCE);
        int z = MathUtil.floor(position.z);

        World world = store.getExternalData().getWorld();
        if (canLaySnow(world, x, y, z)) {
            BlockUtils.setBlock(world, new Vector3i(x, y, z), this.block, RotationTuple.NONE_INDEX, SetBlockSettings.NONE);
        }
        return true;
    }

    private boolean canLaySnow(@Nonnull World world, int x, int y, int z) {
        BlockSection feetSection = getSection(world, x, y, z);
        if (feetSection == null || feetSection.get(x, y, z) != BlockType.EMPTY_ID) return false;

        BlockSection belowSection = getSection(world, x, y - 1, z);
        if (belowSection == null) return false;

        BlockType below = BlockType.getAssetMap().getAsset(belowSection.get(x, y - 1, z));
        if (below == null || isSkipped(below)) return false;

        return BlockPlacementHelper.testSupportingBlock(below, belowSection.getRotationIndex(x, y - 1, z), belowSection.getFiller(x, y - 1, z));
    }

    private boolean isSkipped(@Nonnull BlockType blockType) {
        String id = blockType.getId();
        String baseId = blockType.getDefaultStateKey();
        for (String pattern : this.skipBlocks) {
            if (StringUtil.isGlobMatching(pattern, id)) return true;
            if (baseId != null && StringUtil.isGlobMatching(pattern, baseId)) return true;
        }
        return false;
    }

    @Nullable
    private static BlockSection getSection(@Nonnull World world, int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> sectionRef = chunkStore.getChunkSectionReferenceAtBlock(x, y, z);
        if (sectionRef == null || !sectionRef.isValid()) return null;
        return chunkStore.getStore().getComponent(sectionRef, BlockSection.getComponentType());
    }
}
