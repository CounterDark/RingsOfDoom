package dev.counterdark.ringsofdoom.command;

import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import dev.counterdark.ringsofdoom.ring.RingDimension;
import dev.counterdark.ringsofdoom.ring.RingMath;
import dev.counterdark.ringsofdoom.ring.RingParams;
import dev.counterdark.ringsofdoom.ring.Rings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /ringsofdoom ...} commands. Built with Brigadier, Mojang's command tree library:
 * {@code literal} = a fixed word, {@code executes} = the handler for that node.
 */
public final class RingsOfDoomCommand {
    private RingsOfDoomCommand() {}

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
        return ring.ring(); // command result, usable with /execute store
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
