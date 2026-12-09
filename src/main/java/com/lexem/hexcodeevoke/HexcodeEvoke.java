package com.lexem.hexcodeevoke;

import com.hypixel.hytale.assetstore.AssetRegistry;
import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.assetstore.event.RemovedAssetsEvent;
import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.events.RemoveWorldEvent;
import com.hypixel.hytale.server.core.util.Config;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.lexem.hexcodeevoke.assets.VoidArenaRewardsAsset;
import com.lexem.hexcodeevoke.builtin.HexcodeBuiltin;
import com.lexem.hexcodeevoke.commands.EvokerCommand;
import com.lexem.hexcodeevoke.commands.VoidArenaCommand;
import com.lexem.hexcodeevoke.components.DeflectableProjectileComponent;
import com.lexem.hexcodeevoke.components.EssenceTrayComponent;
import com.lexem.hexcodeevoke.components.EvokerComponent;
import com.lexem.hexcodeevoke.components.HexCreatureComponent;
import com.lexem.hexcodeevoke.components.HexCreatureMinionComponent;
import com.lexem.hexcodeevoke.components.MannequinArmorComponent;
import com.lexem.hexcodeevoke.events.SaveHexCreatureEvent;
import com.lexem.hexcodeevoke.events.SaveHexCreatureMinionEvent;
import com.lexem.hexcodeevoke.handlers.SaveHexCreatureHandler;
import com.lexem.hexcodeevoke.handlers.SaveHexCreatureMinionHandler;
import com.lexem.hexcodeevoke.hexitems.AllowedHexCreatureMinionsAsset;
import com.lexem.hexcodeevoke.hexitems.AllowedHexItemsAsset;
import com.lexem.hexcodeevoke.interactions.*;
import com.lexem.hexcodeevoke.memories.HexCreatureMemoryProvider;
import com.lexem.hexcodeevoke.memories.VoidCreatureMemoryProvider;
import com.lexem.hexcodeevoke.npc.actions.chest.builders.*;
import com.lexem.hexcodeevoke.npc.actions.farming.builders.*;
import com.lexem.hexcodeevoke.npc.actions.hexcreature.builders.*;
import com.lexem.hexcodeevoke.npc.actions.minion.builders.*;
import com.lexem.hexcodeevoke.npc.actions.movement.builders.*;
import com.lexem.hexcodeevoke.npc.actions.refuel.builders.*;
import com.lexem.hexcodeevoke.npc.actions.voidarena.builders.*;
import com.lexem.hexcodeevoke.npc.bodymotions.builders.BuilderTeleportHexCreature;
import com.lexem.hexcodeevoke.npc.filters.chest.builders.*;
import com.lexem.hexcodeevoke.npc.filters.farming.builders.*;
import com.lexem.hexcodeevoke.npc.filters.inventory.builders.*;
import com.lexem.hexcodeevoke.npc.filters.minion.builders.*;
import com.lexem.hexcodeevoke.npc.filters.owner.builders.*;
import com.lexem.hexcodeevoke.npc.sensors.chest.builders.*;
import com.lexem.hexcodeevoke.npc.sensors.farming.builders.*;
import com.lexem.hexcodeevoke.npc.sensors.movement.builders.*;
import com.lexem.hexcodeevoke.npc.sensors.owner.builders.*;
import com.lexem.hexcodeevoke.npc.sensors.refuel.builders.*;
import com.lexem.hexcodeevoke.resources.HexCreatureRegistry;
import com.lexem.hexcodeevoke.resources.VoidArenaRegistry;
import com.lexem.hexcodeevoke.systems.EssenceTraySystems;
import com.lexem.hexcodeevoke.systems.HexCreatureBreathingSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureClimbStateSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureComponentsSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureCrawlSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureFlightSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureLifeEssenceSystem;
import com.lexem.hexcodeevoke.systems.HexCreaturePickupSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureRevocationSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureStateRestoreSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureStateSaveSystem;
import com.lexem.hexcodeevoke.systems.HexCreatureTrackingSystem;
import com.lexem.hexcodeevoke.systems.MannequinArmorSystems;
import com.lexem.hexcodeevoke.systems.NPCDeathSystem;
import com.lexem.hexcodeevoke.systems.OffHandItemStateResetSystem;
import com.lexem.hexcodeevoke.systems.PlayerJoinSystem;
import com.lexem.hexcodeevoke.systems.ProjectileDeflectSystem;
import com.lexem.hexcodeevoke.systems.VoidArenaSystem;
import com.lexem.hexcodeevoke.systems.VoidCreatureDiscoverySystem;
import com.lexem.hexcodeevoke.systems.WorldStallWatchdogSystem;
import com.lexem.hexcodeevoke.utils.debug.ParticleLoops;
import com.lexem.hexcodeevoke.utils.debug.WorldStallWatchdog;
import com.lexem.hexcodeevoke.utils.voidarena.VoidArenaManager;
import com.riprod.patchly.PatchManager;

import javax.annotation.Nonnull;

public class HexcodeEvoke extends JavaPlugin {

    private final PatchManager patchManager;
    private final Config<HexcodeEvokeConfig> config = withConfig(HexcodeEvokeConfig.CODEC);
    private static HexcodeEvoke instance;

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    public HexcodeEvoke(@Nonnull JavaPluginInit init) {
        super(init);
        patchManager = new PatchManager(this);
        instance = this;
        LOGGER.atInfo().log(this.getName() + " version " + this.getManifest().getVersion().toString());
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("Setting up plugin " + this.getName());
        if (config.get().isWorldStallWatchdogEnabled()) WorldStallWatchdog.start();
        patchManager.install();

        if (isHexcodePresent()) {
            HexcodeBuiltin.Setup();
        } else {
            LOGGER.atInfo().log("Hexcode not installed");
        }

        this.registerAssets();
        this.registerNPCComponents();
        this.registerComponents();
        this.registerEvents();
        com.lexem.hexcodeevoke.pages.HCProfilePage.registerPacketFilter();
        this.registerCommands();
        this.registerHexItems();
        HexCreatureMemoryProvider.register();
        VoidCreatureMemoryProvider.register();
    }

    private void registerAssets() {
        AssetRegistry.register(
            HytaleAssetStore
                .builder(AllowedHexItemsAsset.class, new DefaultAssetMap<String, AllowedHexItemsAsset>())
                .setPath("Evoke/AllowedHexItems")
                .setCodec(AllowedHexItemsAsset.CODEC)
                .setKeyFunction(AllowedHexItemsAsset::getId)
                .build());

        AssetRegistry.register(
                HytaleAssetStore
                        .builder(AllowedHexCreatureMinionsAsset.class, new DefaultAssetMap<String, AllowedHexCreatureMinionsAsset>())
                        .setPath("Evoke/AllowedHexCreatureMinions")
                        .setCodec(AllowedHexCreatureMinionsAsset.CODEC)
                        .setKeyFunction(AllowedHexCreatureMinionsAsset::getId)
                        .build());

        AssetRegistry.register(
                HytaleAssetStore
                        .builder(VoidArenaRewardsAsset.class, new DefaultAssetMap<String, VoidArenaRewardsAsset>())
                        .setPath("Evoke/VoidArenaRewards")
                        .setCodec(VoidArenaRewardsAsset.CODEC)
                        .setKeyFunction(VoidArenaRewardsAsset::getId)
                        .build());

        getEventRegistry().register(LoadedAssetsEvent.class, AllowedHexItemsAsset.class, this::onHexItemsLoaded);
        getEventRegistry().register(RemovedAssetsEvent.class, AllowedHexItemsAsset.class, this::onHexItemsRemoved);
        getEventRegistry().register(LoadedAssetsEvent.class, AllowedHexCreatureMinionsAsset.class, this::onHexMinionsLoaded);
        getEventRegistry().register(RemovedAssetsEvent.class, AllowedHexCreatureMinionsAsset.class, this::onHexMinionsRemoved);
    }

    private void onHexItemsLoaded(@Nonnull LoadedAssetsEvent<String, AllowedHexItemsAsset, DefaultAssetMap<String, AllowedHexItemsAsset>> event) {
        AllowedHexItemsAsset.invalidateCache();
    }

    private void onHexItemsRemoved(@Nonnull RemovedAssetsEvent<String, AllowedHexItemsAsset, DefaultAssetMap<String, AllowedHexItemsAsset>> event) {
        AllowedHexItemsAsset.invalidateCache();
    }

    private void onHexMinionsLoaded(@Nonnull LoadedAssetsEvent<String, AllowedHexCreatureMinionsAsset, DefaultAssetMap<String, AllowedHexCreatureMinionsAsset>> event) {
        AllowedHexCreatureMinionsAsset.invalidateCache();
    }

    private void onHexMinionsRemoved(@Nonnull RemovedAssetsEvent<String, AllowedHexCreatureMinionsAsset, DefaultAssetMap<String, AllowedHexCreatureMinionsAsset>> event) {
        AllowedHexCreatureMinionsAsset.invalidateCache();
    }

    private void registerNPCComponents() {
        NPCPlugin npcPlugin = NPCPlugin.get();
        this.registerActions(npcPlugin);
        this.registerBodyMotions(npcPlugin);
        this.registerFilters(npcPlugin);
        this.registerSensors(npcPlugin);
    }

    private void registerActions(NPCPlugin npcPlugin) {
        npcPlugin.registerCoreComponentType("Evoke:SetInteractableFlockLeader", BuilderActionSetInteractableFlockLeader::new);
        npcPlugin.registerCoreComponentType("Evoke:OpenHCProfile", BuilderActionOpenHCProfile::new);
        npcPlugin.registerCoreComponentType("Evoke:HCPickUpItem", BuilderActionHCPickUpItem::new);
        npcPlugin.registerCoreComponentType("Evoke:HarvestCrop", BuilderActionHarvestCrop::new);
        npcPlugin.registerCoreComponentType("Evoke:StoreItems", BuilderActionStoreItems::new);
        npcPlugin.registerCoreComponentType("Evoke:WaterSoil", BuilderActionWaterSoil::new);
        npcPlugin.registerCoreComponentType("Evoke:RefillWateringCan", BuilderActionRefillWateringCan::new);
        npcPlugin.registerCoreComponentType("Evoke:SetMotionController", BuilderActionSetMotionController::new);
        npcPlugin.registerCoreComponentType("Evoke:FertilizeSoil", BuilderActionFertilizeSoil::new);
        npcPlugin.registerCoreComponentType("Evoke:SpawnMinion", BuilderActionSpawnMinion::new);
        npcPlugin.registerCoreComponentType("Evoke:CreateTasks", BuilderActionCreateTasks::new);
        npcPlugin.registerCoreComponentType("Evoke:AnalyzeChest", BuilderActionAnalyzeChest::new);
        npcPlugin.registerCoreComponentType("Evoke:TakeItemFromChestTask", BuilderActionTakeItemFromChestTask::new);
        npcPlugin.registerCoreComponentType("Evoke:RemoveMinionTask", BuilderActionRemoveMinionTask::new);
        npcPlugin.registerCoreComponentType("Evoke:OpenChestAnimation", BuilderActionOpenChestAnimation::new);
        npcPlugin.registerCoreComponentType("Evoke:TargetPlayAnimation", BuilderActionTargetPlayAnimation::new);
        npcPlugin.registerCoreComponentType("Evoke:TakeChestTask", BuilderActionTakeChestTask::new);
        npcPlugin.registerCoreComponentType("Evoke:TransferItemsToTargetNPC", BuilderActionTransferItemsToTargetNPC::new);
        npcPlugin.registerCoreComponentType("Evoke:MinionCreateSearchTasks", BuilderActionMinionCreateSearchTasks::new);
        npcPlugin.registerCoreComponentType("Evoke:Unstuck", BuilderActionUnstuck::new);
        npcPlugin.registerCoreComponentType("Evoke:FairyFlight", BuilderActionFairyFlight::new);
        npcPlugin.registerCoreComponentType("Evoke:AbandonMinionTask", BuilderActionAbandonMinionTask::new);
        npcPlugin.registerCoreComponentType("Evoke:MemorizeChest", BuilderActionMemorizeChest::new);
        npcPlugin.registerCoreComponentType("Evoke:ResetChestExploration", BuilderActionResetChestExploration::new);
        npcPlugin.registerCoreComponentType("Evoke:OpenArcaneCodexSearch", BuilderActionOpenArcaneCodexSearch::new);
        npcPlugin.registerCoreComponentType("Evoke:CaptureCrawlTarget", BuilderActionCaptureCrawlTarget::new);
        npcPlugin.registerCoreComponentType("Evoke:Crawl", BuilderActionCrawl::new);
        npcPlugin.registerCoreComponentType("Evoke:StartRefuel", BuilderActionStartRefuel::new);
        npcPlugin.registerCoreComponentType("Evoke:TakeTrayEssence", BuilderActionTakeTrayEssence::new);
        npcPlugin.registerCoreComponentType("Evoke:FinishRefuel", BuilderActionFinishRefuel::new);
        npcPlugin.registerCoreComponentType("Evoke:SnapToBlockCenter", BuilderActionSnapToBlockCenter::new);
        npcPlugin.registerCoreComponentType("Evoke:TransportItems", BuilderActionTransportItems::new);
        npcPlugin.registerCoreComponentType("Evoke:LaySnow", BuilderActionLaySnow::new);
        npcPlugin.registerCoreComponentType("Evoke:VoidArenaWave", () -> new BuilderActionVoidArenaWave(false));
        npcPlugin.registerCoreComponentType("Evoke:VoidArenaWaveCleared", () -> new BuilderActionVoidArenaWave(true));
        npcPlugin.registerCoreComponentType("Evoke:VoidArenaVictory", BuilderActionVoidArenaVictory::new);
        npcPlugin.registerCoreComponentType("Evoke:VoidArenaSpawn", BuilderActionVoidArenaSpawn::new);
        npcPlugin.registerCoreComponentType("Evoke:VoidArenaBlink", BuilderActionVoidArenaBlink::new);
        npcPlugin.registerCoreComponentType("Evoke:InterruptAttack", BuilderActionInterruptAttack::new);
    }

    private void registerBodyMotions(NPCPlugin npcPlugin) {
        npcPlugin.registerCoreComponentType("Evoke:Teleport", BuilderTeleportHexCreature::new);
    }

    private void registerFilters(NPCPlugin npcPlugin) {
        npcPlugin.registerCoreComponentType("Evoke:IsInventoryFull", BuilderFilterIsInventoryFull::new);
        npcPlugin.registerCoreComponentType("Evoke:IsEvoker", BuilderFilterIsEvoker::new);
        npcPlugin.registerCoreComponentType("Evoke:HasHarvestableCrop", BuilderFilterHasHarvestableCrop::new);
        npcPlugin.registerCoreComponentType("Evoke:HasUsableItemInHand", BuilderFilterHasUsableItemInHand::new);
        npcPlugin.registerCoreComponentType("Evoke:HasBrokenItemInHand", BuilderFilterHasBrokenItemInHand::new);
        npcPlugin.registerCoreComponentType("Evoke:HasWettableSoil", BuilderFilterHasWettableSoil::new);
        npcPlugin.registerCoreComponentType("Evoke:HasWateringCan", BuilderFilterHasWateringCan::new);
        npcPlugin.registerCoreComponentType("Evoke:HasWaterSourceNearby", BuilderFilterHasWaterSourceNearby::new);
        npcPlugin.registerCoreComponentType("Evoke:HasFertilizableSoil", BuilderFilterHasFertilizableSoil::new);
        npcPlugin.registerCoreComponentType("Evoke:HasChestNearby", BuilderFilterHasChestNearby::new);
        npcPlugin.registerCoreComponentType("Evoke:NeedsMoreMinions", BuilderFilterNeedsMoreMinions::new);
        npcPlugin.registerCoreComponentType("Evoke:HasItemsOnInventory", BuilderFilterHasItemsOnInventory::new);
        npcPlugin.registerCoreComponentType("Evoke:HasMinionOnStatus", BuilderFilterHasMinionOnStatus::new);
        npcPlugin.registerCoreComponentType("Evoke:HasChestTask", BuilderFilterHasChestTask::new);
        npcPlugin.registerCoreComponentType("Evoke:IsOwner", BuilderFilterIsOwner::new);
        npcPlugin.registerCoreComponentType("Evoke:OwnerHasItem", BuilderFilterOwnerHasItem::new);
        npcPlugin.registerCoreComponentType("Evoke:MinionHasActiveTask", BuilderFilterMinionHasActiveTask::new);
        npcPlugin.registerCoreComponentType("Evoke:CanTransferItemsToTargetNPC", BuilderFilterCanTransferItemsToTargetNPC::new);
        npcPlugin.registerCoreComponentType("Evoke:IsTargetCrouch", BuilderFilterIsTargetCrouch::new);
    }

    private void registerSensors(NPCPlugin npcPlugin) {
        npcPlugin.registerCoreComponentType("Evoke:ReadPosition", BuilderSensorEvokeReadPosition::new);
        npcPlugin.registerCoreComponentType("Evoke:HarvestableCropFinder", BuilderSensorHarvestableCropFinder::new);
        npcPlugin.registerCoreComponentType("Evoke:ChestFinder", BuilderSensorChestFinder::new);
        npcPlugin.registerCoreComponentType("Evoke:WettableSoilFinder", BuilderSensorWettableSoilFinder::new);
        npcPlugin.registerCoreComponentType("Evoke:WaterSourceFinder", BuilderSensorWaterSourceFinder::new);
        npcPlugin.registerCoreComponentType("Evoke:EvokerPosition", BuilderSensorEvokerPosition::new);
        npcPlugin.registerCoreComponentType("Evoke:FertilizableSoilFinder", BuilderSensorFertilizableSoilFinder::new);
        npcPlugin.registerCoreComponentType("Evoke:SearchChestTaskPosition", BuilderSensorSearchChestTaskPosition::new);
        npcPlugin.registerCoreComponentType("Evoke:IsStuck", BuilderSensorIsStuck::new);
        npcPlugin.registerCoreComponentType("Evoke:ChestTaskStuck", BuilderSensorChestTaskStuck::new);
        npcPlugin.registerCoreComponentType("Evoke:SearchedChestPosition", BuilderSensorSearchedChestPosition::new);
        npcPlugin.registerCoreComponentType("Evoke:FindChestToExplore", BuilderSensorFindChestToExplore::new);
        npcPlugin.registerCoreComponentType("Evoke:Interactor", BuilderSensorInteractor::new);
        npcPlugin.registerCoreComponentType("Evoke:CrawlPath", BuilderSensorCrawlPath::new);
        npcPlugin.registerCoreComponentType("Evoke:IsCrawling", BuilderSensorIsCrawling::new);
        npcPlugin.registerCoreComponentType("Evoke:NeedsEssenceTray", BuilderSensorNeedsEssenceTray::new);
        npcPlugin.registerCoreComponentType("Evoke:RefuelPosition", BuilderSensorRefuelPosition::new);
        npcPlugin.registerCoreComponentType("Evoke:TransportTarget", BuilderSensorTransportTarget::new);
    }

    private void registerComponents() {
        var registry = getEntityStoreRegistry();

        var evokerType = registry.registerComponent(
                EvokerComponent.class,
                "Evoker_PlayerData",
                EvokerComponent.CODEC
        );
        EvokerComponent.setComponentType(evokerType);

        var hexCreatureType = registry.registerComponent(
                HexCreatureComponent.class,
                "HexCreature_Data",
                HexCreatureComponent.CODEC
        );
        HexCreatureComponent.setComponentType(hexCreatureType);

        var hexCreatureMinionType = registry.registerComponent(
                HexCreatureMinionComponent.class,
                "HexCreatureMinion_Data",
                HexCreatureMinionComponent.CODEC
        );
        HexCreatureMinionComponent.setComponentType(hexCreatureMinionType);

        registry.registerSystem(new PlayerJoinSystem());
        registry.registerSystem(new HexCreatureComponentsSystem());
        registry.registerSystem(new HexCreatureRevocationSystem());
        registry.registerSystem(new NPCDeathSystem());
        registry.registerSystem(new HexCreatureTrackingSystem());
        registry.registerSystem(new HexCreatureStateSaveSystem());
        registry.registerSystem(new HexCreatureStateRestoreSystem());
        registry.registerSystem(new HexCreaturePickupSystem());
        registry.registerSystem(new HexCreatureLifeEssenceSystem());
        registry.registerSystem(new HexCreatureClimbStateSystem());
        registry.registerSystem(new HexCreatureCrawlSystem());
        registry.registerSystem(new HexCreatureFlightSystem());
        registry.registerSystem(new HexCreatureBreathingSystem());
        registry.registerSystem(new OffHandItemStateResetSystem());
        if (config.get().isWorldStallWatchdogEnabled()) registry.registerSystem(new WorldStallWatchdogSystem());
        registry.registerSystem(new VoidArenaSystem());
        registry.registerSystem(new VoidCreatureDiscoverySystem());

        DeflectableProjectileComponent.setComponentType(registry.registerComponent(
                DeflectableProjectileComponent.class,
                () -> {
                    throw new UnsupportedOperationException();
                }
        ));
        registry.registerSystem(new ProjectileDeflectSystem());

        HexCreatureRegistry.setResourceType(Universe.registerResource(
                HexCreatureRegistry.class,
                HexCreatureRegistry.ID,
                HexCreatureRegistry.CODEC
        ));

        VoidArenaRegistry.setResourceType(Universe.registerResource(
                VoidArenaRegistry.class,
                VoidArenaRegistry.ID,
                VoidArenaRegistry.CODEC
        ));

        var chunkRegistry = getChunkStoreRegistry();

        var mannequinArmorType = chunkRegistry.registerComponent(
                MannequinArmorComponent.class,
                MannequinArmorComponent.ID,
                MannequinArmorComponent.CODEC
        );
        MannequinArmorComponent.setComponentType(mannequinArmorType);

        chunkRegistry.registerSystem(new MannequinArmorSystems.Lifecycle());
        chunkRegistry.registerSystem(new MannequinArmorSystems.Reconcile());

        var essenceTrayType = chunkRegistry.registerComponent(
                EssenceTrayComponent.class,
                EssenceTrayComponent.ID,
                EssenceTrayComponent.CODEC
        );
        EssenceTrayComponent.setComponentType(essenceTrayType);

        chunkRegistry.registerSystem(new EssenceTraySystems.Lifecycle());
    }

    private void registerEvents() {
        getEventRegistry().register(SaveHexCreatureEvent.class, new SaveHexCreatureHandler());
        getEventRegistry().register(SaveHexCreatureMinionEvent.class, new SaveHexCreatureMinionHandler());
        getEventRegistry().registerGlobal(RemoveWorldEvent.class, VoidArenaManager::onWorldRemoved);
    }

    private void registerCommands() {
        getCommandRegistry().registerCommand(new EvokerCommand());
        getCommandRegistry().registerCommand(new VoidArenaCommand());
    }

    private void registerHexItems() {
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:HexCreature", HexCreatureInteraction.class, HexCreatureInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:TargetSelection", TargetSelectionInteraction.class, TargetSelectionInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:Follow", FollowInteraction.class, FollowInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:OpenBook", OpenEvokeBookInteraction.class, OpenEvokeBookInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:HCSelection", HCSelectionInteraction.class, HCSelectionInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:ChangeStatWandParticles", ChangeStatWandParticlesInteraction.class, ChangeStatWandParticlesInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("EvokeHexCreature", InteractionAliases.HexCreature.class, InteractionAliases.HexCreature.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("EvokeTargetSelection", InteractionAliases.TargetSelection.class, InteractionAliases.TargetSelection.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("EvokeFollow", InteractionAliases.Follow.class, InteractionAliases.Follow.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("OpenEvokeBook", InteractionAliases.OpenBook.class, InteractionAliases.OpenBook.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("EvokeHCSelection", InteractionAliases.HCSelection.class, InteractionAliases.HCSelection.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("ChangeStatWandParticles", InteractionAliases.ChangeStatWandParticles.class, InteractionAliases.ChangeStatWandParticles.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:Summon", SummonInteraction.class, SummonInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:IsHoldingCondition", IsHoldingConditionInteraction.class, IsHoldingConditionInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:OffHandContextCondition", OffHandContextConditionInteraction.class, OffHandContextConditionInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:OffHandItemState", OffHandItemStateInteraction.class, OffHandItemStateInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:SendMessage", SendMessageInteraction.class, SendMessageInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:MainHandReplace", MainHandReplaceInteraction.class, MainHandReplaceInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:MannequinArmor", MannequinArmorInteraction.class, MannequinArmorInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:VoidArenaPortal", VoidArenaPortalInteraction.class, VoidArenaPortalInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:VoidArenaActivate", VoidArenaActivateInteraction.class, VoidArenaActivateInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:OpenVoidArenaPortal", OpenVoidArenaPortalInteraction.class, OpenVoidArenaPortalInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:DeflectableProjectile", DeflectableProjectileInteraction.class, DeflectableProjectileInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:HitDetailEffect", HitDetailEffectInteraction.class, HitDetailEffectInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:SnowImpact", SnowImpactInteraction.class, SnowImpactInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:UnlockHexCreature", UnlockHexCreatureInteraction.class, UnlockHexCreatureInteraction.CODEC);
        this.getCodecRegistry(Interaction.CODEC).register("Evoke:UnlockRecipe", UnlockRecipeInteraction.class, UnlockRecipeInteraction.CODEC);
    }

    @Override
    protected void shutdown() {
        LOGGER.atInfo().log("Shutting down plugin " + this.getName());
        WorldStallWatchdog.stop();
        ParticleLoops.stopAll();
    }

    public static HexcodeEvoke get() {
        return instance;
    }

    private boolean isHexcodePresent() {
        PluginBase hexcode = PluginManager.get()
                .getPlugin(PluginIdentifier.fromString("Riprod:Hexcode"));
        return hexcode != null && hexcode.isEnabled();
    }

}
