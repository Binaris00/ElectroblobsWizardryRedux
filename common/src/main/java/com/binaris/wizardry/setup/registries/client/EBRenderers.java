package com.binaris.wizardry.setup.registries.client;

import com.binaris.wizardry.WizardryMainMod;
import com.binaris.wizardry.api.content.DeferredObject;
import com.binaris.wizardry.client.model.BoulderModel;
import com.binaris.wizardry.client.model.HammerModel;
import com.binaris.wizardry.client.model.IceGiantModel;
import com.binaris.wizardry.client.model.RemnantModel;
import com.binaris.wizardry.client.model.WizardModel;
import com.binaris.wizardry.client.model.armor.RobeArmorModel;
import com.binaris.wizardry.client.model.armor.WizardArmorModel;
import com.binaris.wizardry.client.renderer.entity.*;
import com.binaris.wizardry.content.entity.projectile.*;
import com.binaris.wizardry.setup.registries.EBEntities;
import com.google.common.collect.Maps;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.BlazeRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Blaze;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public final class EBRenderers {
    private static final Map<DeferredObject<EntityType<? extends Entity>>, EntityRendererProvider<?>> providers = Maps.newHashMap();

    private EBRenderers() {
    }

    public static void createEntityLayers(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> consumer) {
        consumer.accept(WizardArmorModel.LAYER_LOCATION, WizardArmorModel::createBodyLayer);
        consumer.accept(RobeArmorModel.LAYER_LOCATION, RobeArmorModel::createBodyLayer);
        consumer.accept(RemnantModel.LAYER_LOCATION, RemnantModel::createBodyLayer);
        consumer.accept(WizardModel.LAYER_LOCATION, WizardModel::createBodyLayer);
        consumer.accept(IceGiantModel.LAYER_LOCATION, IceGiantModel::createBodyLayer);
        consumer.accept(BoulderModel.LAYER_LOCATION, BoulderModel::createBodyLayer);
        consumer.accept(HammerModel.LAYER_LOCATION, HammerModel::createBodyLayer);
    }

    public static void registerRenderers() {
        registerEntityRender(EBEntities.METEOR, MeteorRenderer::new);
        registerEntityRender(EBEntities.ARROW_RAIN, BlankRenderer::new);
        registerEntityRender(EBEntities.CELESTIAL_SMITE, CelestialSmiteRenderer::new);
        registerEntityRender(EBEntities.FIRE_BOMB, ThrownItemRenderer::new);
        registerEntityRender(EBEntities.FIRE_BOMB, ThrownItemRenderer::new);
        registerEntityRender(EBEntities.SPARK_BOMB, ThrownItemRenderer::new);
        registerEntityRender(EBEntities.POISON_BOMB, ThrownItemRenderer::new);
        registerEntityRender(EBEntities.SMOKE_BOMB, ThrownItemRenderer::new);
        registerEntityRender(EBEntities.THUNDERBOLT, BlankRenderer::new);
        registerEntityRender(EBEntities.MAGIC_MISSILE, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/magic_missile.png"))));
        registerEntityRender(EBEntities.EMBER, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/ember.png"), true, 0.35f)));
        registerEntityRender(EBEntities.DART, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/dart.png"))));
        registerEntityRender(EBEntities.ICE_SHARD, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/ice_shard.png"))));
        registerEntityRender(EBEntities.LIGHTNING_ARROW, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/lightning_arrow.png"))));
        registerEntityRender(EBEntities.ICE_LANCE, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/ice_lance.png"))));
        registerEntityRender(EBEntities.FORCE_ARROW, ForceArrowRenderer::new);
        registerEntityRender(EBEntities.CONJURED_ARROW, ConjureArrowRenderer::new);
        registerEntityRender(EBEntities.FLAME_CATCHER_ARROW, (ctx -> new MagicArrowRenderer<>(ctx, WizardryMainMod.location("textures/entity/flamecatcher_arrow.png"))));
        registerEntityRender(EBEntities.BLIZZARD, BlankRenderer::new);
        registerEntityRender(EBEntities.ICE_SPICKES, IceSpikeRenderer::new);
        registerEntityRender(EBEntities.TORNADO, BlankRenderer::new);
        registerEntityRender(EBEntities.EARTHQUAKE, EarthquakeRenderer::new);
        registerEntityRender(EBEntities.BUBBLE, BubbleRenderer::new);
        registerEntityRender(EBEntities.HAILSTORM, BlankRenderer::new);
        registerEntityRender(EBEntities.DECAY, DecayRenderer::new);
        registerEntityRender(EBEntities.REMNANT, RemnantRenderer::new);
        registerEntityRender(EBEntities.MAGIC_LIGHT, MagicLightRenderer::new);
        registerEntityRender(EBEntities.WIZARD, WizardRenderer::new);
        registerEntityRender(EBEntities.EVIL_WIZARD, EvilWizardRenderer::new);
        registerEntityRender(EBEntities.ICE_GIANT, IceGiantRenderer::new);

        registerEntityRender(EBEntities.FIRE_BOLT, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/firebolt.png"))));
        registerEntityRender(EBEntities.SPARK, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/spark.png"))));
        registerEntityRender(EBEntities.ICE_CHARGE, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/ice_charge.png"))));
        registerEntityRender(EBEntities.MAGIC_FIREBALL, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/magic_fireball.png"))));
        registerEntityRender(EBEntities.ICE_BALL, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/iceball.png"))));
        registerEntityRender(EBEntities.DARKNESS_ORB, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/darkness_orb.png"), true)));
        registerEntityRender(EBEntities.FORCE_ORB, (ctx -> new MagicProjectileRenderer<>(ctx, WizardryMainMod.location("textures/entity/force_orb.png"), true)));
        registerEntityRender(EBEntities.RING_OF_FIRE, (ctx -> new FireRingRenderer(ctx, WizardryMainMod.location("textures/entity/ring_of_fire.png"))));

        registerEntityRender(EBEntities.FIRE_SIGIL, (ctx ->
                new SigilRenderer(ctx, WizardryMainMod.location("textures/entity/fire_sigil.png"), 0, true)));
        registerEntityRender(EBEntities.FROST_SIGIL, (ctx ->
                new SigilRenderer(ctx, WizardryMainMod.location("textures/entity/frost_sigil.png"), 0, true)));
        registerEntityRender(EBEntities.LIGHTNING_SIGIL, (ctx ->
                new SigilRenderer(ctx, WizardryMainMod.location("textures/entity/lightning_sigil.png"), 0, true)));
        registerEntityRender(EBEntities.HEAL_AURA, (ctx ->
                new SigilRenderer(ctx, WizardryMainMod.location("textures/entity/healing_aura.png"), 0.3F, true)));
        registerEntityRender(EBEntities.COMBUSTION_RUNE, (ctx) ->
                new SigilRenderer(ctx, WizardryMainMod.location("textures/entity/combustion_rune.png"), 0, true));
        registerEntityRender(EBEntities.MAGIC_SLIME, SlimeRenderer::new);

        registerEntityRender(EBEntities.LIGHTNING_WRAITH, (ctx -> new BlazeRenderer(ctx) {
            @Override
            public @NotNull ResourceLocation getTextureLocation(@NotNull Blaze entity) {
                return WizardryMainMod.location("textures/entity/lightning_wraith.png");
            }
        }));

        registerEntityRender(EBEntities.ICE_WRAITH, (ctx -> new BlazeRenderer(ctx) {
            @Override
            public @NotNull ResourceLocation getTextureLocation(@NotNull Blaze entity) {
                return WizardryMainMod.location("textures/entity/ice_wraith.png");
            }
        }));


        registerEntityRender(EBEntities.SHADOW_WRAITH, BlankRenderer::new);
        registerEntityRender(EBEntities.STORM_ELEMENTAL, BlankRenderer::new);
        registerEntityRender(EBEntities.BOULDER, BoulderRenderer::new);
        registerEntityRender(EBEntities.ZOMBIE_SPAWNER, ZombieSpawnerRenderer::new);
        registerEntityRender(EBEntities.LIGHTNING_HAMMER, HammerRenderer::new);

    }

    public static Map<DeferredObject<EntityType<? extends Entity>>, EntityRendererProvider<?>> getRenderers() {
        return providers;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity> void registerEntityRender(DeferredObject<EntityType<T>> entityType, EntityRendererProvider provider) {
        providers.put((DeferredObject<EntityType<? extends Entity>>) (Object) entityType, provider);
    }
}
