package dev.daniel.saddlefreehorses;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Comparator;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class CompassCommands {
	private static final String NAME_ARGUMENT = "name";
	private static final SuggestionProvider<CommandSourceStack> LOCATION_SUGGESTIONS = (context, builder) -> {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			return builder.buildFuture();
		}

		return SharedSuggestionProvider.suggest(CompassLocationStore.get(player.level().getServer()).getLocations(player).keySet(), builder);
	};

	private CompassCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("compass")
			.requires(source -> source.getPlayer() != null)
			.then(Commands.literal("save")
				.then(Commands.literal("here")
					.then(Commands.argument(NAME_ARGUMENT, StringArgumentType.word())
						.executes(context -> saveHere(context, StringArgumentType.getString(context, NAME_ARGUMENT)))))
				.then(Commands.argument("pos", BlockPosArgument.blockPos())
					.then(Commands.argument(NAME_ARGUMENT, StringArgumentType.word())
						.executes(context -> savePos(
							context,
							BlockPosArgument.getBlockPos(context, "pos"),
							StringArgumentType.getString(context, NAME_ARGUMENT))))))
			.then(Commands.literal("point")
				.then(Commands.argument(NAME_ARGUMENT, StringArgumentType.word())
					.suggests(LOCATION_SUGGESTIONS)
					.executes(context -> point(context, StringArgumentType.getString(context, NAME_ARGUMENT)))))
			.then(Commands.literal("delete")
				.then(Commands.argument(NAME_ARGUMENT, StringArgumentType.word())
					.suggests(LOCATION_SUGGESTIONS)
					.executes(context -> delete(context, StringArgumentType.getString(context, NAME_ARGUMENT)))))
			.then(Commands.literal("list")
				.executes(CompassCommands::list)));
	}

	private static int saveHere(CommandContext<CommandSourceStack> context, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		return save(context, player.blockPosition(), name);
	}

	private static int savePos(CommandContext<CommandSourceStack> context, BlockPos pos, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		return save(context, pos, name);
	}

	private static int save(CommandContext<CommandSourceStack> context, BlockPos pos, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String normalizedName = CompassLocationStore.normalizeName(name);
		GlobalPos globalPos = GlobalPos.of(player.level().dimension(), pos);
		CompassLocationStore.get(player.level().getServer()).saveLocation(player, normalizedName, globalPos);
		context.getSource().sendSuccess(() -> Component.literal("Saved compass location '" + normalizedName + "' at " + format(globalPos) + "."), false);
		return 1;
	}

	private static int point(CommandContext<CommandSourceStack> context, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String normalizedName = CompassLocationStore.normalizeName(name);
		CompassLocationStore store = CompassLocationStore.get(player.level().getServer());
		if (!store.setActiveLocation(player, normalizedName)) {
			context.getSource().sendFailure(Component.literal("No saved compass location named '" + normalizedName + "'."));
			return 0;
		}

		context.getSource().sendSuccess(() -> Component.literal("Compasses will now point to '" + normalizedName + "'."), false);
		return 1;
	}

	private static int delete(CommandContext<CommandSourceStack> context, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		String normalizedName = CompassLocationStore.normalizeName(name);
		if (!CompassLocationStore.get(player.level().getServer()).deleteLocation(player, normalizedName)) {
			context.getSource().sendFailure(Component.literal("No saved compass location named '" + normalizedName + "'."));
			return 0;
		}

		context.getSource().sendSuccess(() -> Component.literal("Deleted compass location '" + normalizedName + "'."), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		CompassLocationStore store = CompassLocationStore.get(player.level().getServer());
		Map<String, GlobalPos> locations = store.getLocations(player);
		if (locations.isEmpty()) {
			context.getSource().sendSuccess(() -> Component.literal("You have no saved compass locations."), false);
			return 0;
		}

		String activeName = store.getActiveName(player).orElse("");
		String list = locations.entrySet().stream()
			.sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
			.map(entry -> entry.getKey() + (entry.getKey().equals(activeName) ? " *" : "") + " (" + format(entry.getValue()) + ")")
			.reduce((left, right) -> left + ", " + right)
			.orElse("");
		context.getSource().sendSuccess(() -> Component.literal("Saved compass locations: " + list), false);
		return locations.size();
	}

	private static String format(GlobalPos pos) {
		BlockPos blockPos = pos.pos();
		return blockPos.getX() + " " + blockPos.getY() + " " + blockPos.getZ() + " in " + pos.dimension().location();
	}
}
