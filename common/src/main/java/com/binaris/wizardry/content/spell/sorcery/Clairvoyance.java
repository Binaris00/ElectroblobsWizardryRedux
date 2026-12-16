package com.binaris.wizardry.content.spell.sorcery;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.data.IStoredSpellVar;
import com.binaris.wizardry.api.content.data.SpellManagerData;
import com.binaris.wizardry.api.content.data.StoredSpellVar;
import com.binaris.wizardry.api.content.data.VarPersistence;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.PlayerCastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.core.platform.Services;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Clairvoyance extends Spell {
    public static final int PARTICLE_MOVEMENT_INTERVAL = 45;
    public static final int PATH_PARTICLE_SPACING = 4;
    public static final int FAILURE_ORB_LIFETIME = 48;
    public static final int SET_ORB_LIFETIME = 100;
    public static final double MAX_GUIDANCE_DISTANCE = 30000.0D;
    private static final double MIN_GUIDE_PROGRESS = 1.0D;
    private static final int PATH_ACCURACY = 1;

    public static final IStoredSpellVar<BlockPos> LOCATION_KEY = StoredSpellVar.ofBlockPos("clairvoyancePos", VarPersistence.ALWAYS).setSynced();
    public static final IStoredSpellVar<String> DIMENSION_KEY = StoredSpellVar.ofString("clairvoyanceDimension", VarPersistence.ALWAYS).setSynced();

    private enum ResolutionType {FULL, GUIDE, INVALID}

    private record Resolution(ResolutionType type, @Nullable Path path, @Nullable BlockPos target) {
    }

    public Clairvoyance() {
        Services.OBJECT_DATA.spellStoredVariables(LOCATION_KEY, DIMENSION_KEY);
    }

    @Override
    public boolean requiresPacket() {
        return false;
    }

    @Override
    public boolean cast(PlayerCastContext ctx) {
        Player caster = ctx.caster();
        Level world = ctx.world();

        if (caster.isShiftKeyDown()) {
            if (!(caster.pick(8, 1, false) instanceof BlockHitResult blockHit)) return false;

            BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
            SpellManagerData data = Services.OBJECT_DATA.getSpellManagerData(caster);
            data.setVariable(LOCATION_KEY, pos);
            data.setVariable(DIMENSION_KEY, world.dimension().location().toString());

            if (!world.isClientSide) {
                data.sync();
            } else {
                // Show where the new location was remembered, replacing the old hotbar confirmation message.
                spawnGreenOrbs(world, Vec3.atCenterOf(pos), SET_ORB_LIFETIME);
            }
            return true;
        }

        Resolution resolution = resolve(ctx);

        int lifetime = Math.max(1, (int) (property(DefaultProperties.DURATION) * ctx.modifiers().getFactor(SpellModifiers.DURATION)));

        if (world.isClientSide) {
            switch (resolution.type()) {
                case FULL -> {
                    spawnPathParticles(world, resolution.path(), lifetime);
                    if (resolution.target() != null) spawnGreenOrbs(world, Vec3.atCenterOf(resolution.target()), lifetime);
                }
                case GUIDE -> {
                    spawnPathParticles(world, resolution.path(), lifetime);
                    Node end = resolution.path() == null ? null : resolution.path().getEndNode();
                    if (end != null) spawnGreenOrbs(world, new Vec3(end.x + 0.5, end.y + 0.5, end.z + 0.5), lifetime);
                }
                case INVALID -> spawnFailureOrbs(world, caster);
            }
        } else {
            this.playSound(world, caster, ctx.castingTicks(), -1);
        }

        return true;
    }

    private Resolution resolve(PlayerCastContext ctx) {
        Player caster = ctx.caster();
        Level world = ctx.world();
        float range = Math.max(1.0F, ctx.modifiers().get(SpellModifiers.RANGE, property(DefaultProperties.RANGE)));

        SpellManagerData data = Services.OBJECT_DATA.getSpellManagerData(caster);
        BlockPos target = data.getVariable(LOCATION_KEY);
        String rememberedDimension = data.getVariable(DIMENSION_KEY);
        String currentDimension = world.dimension().location().toString();

        if (target == null || rememberedDimension == null) return new Resolution(ResolutionType.INVALID, null, null);
        if (!rememberedDimension.equals(currentDimension)) return new Resolution(ResolutionType.INVALID, null, target);

        Vec3 targetCenter = Vec3.atCenterOf(target);
        double distance = caster.position().distanceTo(targetCenter);
        if (distance > MAX_GUIDANCE_DISTANCE) return new Resolution(ResolutionType.INVALID, null, target);

        Path path = findPath(world, caster, target, range);
        if (path == null) return new Resolution(ResolutionType.INVALID, null, target);

        if (path.canReach()) return new Resolution(ResolutionType.FULL, path, target);

        // Not reached: accept the partial path if it actually moves towards the remembered location.
        Node end = path.getEndNode();
        if (end != null && path.getNodeCount() >= 2) {
            double endDistance = targetCenter.distanceTo(new Vec3(end.x + 0.5, end.y + 0.5, end.z + 0.5));
            if (distance - endDistance >= MIN_GUIDE_PROGRESS) {
                return new Resolution(ResolutionType.GUIDE, path, target);
            }
        }

        return new Resolution(ResolutionType.INVALID, null, target);
    }

    /// Finds a walkable path from the caster toward the remembered location. If the target is out of range or
    /// unreachable, the vanilla pathfinder still returns the closest reachable path it found.
    private static @Nullable Path findPath(Level world, Player caster, BlockPos target, float range) {
        Zombie pathfinder = new Zombie(EntityType.ZOMBIE, world);
        AttributeInstance followRange = pathfinder.getAttribute(Attributes.FOLLOW_RANGE);
        if (followRange != null) {
            double baseFollowRange = Math.max(1.0D, followRange.getValue());
            pathfinder.getNavigation().setMaxVisitedNodesMultiplier((float) (range / baseFollowRange));
            followRange.setBaseValue(range);
        }

        pathfinder.setPos(caster.getX(), caster.getY(), caster.getZ());
        pathfinder.setOnGround(true);
        pathfinder.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
        pathfinder.setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
        pathfinder.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        pathfinder.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
        pathfinder.setPathfindingMalus(BlockPathTypes.DANGER_OTHER, 0.0F);
        pathfinder.setPathfindingMalus(BlockPathTypes.DAMAGE_OTHER, 0.0F);

        if (pathfinder.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
            navigation.setCanPassDoors(true);
        }

        return pathfinder.getNavigation().createPath(target, PATH_ACCURACY);
    }

    private static void spawnPathParticles(Level world, @Nullable Path path, int lifetime) {
        if (path == null || lifetime <= 0) return;
        int nodeCount = path.getNodeCount();
        if (nodeCount == 0) return;

        int spacing = PATH_PARTICLE_SPACING;
        for (int i = 0; i < nodeCount - 1; i += spacing) {
            Node point = path.getNode(i);
            Node next = path.getNode(Math.min(i + spacing, nodeCount - 1));

            ParticleBuilder.create(EBParticles.PATH)
                    .pos(point.x + 0.5, point.y + 0.5, point.z + 0.5)
                    .velocity((next.x - point.x) / (double) PARTICLE_MOVEMENT_INTERVAL,
                            (next.y - point.y) / (double) PARTICLE_MOVEMENT_INTERVAL,
                            (next.z - point.z) / (double) PARTICLE_MOVEMENT_INTERVAL)
                    .time(lifetime)
                    .color(0.0F, 1.0F, 0.3F)
                    .spawn(world);
        }
    }

    /// Spawns green orbs circling around the given position.
    private static void spawnGreenOrbs(Level world, Vec3 center, int lifetime) {
        for (int i = 0; i < 3; i++) {
            double radius = 0.55D + i * 0.2D;
            double speed = (i % 2 == 0 ? 1.0D : -1.0D) * (0.025D + i * 0.005D);
            ParticleBuilder.create(EBParticles.PATH)
                    .pos(center)
                    .spin(radius, speed)
                    .time(lifetime)
                    .scale(1.5F)
                    .color(0.0F, 1.0F, 0.3F)
                    .spawn(world);
        }
    }

    /// Spawns a handful of green orbs around the caster that turn red and vanish after two seconds.
    private static void spawnFailureOrbs(Level world, Player caster) {
        Vec3 center = new Vec3(caster.getX(), caster.getY() + caster.getBbHeight() * 0.5D, caster.getZ());
        for (int i = 0; i < 8; i++) {
            double radius = 0.7D + world.random.nextDouble() * 0.8D;
            double speed = (world.random.nextBoolean() ? 1.0D : -1.0D) * (0.02D + world.random.nextDouble() * 0.025D);
            double yOffset = (world.random.nextDouble() - 0.5D) * 0.8D;

            ParticleBuilder.create(EBParticles.PATH)
                    .pos(center.x, center.y + yOffset, center.z)
                    .spin(radius, speed)
                    .velocity(0.0D, 0.004D, 0.0D)
                    .time(FAILURE_ORB_LIFETIME)
                    .scale(1.6F)
                    .color(0.0F, 1.0F, 0.3F)
                    .fade(1.0F, 0.08F, 0.08F)
                    .spawn(world);
        }
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.APPRENTICE, Elements.SORCERY, SpellTypes.UTILITY, SpellAction.POINT_UP, 20, 10, 100)
                .add(DefaultProperties.RANGE, 256F)
                .add(DefaultProperties.DURATION, 1800)
                .build();
    }
}
