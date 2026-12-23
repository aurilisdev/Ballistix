package ballistix.common.command;

import com.mojang.brigadier.CommandDispatcher;

import ballistix.Ballistix;
import ballistix.api.missile.MissileManager;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class CommandClearSAMs {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

	dispatcher.register(
		Commands.literal(Ballistix.ID).requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
			.then(Commands.literal("wipeallsams").executes(source -> {

			    MissileManager.wipeAllSAMs();
			    source.getSource().sendSuccess(() -> Component.literal("wiped"), true);
			    return 1;
			})));

    }

}
