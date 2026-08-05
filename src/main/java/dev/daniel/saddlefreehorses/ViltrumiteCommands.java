package dev.daniel.saddlefreehorses;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ViltrumiteCommands {
	private static final String TARGET_ARGUMENT = "player";

	private ViltrumiteCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("viltrumite")
			.requires(source -> source.hasPermission(2))
			.executes(ViltrumiteCommands::reportSelf)
			.then(Commands.literal("on")
				.executes(context -> setSelf(context, true)))
			.then(Commands.literal("off")
				.executes(context -> setSelf(context, false)))
			.then(Commands.literal("destroy")
				.executes(ViltrumiteCommands::reportDestroySelf)
				.then(Commands.literal("on")
					.executes(context -> setDestroySelf(context, true)))
				.then(Commands.literal("off")
					.executes(context -> setDestroySelf(context, false))))
			.then(Commands.argument(TARGET_ARGUMENT, EntityArgument.players())
				.then(Commands.literal("on")
					.executes(context -> setTargets(context, true)))
				.then(Commands.literal("off")
					.executes(context -> setTargets(context, false)))));

		dispatcher.register(Commands.literal("destroy")
			.requires(source -> source.hasPermission(2))
			.executes(ViltrumiteCommands::reportDestroySelf)
			.then(Commands.literal("on")
				.executes(context -> setDestroySelf(context, true)))
			.then(Commands.literal("off")
				.executes(context -> setDestroySelf(context, false))));
	}

	private static int reportSelf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		boolean active = ViltrumiteMode.isActive(player);
		context.getSource().sendSuccess(
			() -> Component.literal("Viltrumite Mode is " + (active ? "active" : "inactive") + "."),
			false
		);
		return active ? 1 : 0;
	}

	private static int setSelf(CommandContext<CommandSourceStack> context, boolean active) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ViltrumiteMode.setActive(player, active);
		context.getSource().sendSuccess(
			() -> Component.literal("Viltrumite Mode " + (active ? "enabled" : "disabled") + "."),
			true
		);
		return 1;
	}

	private static int setTargets(CommandContext<CommandSourceStack> context, boolean active) throws CommandSyntaxException {
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, TARGET_ARGUMENT);
		for (ServerPlayer target : targets) {
			ViltrumiteMode.setActive(target, active);
		}

		context.getSource().sendSuccess(
			() -> Component.literal("Viltrumite Mode " + (active ? "enabled" : "disabled") + " for " + targets.size() + " player(s)."),
			true
		);
		return targets.size();
	}

	private static int reportDestroySelf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		boolean enabled = ViltrumiteMode.isWallDestructionEnabled(player);
		context.getSource().sendSuccess(
			() -> Component.literal("Viltrumite wall destruction is " + (enabled ? "enabled" : "disabled") + "."),
			false
		);
		return enabled ? 1 : 0;
	}

	private static int setDestroySelf(CommandContext<CommandSourceStack> context, boolean enabled) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ViltrumiteMode.setWallDestructionEnabled(player, enabled);
		context.getSource().sendSuccess(
			() -> Component.literal("Viltrumite wall destruction " + (enabled ? "enabled" : "disabled") + "."),
			true
		);
		return 1;
	}
}
