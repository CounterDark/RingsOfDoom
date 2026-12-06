package dev.counterdark.ringsofdoom.command;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.difficulty.MobData;
import dev.counterdark.ringsofdoom.difficulty.MobLevels;
import dev.counterdark.ringsofdoom.region.RegionKey;
import dev.counterdark.ringsofdoom.region.RegionProfile;
import dev.counterdark.ringsofdoom.ring.RingDimension;
import dev.counterdark.ringsofdoom.ring.RingMath;
import dev.counterdark.ringsofdoom.ring.RingParams;
import dev.counterdark.ringsofdoom.ring.Rings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /ringsofdoom ...} commands. Built with Brigadier, Mojang's command tree library:
 * {@code literal} = a fixed word, {@code executes} = the handler for that node.
 */
public final class RingsOfDoomCommand {
    private RingsOfDoomCommand() {}

    /** How far /ringsofdoom info looks for a mob under the crosshair. */
    private static final double LOOK_RANGE = 64;

    /** Game-bus listener, registered in the RingsOfDoom constructor. */
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ringsofdoom")
                .then(Commands.literal("info").executes(RingsOfDoomCommand::info)));
    }

    /** Ring, progress and D at the source position (DESIGN §3.3). Works for players and with /execute positioned. */
    private static int info(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();

        RingParams params = Rings.params(level);
        RingDimension dim = Rings.dimensionOf(level.dimension());
        RingMath.RingPosition ring = RingMath.locate(params, dim, pos.x, pos.z);
        double distance = RingMath.distance(pos.x, pos.z);
        double mult = Rings.dimensionMultiplier(level);

        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.header",
                blocks(pos.x), blocks(pos.z), level.dimension().identifier().toString()), false);

        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.ring",
                ring.ring(), params.lastRing(), percent(ring.fraction()), decimal(ring.progress())), false);

        Component next = ring.ring() < params.lastRing()
                ? Component.translatable("commands.ringsofdoom.info.next_ring", blocks(RingMath.ringStart(params, dim, ring.ring() + 1)))
                : Component.translatable("commands.ringsofdoom.info.last_ring");
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.distance", blocks(distance), next), false);

        source.sendSuccess(() -> mult == 1.0
                ? Component.translatable("commands.ringsofdoom.info.difficulty", decimal(ring.difficulty()))
                : Component.translatable("commands.ringsofdoom.info.difficulty_scaled",
                        decimal(ring.difficulty()), decimal(mult), decimal(ring.difficulty() * mult)), false);

        Holder<Biome> biome = level.getBiome(BlockPos.containing(pos));
        MobLevels.LevelInfo here = MobLevels.levelAt(level, biome, pos.x, pos.y, pos.z);
        RegionProfile region = here.region();
        RegionKey key = region.key();
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.region",
                region.name(), key.group().toString(), key.cellX(), key.cellZ()), false);
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.region_level",
                decimal(region.levelMult()), signed(region.offsetMin()), signed(region.offsetMax())), false);
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.region_elements",
                region.dominantElement() == null ? "-" : region.dominantElement().toString(),
                weights(region.elementWeights()), weights(region.archetypeWeights())), false);
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.level_here",
                here.minLevel(), here.maxLevel(), here.averageLevel(), here.tier().toComponent(), signed(here.tierBonus())), false);

        // The mob under the crosshair, if the command was run by an entity (a player).
        Entity viewer = source.getEntity();
        Mob target = viewer == null ? null : lookedAtMob(viewer, LOOK_RANGE);
        if (target != null) sendMobInfo(source, target);
        return ring.ring(); // command result, usable with /execute store
    }

    private static void sendMobInfo(CommandSourceStack source, Mob mob) {
        MobData data = MobLevels.get(mob);
        if (data == null) {
            source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.mob_unscaled", mob.getDisplayName()), false);
            return;
        }
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.mob",
                mob.getDisplayName(), data.level(), data.ring(), data.tier().toComponent()), false);
        source.sendSuccess(() -> Component.translatable("commands.ringsofdoom.info.mob_stats",
                decimal(mob.getHealth()), decimal(mob.getMaxHealth()), modifierPercent(mob, Attributes.MAX_HEALTH, MobLevels.HEALTH_MODIFIER),
                decimal(attributeValue(mob, Attributes.ATTACK_DAMAGE)), modifierPercent(mob, Attributes.ATTACK_DAMAGE, MobLevels.DAMAGE_MODIFIER)), false);
    }

    /** First mob along the viewer's line of sight, stopping at blocks. */
    private static Mob lookedAtMob(Entity viewer, double range) {
        Vec3 eye = viewer.getEyePosition();
        Vec3 look = viewer.getViewVector(1f);
        Vec3 end = eye.add(look.scale(range));
        // Stop the ray at the first solid block, so we don't pick mobs behind walls.
        HitResult blockHit = viewer.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        end = blockHit.getLocation();
        AABB searchBox = viewer.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, eye, end, searchBox,
                e -> e instanceof Mob && !e.isSpectator(), eye.distanceToSqr(end));
        return hit != null && hit.getEntity() instanceof Mob mob ? mob : null;
    }

    private static double attributeValue(Mob mob, Holder<Attribute> attribute) {
        AttributeInstance instance = mob.getAttribute(attribute);
        return instance == null ? 0 : instance.getValue();
    }

    /** Our level modifier as "+80%", or "-" if the mob doesn't have it. */
    private static String modifierPercent(Mob mob, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = mob.getAttribute(attribute);
        AttributeModifier modifier = instance == null ? null : instance.getModifier(id);
        return modifier == null ? "-" : "+" + percent(modifier.amount());
    }

    /** "fire 45%, cold 20%, ..." as shares of the total, heaviest first. Our own namespace is left out. */
    private static String weights(Map<Identifier, Double> weights) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) return "-";
        return weights.entrySet().stream()
                .sorted(Map.Entry.<Identifier, Double>comparingByValue().reversed())
                .map(e -> (e.getKey().getNamespace().equals(RingsOfDoom.MODID) ? e.getKey().getPath() : e.getKey().toString())
                        + " " + percent(e.getValue() / total) + "%")
                .collect(Collectors.joining(", "));
    }

    private static String signed(int value) {
        return value >= 0 ? "+" + value : Integer.toString(value);
    }

    // Locale.ROOT so numbers look the same on every server (like CultureInfo.InvariantCulture).
    private static String blocks(double value) {
        return String.format(Locale.ROOT, "%,.0f", value);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String percent(double fraction) {
        return String.format(Locale.ROOT, "%.0f", fraction * 100);
    }
}
