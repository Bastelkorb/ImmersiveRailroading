package cam72cam.mod.text;

import cam72cam.mod.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import cam72cam.mod.entity.Player;
import net.minecraft.command.AbstractCommand;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandRegistry;

/** API not finalized use at your own risk */
public abstract class Command {
    private static final List<Command> commands = new ArrayList<>();

    private final net.minecraft.command.Command internal;

    protected Command() {
        this.internal = new AbstractCommand() {
            @Override
            public String getCommandName() {
                return Command.this.getPrefix();
            }

            @Override
            public String getUsageTranslationKey(CommandSource sender) {
                return Command.this.getUsage();
            }

            @Override
            public int getPermissionLevel() {
				return Command.this.getRequiredPermissionLevel();
            }

            @Override
            public boolean method_3278(MinecraftServer server, CommandSource sender) {
				if (getPermissionLevel() == PermissionLevel.NONE)
					return true;
				return sender.canUseCommand(getPermissionLevel(), getCommandName());
            }
            
            @Override
			public void method_3279(MinecraftServer server, CommandSource sender, String[] args) throws CommandException {
				Optional<Player> player = Optional.empty();
				if (sender instanceof PlayerEntity) {
					player = Optional.of(new Player((PlayerEntity) sender));
				}
				if (!Command.this.execute(m -> sender.sendMessage(m.internal), player, args)) {
                    throw new CommandException(getUsageTranslationKey(sender));
                }
            }
        };
    }

    public static void register(Command cmd) {
        commands.add(cmd);
    }

    public static void registration() {
        CommandRegistry ch = (CommandRegistry) Platform.currentServer().getCommandManager();
        for (Command command : commands) {
            ch.registerCommand(command.internal);
        }
    }

    public abstract String getPrefix();

    public abstract String getUsage();


	/**
	 * <pre>
	 * Returns <code>PermissionLevel.LEVEL4</code> by default.
	 * opRequired() returned 4 when true 2 when false.
	 * See {@link cam72cam.mod.text.Command.PermissionLevel PermissionLevel} for possible return values.
	 * </pre>
	 */
	public int getRequiredPermissionLevel() {
		return PermissionLevel.LEVEL4;
	}

	/** Executed only on server-side */
	public abstract boolean execute(Consumer<PlayerMessage> sender, Optional<Player> player, String[] args);

	public static class PermissionLevel {
		/** Everyone has this level */
		public static final int NONE = 0;
		/** OP-Level 1 */
		public static final int LEVEL1 = 1;
		/** OP-Level 2 */
		public static final int LEVEL2 = 2;
		/** OP-Level 3 */
		public static final int LEVEL3 = 3;
		/** OP-Level 4 */
		public static final int LEVEL4 = 4;
	}

}
