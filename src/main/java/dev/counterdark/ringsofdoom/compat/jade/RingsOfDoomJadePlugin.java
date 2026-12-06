package dev.counterdark.ringsofdoom.compat.jade;

import dev.counterdark.ringsofdoom.RingsOfDoom;
import dev.counterdark.ringsofdoom.difficulty.MobData;
import dev.counterdark.ringsofdoom.difficulty.MobLevels;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade integration (optional): adds "Lv N" to the tooltip of scaled mobs.
 * Jade finds this class through the @WailaPlugin annotation; without Jade installed it is never loaded.
 * Reads the synced {@code ringsofdoom:mob_data} attachment on the client, so no server round-trip is needed.
 */
@WailaPlugin(RingsOfDoom.MODID)
public class RingsOfDoomJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(MobLevelProvider.INSTANCE, Mob.class);
    }

    /** An enum with one value is the usual Java singleton (like a C# static instance). */
    private enum MobLevelProvider implements IEntityComponentProvider {
        INSTANCE;

        private static final Identifier UID = Identifier.fromNamespaceAndPath(RingsOfDoom.MODID, "mob_level");

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof Mob mob) {
                MobData data = MobLevels.get(mob);
                if (data != null) tooltip.add(Component.translatable("ringsofdoom.jade.level", data.level()));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
