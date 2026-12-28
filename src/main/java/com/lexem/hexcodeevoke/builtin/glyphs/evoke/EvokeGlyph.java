package com.lexem.hexcodeevoke.builtin.glyphs.evoke;

import com.lexem.hexcodeevoke.utils.hexcreature.HexCreatureUtils;
import com.riprod.hexcode.api.event.GlyphFizzleEvent;
import com.riprod.hexcode.api.execution.HexExecuter;
import com.riprod.hexcode.core.common.effects.component.EffectSlot;
import com.riprod.hexcode.core.common.effects.utils.EffectsUtils;
import com.riprod.hexcode.core.common.execution.context.HexContext;
import com.riprod.hexcode.core.common.glyphs.component.Glyph;
import com.riprod.hexcode.core.common.glyphs.registry.GlyphAsset;
import com.riprod.hexcode.core.common.glyphs.variables.BlockVar;
import com.riprod.hexcode.core.common.protection.BlockAction;
import com.riprod.hexcode.core.common.protection.HexProtection;
import org.joml.Vector3i;

public class EvokeGlyph extends GlyphAsset {
    public static final String TYPE = "Evoke";

    @Override
    public void execute(Glyph glyph, HexContext hexContext) {
        var target = glyph.readSlot(EvokeSlots.TARGET, hexContext);
        if (!(target instanceof BlockVar blockVar) || blockVar.getValue() == null) {
            HexExecuter.fail(glyph, hexContext, GlyphFizzleEvent.Reason.HANDLER_FAILED, "Target must be a Block");
            return;
        }

        evokeBlock(glyph, hexContext, blockVar.getValue());
        HexExecuter.continueFromSlot(glyph, Glyph.NEXT_SLOT, hexContext);
    }

    private void evokeBlock(Glyph glyph, HexContext hexContext, Vector3i blockPos) {
        var accessor = hexContext.getAccessor();
        var caster = hexContext.getRootRef();
        if (!caster.isValid()) return;

        var world = accessor.getExternalData().getWorld();
        if (!HexProtection.canModifyBlock(world, caster, accessor, new Vector3i(blockPos), BlockAction.BREAK)) {
            EffectsUtils.fizzle(glyph, hexContext, new BlockVar(blockPos), "This block is protected");
            return;
        }

        if (!HexCreatureUtils.trySpawnHexCreature(blockPos, caster, accessor)) return;

        EffectsUtils.render(EffectSlot.Block, this, hexContext, EffectsUtils.blockCenter(blockPos), accessor);
        glyph.writeOutput(new BlockVar(blockPos), hexContext);
    }
}
