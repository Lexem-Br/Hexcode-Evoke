package com.lexem.hexcodeevoke.interactions;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.common.util.StringUtil;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockFace;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RequiredBlockFaceSupport;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInstantInteraction;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.util.BlockPlacementHelper;
import com.lexem.hexcodeevoke.utils.block.BlockUtils;
import org.joml.Vector3i;
import org.joml.Vector3ic;
import org.joml.Vector4d;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;

public class SnowImpactInteraction extends SimpleInstantInteraction {
    private String floorBlock = "Evoke_Snow_Layer";
    private String wallBlock = "Evoke_Snow_Wall";
    private String[] skipBlocks = new String[]{"*Snow*"};

    public static final BuilderCodec<SnowImpactInteraction> CODEC = BuilderCodec
            .builder(SnowImpactInteraction.class, SnowImpactInteraction::new, SimpleInstantInteraction.CODEC)
            .documentation("Leaves snow on the face of the block a projectile hit: the floor block on top, the wall block against a side, nothing underneath.")
            .append(new KeyedCodec<>("FloorBlock", Codec.STRING),
                    (o, v) -> o.floorBlock = v,
                    o -> o.floorBlock)
            .documentation("Block placed above the hit block when the projectile lands on its top face.")
            .add()
            .append(new KeyedCodec<>("WallBlock", Codec.STRING),
                    (o, v) -> o.wallBlock = v,
                    o -> o.wallBlock)
            .documentation("Block placed next to the hit block when the projectile hits a side face. It is rotated so its Support face touches the hit block.")
            .add()
            .append(new KeyedCodec<>("SkipBlocks", Codec.STRING_ARRAY),
                    (o, v) -> o.skipBlocks = v,
                    o -> o.skipBlocks)
            .documentation("Glob patterns of hit blocks that get no snow, such as snow itself.")
            .add()
            .build();

    @Override
    protected void firstRun(@Nonnull InteractionType type, @Nonnull InteractionContext context, @Nonnull CooldownHandler cooldownHandler) {
        BlockPosition hitBlock = context.getMetaStore().getIfPresentMetaObject(Interaction.TARGET_BLOCK_RAW);
        Vector4d hitLocation = context.getMetaStore().getIfPresentMetaObject(Interaction.HIT_LOCATION);
        CommandBuffer<EntityStore> commandBuffer = context.getCommandBuffer();
        if (hitBlock == null || hitLocation == null || commandBuffer == null) return;

        World world = commandBuffer.getExternalData().getWorld();
        int x = hitBlock.x, y = hitBlock.y, z = hitBlock.z;

        BlockSection hitSection = getSection(world, x, y, z);
        if (hitSection == null) return;
        BlockType hitType = BlockType.getAssetMap().getAsset(hitSection.get(x, y, z));
        if (hitType == null || isSkipped(hitType)) return;
        if (!BlockPlacementHelper.testSupportingBlock(hitType, hitSection.getRotationIndex(x, y, z), hitSection.getFiller(x, y, z))) return;

        BlockFace face = hitFace(hitLocation, x, y, z);
        if (face == BlockFace.DOWN) return;

        Vector3ic normal = face.getDirection();
        Vector3i target = new Vector3i(x + normal.x(), y + normal.y(), z + normal.z());
        if (!isAir(world, target)) return;

        if (face == BlockFace.UP) {
            BlockUtils.setBlock(world, target, floorBlock, RotationTuple.NONE_INDEX, SetBlockSettings.NONE);
            return;
        }

        BlockType wallType = BlockType.getAssetMap().getAsset(wallBlock);
        if (wallType == null) return;
        int rotation = rotationSupportedBy(wallType, BlockFace.flip(face));
        if (rotation < 0) return;
        BlockUtils.setBlock(world, target, wallBlock, rotation, SetBlockSettings.NONE);
    }

    @Override
    protected void simulateFirstRun(@Nonnull InteractionType type, @Nonnull InteractionContext context, @Nonnull CooldownHandler cooldownHandler) {
    }


    @Nonnull
    private static BlockFace hitFace(@Nonnull Vector4d hit, int x, int y, int z) {
        double dx = hit.x - (x + 0.5);
        double dy = hit.y - (y + 0.5);
        double dz = hit.z - (z + 0.5);
        double ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        Vector3i direction;
        if (ay >= ax && ay >= az) direction = new Vector3i(0, dy >= 0 ? 1 : -1, 0);
        else if (ax >= az) direction = new Vector3i(dx >= 0 ? 1 : -1, 0, 0);
        else direction = new Vector3i(0, 0, dz >= 0 ? 1 : -1);
        return faceOf(direction);
    }

    @Nonnull
    private static BlockFace faceOf(@Nonnull Vector3i direction) {
        for (int i = 0; i < 6; i++) {
            BlockFace face = BlockFace.VALUES[i];
            Vector3ic d = face.getDirection();
            if (d.x() == direction.x && d.y() == direction.y && d.z() == direction.z) return face;
        }
        return BlockFace.UP;
    }

    /** First yaw rotation whose Support asks for the given face, or -1. */
    private static int rotationSupportedBy(@Nonnull BlockType blockType, @Nonnull BlockFace face) {
        for (Rotation yaw : Rotation.values()) {
            int index = RotationTuple.index(yaw, Rotation.None, Rotation.None);
            Map<BlockFace, RequiredBlockFaceSupport[]> support = blockType.getSupport(index);
            if (support != null && support.containsKey(face)) return index;
        }
        return -1;
    }

    private static boolean isAir(@Nonnull World world, @Nonnull Vector3i pos) {
        BlockSection section = getSection(world, pos.x, pos.y, pos.z);
        return section != null && section.get(pos.x, pos.y, pos.z) == BlockType.EMPTY_ID;
    }

    private boolean isSkipped(@Nonnull BlockType blockType) {
        String id = blockType.getId();
        String baseId = blockType.getDefaultStateKey();
        for (String pattern : skipBlocks) {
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
