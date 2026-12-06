package dev.counterdark.ringsofdoom.difficulty;

import org.jspecify.annotations.Nullable;

import dev.counterdark.ringsofdoom.Config;
import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.registry.ModAttachments;
import dev.counterdark.ringsofdoom.ring.RingMath;
import dev.counterdark.ringsofdoom.ring.Rings;
import dev.counterdark.ringsofdoom.tier.Tiers;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Gives monsters a level when they spawn and applies the v0.1 health/damage scaling (DESIGN §4.1, §4.2).
 * The level is computed once and stored in {@link ModAttachments#MOB_DATA}; there is no per-tick work.
 */
public final class MobLevels {
    private MobLevels() {}

    public static final Identifier HEALTH_MODIFIER = Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "level/health");
    public static final Identifier DAMAGE_MODIFIER = Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "level/damage");

    /** Everything that went into a level, so /ringsofdoom info can show the breakdown. */
    public record LevelInfo(int ring, double difficulty, double dimensionMultiplier, WorldTier tier, int tierBonus, int level) {}

    public static void register(IEventBus gameBus) {
        // HIGH: before Apotheosis (LOW), so its tier augments, elites and invaders build on our base stats.
        gameBus.addListener(EventPriority.HIGH, MobLevels::onFinalizeSpawn);
        // Fallback for mobs added without finalizeSpawn (Apotheosis invaders, some modded spawns).
        gameBus.addListener(EventPriority.HIGH, MobLevels::onEntityJoinLevel);
    }

    /** The level a monster spawning at this position would get right now. */
    public static LevelInfo levelAt(ServerLevel level, double x, double y, double z) {
        RingMath.RingPosition ring = Rings.locate(level, x, z);
        double dimMult = Rings.dimensionMultiplier(level);
        WorldTier tier = Tiers.nearestPlayerTier(level, x, y, z);
        int tierBonus = Tiers.levelBonus(tier);
        // regionMult 1.0 and regionOffset 0 until regions arrive in M3.
        int mobLevel = LevelMath.level(Config.LEVEL_FACTOR.getAsDouble(), dimMult, ring.difficulty(), 1.0, 0, tierBonus);
        return new LevelInfo(ring.ring(), ring.difficulty(), dimMult, tier, tierBonus, mobLevel);
    }

    /** The mob's stored level data, or null if Rings of Doom never scaled it. Works on both sides (synced). */
    public static @Nullable MobData get(Mob mob) {
        return mob.getExistingDataOrNull(ModAttachments.MOB_DATA);
    }

    /** DESIGN §6 scaling scope: MONSTER-category mobs. The ringsofdoom:no_scaling tag comes with M6. */
    public static boolean shouldScale(Mob mob) {
        return Config.SCALE_MOBS.getAsBoolean() && mob.getType().getCategory() == MobCategory.MONSTER;
    }

    private static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.isSpawnCancelled()) return;
        // getLevel() is a WorldGenRegion during chunk generation; getLevel().getLevel() is always the real ServerLevel.
        scale(event.getEntity(), event.getLevel().getLevel(), event.getX(), event.getY(), event.getZ());
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof Mob mob) {
            scale(mob, level, mob.getX(), mob.getY(), mob.getZ());
        }
    }

    /** Computes the level and applies the modifiers once. Does nothing for mobs that already have mob_data. */
    private static void scale(Mob mob, ServerLevel level, double x, double y, double z) {
        if (get(mob) != null || !shouldScale(mob)) return;

        LevelInfo info = levelAt(level, x, y, z);
        mob.setData(ModAttachments.MOB_DATA, new MobData(info.level(), info.ring(), info.tier()));

        // Keep the health percentage (normally 100% at spawn, but an invader might already be hurt).
        float healthRatio = mob.getMaxHealth() > 0 ? mob.getHealth() / mob.getMaxHealth() : 1f;
        addBonus(mob, Attributes.MAX_HEALTH, HEALTH_MODIFIER, LevelMath.levelBonus(info.level(), Config.HEALTH_PER_LEVEL.getAsDouble()));
        addBonus(mob, Attributes.ATTACK_DAMAGE, DAMAGE_MODIFIER, LevelMath.levelBonus(info.level(), Config.DAMAGE_PER_LEVEL.getAsDouble()));
        mob.setHealth(mob.getMaxHealth() * healthRatio);

        if (Config.DEBUG_LOGGING.getAsBoolean()) {
            RingsOfDoom.LOGGER.info("Scaled {} at ({}, {}, {}): {}", mob.getType().getDescriptionId(),
                    (int) x, (int) y, (int) z, info);
        }
    }

    /** Permanent (saved) modifier: base × (1 + bonus). Skipped if the mob lacks the attribute (e.g. no attack damage). */
    private static void addBonus(Mob mob, Holder<Attribute> attribute, Identifier id, double bonus) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance == null || bonus == 0) return;
        instance.addOrReplacePermanentModifier(new AttributeModifier(id, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
