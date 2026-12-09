package com.lexem.hexcodeevoke.npc.actions.hexcreature.builders;

import com.google.gson.JsonElement;
import com.hypixel.hytale.server.npc.asset.builder.BuilderDescriptorState;
import com.hypixel.hytale.server.npc.asset.builder.BuilderSupport;
import com.hypixel.hytale.server.npc.asset.builder.InstructionType;
import com.hypixel.hytale.server.npc.asset.builder.holder.AssetArrayHolder;
import com.hypixel.hytale.server.npc.asset.builder.holder.AssetHolder;
import com.hypixel.hytale.server.npc.asset.builder.holder.DoubleHolder;
import com.hypixel.hytale.server.npc.asset.builder.validators.DoubleSingleValidator;
import com.hypixel.hytale.server.npc.asset.builder.validators.AssetValidator;
import com.hypixel.hytale.server.npc.asset.builder.validators.asset.ItemExistsValidator;
import com.hypixel.hytale.server.npc.corecomponents.builders.BuilderActionBase;
import com.hypixel.hytale.server.npc.instructions.Action;
import com.lexem.hexcodeevoke.npc.actions.hexcreature.ActionLaySnow;

import javax.annotation.Nonnull;
import java.util.EnumSet;

public class BuilderActionLaySnow extends BuilderActionBase {
    protected final AssetHolder block = new AssetHolder();
    protected final AssetArrayHolder skipBlocks = new AssetArrayHolder();
    protected final DoubleHolder interval = new DoubleHolder();

    public BuilderActionLaySnow() {
    }

    @Nonnull
    @Override
    public String getShortDescription() {
        return "Lay a snow layer under the NPC";
    }

    @Nonnull
    @Override
    public String getLongDescription() {
        return "Places the block in the empty cell at the NPC feet when the block below is a full solid block that matches none of the skipped patterns";
    }

    @Nonnull
    @Override
    public Action build(@Nonnull BuilderSupport builderSupport) {
        return new ActionLaySnow(this, builderSupport);
    }

    @Nonnull
    @Override
    public BuilderDescriptorState getBuilderDescriptorState() {
        return BuilderDescriptorState.Stable;
    }

    @Nonnull
    @Override
    public BuilderActionLaySnow readConfig(@Nonnull JsonElement data) {
        this.getAsset(data, "Block", this.block, "Evoke_Snow_Layer", ItemExistsValidator.requireBlock(), BuilderDescriptorState.Stable, "The block placed at the NPC feet", null);
        this.getAssetArray(
            data,
            "SkipBlocks",
            this.skipBlocks,
            new String[]{"Soil_Snow*", "Rock_Ice*"},
            0,
            Integer.MAX_VALUE,
            ItemExistsValidator.withConfig(EnumSet.of(AssetValidator.Config.LIST_CAN_BE_EMPTY, AssetValidator.Config.MATCHER)),
            BuilderDescriptorState.Stable,
            "Glob patterns of blocks that never get the layer on top",
            null
        );
        this.getDouble(data, "Interval", this.interval, 0.25, DoubleSingleValidator.greater0(), BuilderDescriptorState.Stable, "Seconds between placement checks", null);
        this.requireInstructionType(InstructionType.NPCOnlyInstructions);
        return this;
    }

    public String getBlock(@Nonnull BuilderSupport support) {
        return this.block.get(support.getExecutionContext());
    }

    public String[] getSkipBlocks(@Nonnull BuilderSupport support) {
        String[] patterns = this.skipBlocks.get(support.getExecutionContext());
        return patterns != null ? patterns : new String[0];
    }

    public double getInterval(@Nonnull BuilderSupport support) {
        return this.interval.get(support.getExecutionContext());
    }
}
