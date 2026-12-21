package com.binaris.wizardry;

import com.binaris.wizardry.api.content.effect.MagicMobEffect;
import com.binaris.wizardry.api.content.event.*;
import com.binaris.wizardry.api.content.item.ArtifactItem;
import com.binaris.wizardry.api.content.spell.SpellContexts;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.content.Forfeit;
import com.binaris.wizardry.content.WizardryAttributeModifier;
import com.binaris.wizardry.content.data.SpellGlyphData;
import com.binaris.wizardry.content.effect.ContainmentEffect;
import com.binaris.wizardry.content.effect.DisintegrationMobEffect;
import com.binaris.wizardry.content.entity.construct.BubbleConstruct;
import com.binaris.wizardry.content.item.LightningHammerItem;
import com.binaris.wizardry.content.item.RandomSpellBookItem;
import com.binaris.wizardry.content.item.WandUpgradeItem;
import com.binaris.wizardry.content.item.armor.WizardArmorItem;
import com.binaris.wizardry.content.spell.fire.Disintegration;
import com.binaris.wizardry.content.spell.ice.FreezingWeapon;
import com.binaris.wizardry.content.spell.lightning.Charge;
import com.binaris.wizardry.content.spell.lightning.Paralysis;
import com.binaris.wizardry.content.spell.necromancy.CurseOfSoulbinding;
import com.binaris.wizardry.content.spell.sorcery.ArcaneLockSpell;
import com.binaris.wizardry.content.spell.sorcery.ImbueWeapon;
import com.binaris.wizardry.core.AllyDesignation;
import com.binaris.wizardry.core.ArtifactUtils;
import com.binaris.wizardry.core.DataEvents;
import com.binaris.wizardry.core.config.ConfigManager;
import com.binaris.wizardry.core.event.WizardryEventBus;
import com.binaris.wizardry.core.integrations.ArtifactChannel;
import com.binaris.wizardry.setup.registries.EBAdvancementTriggers;
import com.binaris.wizardry.setup.registries.EBItems;
import com.binaris.wizardry.setup.registries.Spells;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.storage.LevelResource;

import java.util.Optional;

/// Simple class to save all the event helper methods
/// This is internal use, you're not supposed to use this for any reason
public final class EBEventHelper {
    private EBEventHelper() {
    }

    public static void register() {
        WizardryEventBus bus = WizardryEventBus.getInstance();
        onLivingHurtEvent(bus);
        onPlayerAttackEvent(bus);
        onLivingTickEvent(bus);
        onSpellPreCast(bus);
        onSpellPostCast(bus);
        onServerLevelLoad(bus);
        onSpellTickCast(bus);
        onPlayerJoin(bus);
        onLivingDeathEvent(bus);
        onItemTossEvent(bus);
        onEntityJoinLevel(bus);
        onSpellDiscovery(bus);
        onPlayerInteractEntity(bus);
        onItemPlaceInContainer(bus);
        onPlayerUseBlock(bus);
        onPlayerBreakBlock(bus);
        onServerLoad(bus);
        onItemPickup(bus);
        onPlayerItemPickup(bus);
    }

    private static void onLivingHurtEvent(WizardryEventBus bus) {
        bus.register(EBLivingHurtEvent.class, Charge::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, CurseOfSoulbinding::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, BubbleConstruct::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, ArtifactItem::onHurtEntity);
        bus.register(EBLivingHurtEvent.class, ArtifactItem::onPlayerHurt);
        bus.register(EBLivingHurtEvent.class, MagicMobEffect.EventCaller::callHurtEntityEvent);
        bus.register(EBLivingHurtEvent.class, MagicMobEffect.EventCaller::callUserHurtEvent);
        bus.register(EBLivingHurtEvent.class, AllyDesignation::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, WandUpgradeItem::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, FreezingWeapon::onLivingHurt);
        bus.register(EBLivingHurtEvent.class, Paralysis::onLivingHurt);
    }

    private static void onPlayerAttackEvent(WizardryEventBus bus) {
        bus.register(EBPlayerAttackEvent.class, LightningHammerItem::onPlayerAttack);
    }

    private static void onLivingTickEvent(WizardryEventBus bus) {
        bus.register(EBLivingTick.class, MagicMobEffect::onParticleTick);
        bus.register(EBLivingTick.class, MagicMobEffect.EventCaller::callTickEvent);
        bus.register(EBLivingTick.class, ArtifactItem::onTick);
        bus.register(EBLivingTick.class, DataEvents::onMinionTick);
        bus.register(EBLivingTick.class, DataEvents::onPlayerTick);
        bus.register(EBLivingTick.class, ContainmentEffect::onLivingUpdateEvent);
        bus.register(EBLivingTick.class, DisintegrationMobEffect::onLivingTick);
    }

    private static void onSpellDiscovery(WizardryEventBus bus) {
        bus.register(DiscoverSpellEvent.class, (event -> {
            if (!event.getPlayer().level().isClientSide)
                EBAdvancementTriggers.DISCOVER_SPELL.trigger((ServerPlayer) event.getPlayer(), event.getSpell(), event.getSource());
        }));
    }

    private static void onPlayerJoin(WizardryEventBus bus) {
        bus.register(EBPlayerJoinServerEvent.class, (event -> SpellGlyphData.get((ServerLevel) event.getPlayer().level()).sync((ServerPlayer) event.getPlayer())));
        bus.register(EBPlayerJoinServerEvent.class, (SpellProperties::onPlayerJoin));
        bus.register(EBPlayerJoinServerEvent.class, ConfigManager::onPlayerJoin);
    }

    private static void onServerLevelLoad(WizardryEventBus bus) {
        bus.register(EBServerLevelLoadEvent.class, SpellGlyphData::onServerLevelLoad);
        bus.register(EBServerLevelLoadEvent.class, (e) -> {
            ConfigManager.loadServerConfigs(e.getLevel().getServer().getWorldPath(LevelResource.ROOT));
        });
    }

    private static void onServerLoad(WizardryEventBus bus) {

    }

    private static void onEntityJoinLevel(WizardryEventBus bus) {
        bus.register(EBEntityJoinLevelEvent.class, DataEvents::onMinionJoinLevel);
        bus.register(EBEntityJoinLevelEvent.class, ImbueWeapon::onProjectileJoinLevel);
    }

    private static void onItemTossEvent(WizardryEventBus bus) {
        bus.register(EBItemTossEvent.class, DataEvents::onConjureToss);
    }

    private static void onLivingDeathEvent(WizardryEventBus bus) {
        bus.register(EBLivingDeathEvent.class, ArtifactItem::onKillEntity);
        bus.register(EBLivingDeathEvent.class, MagicMobEffect.EventCaller::callKillEntity);
        bus.register(EBLivingDeathEvent.class, DataEvents::onConjureEntityDeath);
        bus.register(EBLivingDeathEvent.class, WandUpgradeItem::onPlayerKillMob);
        bus.register(EBLivingDeathEvent.class, Disintegration::onLivingDeath);
    }

    private static void onItemPlaceInContainer(WizardryEventBus bus) {
        bus.register(EBItemPlaceInContainerEvent.class, DataEvents::onConjureItemPlaceInContainer);
    }

    private static void onSpellPreCast(WizardryEventBus bus) {
        bus.register(SpellCastEvent.Pre.class, WizardArmorItem::onSpellPreCast);
        bus.register(SpellCastEvent.Pre.class, Forfeit::onSpellCastPreEvent);
        bus.register(SpellCastEvent.Pre.class, ArtifactItem::onSpellPreCast);
        bus.register(SpellCastEvent.Pre.class, EBEventHelper::castContextCheck);
        bus.register(SpellCastEvent.Pre.class, WizardryAttributeModifier::onPreCast);
        bus.register(SpellCastEvent.Pre.class, MagicMobEffect.EventCaller::callSpellPreCast);
    }

    private static void onSpellPostCast(WizardryEventBus bus) {
        bus.register(SpellCastEvent.Post.class, Forfeit::onSpellCastPostEvent);
        bus.register(SpellCastEvent.Post.class, ArtifactItem::onSpellPostCast);
        bus.register(SpellCastEvent.Post.class, MagicMobEffect.EventCaller::callSpellPostCast);
    }

    private static void onSpellTickCast(WizardryEventBus bus) {
    }

    private static void onPlayerInteractEntity(WizardryEventBus bus) {
        bus.register(EBPlayerInteractEntityEvent.class, DataEvents::onPlayerInteractMinion);
    }

    private static void onPlayerUseBlock(WizardryEventBus bus) {
        bus.register(EBPlayerUseBlockEvent.class, ArcaneLockSpell::onPlayerUseBlock);
    }

    private static void onPlayerBreakBlock(WizardryEventBus bus) {
        bus.register(EBPlayerBreakBlockEvent.class, ArcaneLockSpell::onPlayerBreakBlock);
    }

    private static void onItemPickup(WizardryEventBus bus) {
        bus.register(EBItemPickupEvent.class, RandomSpellBookItem::onPickup);
    }


    private static void onPlayerItemPickup(WizardryEventBus bus) {
        bus.register(EBPlayerItemPickupEvent.class, (e) -> {
            if (ArtifactChannel.isEquipped(e.getEntity(), EBItems.CHARM_AUTO_SMELT.get())) {
                Container dummyInv = new SimpleContainer(1);
                dummyInv.setItem(0, e.getItemEntity().getItem());
                Optional<SmeltingRecipe> optionalSmeltingRecipe = e.getEntity().level().getRecipeManager().getRecipeFor(RecipeType.SMELTING, dummyInv, e.getEntity().level());
                if (optionalSmeltingRecipe.isPresent()) ArtifactUtils.findMatchingWandAndCast(e.getEntity(), Spells.POCKET_FURNACE);
            }
        });
    }

    private static void castContextCheck(SpellCastEvent.Pre event) {
        if (event.getSource() instanceof SpellCastEvent.Sources legalSource) {
            boolean enabled = switch (legalSource) {
                case WAND -> event.getSpell().isEnabled(SpellContexts.WANDS);
                case SCROLL -> event.getSpell().isEnabled(SpellContexts.SCROLL);
                case COMMAND -> event.getSpell().isEnabled(SpellContexts.COMMANDS);
                case NPC -> event.getSpell().isEnabled(SpellContexts.NPCS);
                case DISPENSER -> event.getSpell().isEnabled(SpellContexts.DISPENSERS);
                default -> true;
            };

            // If a spell is disabled in the config, it will not work.
            if (!enabled) {
                if (event.getCaster() != null && !event.getCaster().level().isClientSide)
                    event.getCaster().sendSystemMessage(Component.translatable("spell.disabled", event.getSpell().getDescriptionFormatted()));
                event.setCanceled(true);
            }
        }
    }
}
