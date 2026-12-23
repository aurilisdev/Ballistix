package ballistix.common.command;

import com.mojang.brigadier.CommandDispatcher;

import ballistix.Ballistix;
import ballistix.api.missile.MissileManager;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class CommandClearMissiles {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

	dispatcher.register(
		Commands.literal(Ballistix.ID).requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
			.then(Commands.literal("wipeallmissiles").executes(source -> {

			    MissileManager.wipeAllMissiles();
			    source.getSource().sendSuccess(() -> Component.literal("wiped"), true);
			    return 1;
			})));

    }

}
