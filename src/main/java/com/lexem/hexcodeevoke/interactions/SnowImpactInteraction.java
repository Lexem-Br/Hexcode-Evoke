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
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class SnowImpactInteraction extends SimpleInstantInteraction {
    private String[] blocks = new String[]{"Evoke_Snow_Layer", "Evoke_Snow_Wall", "Evoke_Snow_Edge", "Evoke_Snow_Corner", "Evoke_Snow_Nook"};
    private String[] skipBlocks = new String[]{"*Snow*"};

    public static final BuilderCodec<SnowImpactInteraction> CODEC = BuilderCodec
            .builder(SnowImpactInteraction.class, SnowImpactInteraction::new, SimpleInstantInteraction.CODEC)
            .documentation("Leaves snow on the face of the block a projectile hit, next to that face. Snow already in that cell grows to cover the new face too, such as floor plus wall. Nothing happens on a bottom face.")
            .append(new KeyedCodec<>("Blocks", Codec.STRING_ARRAY),
                    (o, v) -> o.blocks = v,
                    o -> o.blocks)
            .documentation("Snow shapes. Each one covers the faces its Support asks for; the shape and yaw rotation whose Support matches the covered faces is placed.")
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
        Set<BlockFace> covered = coveredFaces(world, target);
        if (covered == null) return;

        BlockFace newFace = BlockFace.flip(face);
        if (!covered.add(newFace)) return;

        for (String blockId : blocks) {
            BlockType shape = BlockType.getAssetMap().getAsset(blockId);
            if (shape == null) continue;
            int rotation = rotationCovering(shape, covered);
            if (rotation < 0) continue;
            BlockUtils.setBlock(world, target, blockId, rotation, SetBlockSettings.NONE);
            return;
        }
    }

    /** Faces already covered by snow in the cell: none for air, null when something else is there. */
    @Nullable
    private Set<BlockFace> coveredFaces(@Nonnull World world, @Nonnull Vector3i pos) {
        BlockSection section = getSection(world, pos.x, pos.y, pos.z);
        if (section == null) return null;
        int blockId = section.get(pos.x, pos.y, pos.z);
        Set<BlockFace> faces = EnumSet.noneOf(BlockFace.class);
        if (blockId == BlockType.EMPTY_ID) return faces;

        BlockType blockType = BlockType.getAssetMap().getAsset(blockId);
        if (blockType == null || !isShape(blockType.getId())) return null;
        Map<BlockFace, RequiredBlockFaceSupport[]> support = blockType.getSupport(section.getRotationIndex(pos.x, pos.y, pos.z));
        if (support != null) faces.addAll(support.keySet());
        return faces;
    }

    private boolean isShape(@Nonnull String blockId) {
        for (String shape : blocks) {
            if (shape.equals(blockId)) return true;
        }
        return false;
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

    /** Yaw rotation whose Support asks for exactly these faces, or -1. */
    private static int rotationCovering(@Nonnull BlockType blockType, @Nonnull Set<BlockFace> faces) {
        for (Rotation yaw : Rotation.values()) {
            int index = RotationTuple.index(yaw, Rotation.None, Rotation.None);
            Map<BlockFace, RequiredBlockFaceSupport[]> support = blockType.getSupport(index);
            if (support != null && support.keySet().equals(faces)) return index;
        }
        return -1;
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
