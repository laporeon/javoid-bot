package com.laporeon.javoid.listeners;

import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class CommandListener extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(CommandListener.class);
    public static final String HELP_COMMAND = "ajuda";
    private static final int FAILURE_MESSAGE_TIMEOUT = 15;
    private final List<BotCommand> botCommands;

    public CommandListener(List<BotCommand> botCommands) {
        this.botCommands = botCommands.stream()
                                      .sorted(Comparator.comparing(BotCommand::getName, String.CASE_INSENSITIVE_ORDER))
                                      .toList();
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (event.getUser().isBot() || !event.isFromGuild()) return;

        String commandName = event.getName();

        if (HELP_COMMAND.equals(commandName)) {
            event.reply(helpMessage()).queue();
            return;
        }

        botCommands.stream()
                   .filter(command -> command.getName().equalsIgnoreCase(commandName))
                   .findFirst()
                   .ifPresent(command -> execute(command, event));
    }

    private void execute(BotCommand command, SlashCommandInteractionEvent event) {
        try {
            command.execute(event);
        } catch (Exception e) {
            log.error("Slash command '{}' failed for user {}", command.getName(), event.getUser().getId(), e);
            String text = BundleManager.get("command.failure", FAILURE_MESSAGE_TIMEOUT);
            if (event.isAcknowledged()) {
                event.getHook().sendMessage(text).setEphemeral(true).queue();
            } else {
                event.reply(text).setEphemeral(true).queue();
            }
        }
    }

    private String helpMessage() {
        String descriptions = botCommands.stream()
                                         .map(cmd -> "`/" + cmd.getName() + "` — " + cmd.getCommandData().getDescription())
                                         .collect(Collectors.joining("\n"));

        return BundleManager.get("help.title") + "\n\n"
                + "`/" + HELP_COMMAND + "` — " + BundleManager.get("help.self") + "\n"
                + descriptions;
    }
}
