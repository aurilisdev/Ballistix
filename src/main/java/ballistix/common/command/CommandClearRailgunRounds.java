package ballistix.common.command;

import com.mojang.brigadier.CommandDispatcher;

import ballistix.Ballistix;
import ballistix.api.missile.MissileManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public class CommandClearRailgunRounds {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

	dispatcher.register(Commands.literal(Ballistix.ID).requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_OWNER))
		.then(Commands.literal("wipeallrailgunrounds").executes(source -> {

		    MissileManager.wipeAllRailgunRounds();
		    source.getSource().sendSuccess(() -> Component.literal("wiped"), true);
		    return 1;
		})));

    }

}
