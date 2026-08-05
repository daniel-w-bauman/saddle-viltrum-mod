package dev.daniel.saddlefreehorses;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class MountSpeedCommands {
	private static final String MULTIPLIER_ARGUMENT = "multiplier";

	private MountSpeedCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("setspeed")
			.requires(source -> source.hasPermission(2))
			.executes(MountSpeedCommands::report)
			.then(Commands.argument(MULTIPLIER_ARGUMENT, FloatArgumentType.floatArg(MountSpeed.MIN_MULTIPLIER, MountSpeed.MAX_MULTIPLIER))
				.executes(context -> setSpeed(context, FloatArgumentType.getFloat(context, MULTIPLIER_ARGUMENT)))));
	}

	private static int report(CommandContext<CommandSourceStack> context) {
		float multiplier = MountSpeed.getMultiplier();
		context.getSource().sendSuccess(() -> Component.literal("Mount speed is " + format(multiplier) + "x."), false);
		return 1;
	}

	private static int setSpeed(CommandContext<CommandSourceStack> context, float multiplier) {
		MinecraftServer server = context.getSource().getServer();
		MountSpeedSync.broadcast(server, multiplier);

		float applied = MountSpeed.getMultiplier();
		context.getSource().sendSuccess(() -> Component.literal("Mount speed set to " + format(applied) + "x."), true);
		return 1;
	}

	private static String format(float multiplier) {
		return String.valueOf(Math.round(multiplier * 100.0F) / 100.0F);
	}
}
