package com.laporeon.javoid.config;

import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.listeners.ColorRoleListener;
import com.laporeon.javoid.listeners.CommandListener;
import com.laporeon.javoid.listeners.MemberJoinListener;
import com.laporeon.javoid.listeners.ReadyEventListener;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.ServiceLoader;

public final class BotConfiguration {
    private static final Logger log = LoggerFactory.getLogger(BotConfiguration.class);

    private BotConfiguration() {
    }

    public static void start() throws InterruptedException {
        EnvironmentConfiguration.validate();

        List<BotCommand> commands = loadCommands();

        JDA jda = JDABuilder.createLight(EnvironmentConfiguration.token())
                            .enableIntents(GatewayIntent.GUILD_MEMBERS, GatewayIntent.MESSAGE_CONTENT)
                            .setMemberCachePolicy(MemberCachePolicy.ALL)
                            .setChunkingFilter(ChunkingFilter.ALL)
                            .addEventListeners(
                                    new ReadyEventListener(),
                                    new CommandListener(commands),
                                    new ColorRoleListener(),
                                    new MemberJoinListener())
                            .build()
                            .awaitReady();

        try {
            registerSlashCommands(jda, commands);
        } catch (RuntimeException ex) {
            log.error("failed to register slash commands", ex);
        }
    }

    private static List<BotCommand> loadCommands() {
        return ServiceLoader.load(BotCommand.class)
                            .stream()
                            .map(ServiceLoader.Provider::get)
                            .toList();
    }

    private static void registerSlashCommands(JDA jda, List<BotCommand> commands) {
        clearGuildCommands(jda);

        List<SlashCommandData> data = commands.stream()
                                              .map(BotCommand::getCommandData)
                                              .toList();

        jda.updateCommands()
           .addCommands(Commands.slash(CommandListener.HELP_COMMAND, BundleManager.get("help.self")))
           .addCommands(data)
           .queue(
                registered -> log.info("{} global slash commands registered", registered.size()),
                error -> log.error("failed to register global slash commands", error)
        );
    }

    private static void clearGuildCommands(JDA jda) {
        for (Guild guild : jda.getGuilds()) {
            guild.updateCommands().queue(
                    cleared -> log.info("guild slash commands cleared | guild_id={}", guild.getId()),
                    error -> log.error("failed to clear guild slash commands | guild_id={}", guild.getId(), error)
            );
        }
    }
}
