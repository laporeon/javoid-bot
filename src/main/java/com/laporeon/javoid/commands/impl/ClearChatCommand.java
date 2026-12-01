package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.exceptions.ErrorHandler;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@AutoService(BotCommand.class)
public class ClearChatCommand implements BotCommand {
    private static final Logger log = LoggerFactory.getLogger(ClearChatCommand.class);
    private static final String COMMAND_NAME = "limpar";
    private static final String AMOUNT_OPTION = "quantidade";
    private static final int MIN_AMOUNT = 1;
    private static final int MAX_AMOUNT = 100;
    private static final long FEEDBACK_TTL_SECONDS = 10;
    private static final ErrorHandler IGNORE_UNKNOWN_MESSAGE =
            new ErrorHandler().ignore(ErrorResponse.UNKNOWN_MESSAGE);

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("clear.description"))
                       .setContexts(InteractionContextType.GUILD)
                       .addOptions(
                               new OptionData(
                                       OptionType.INTEGER,
                                       AMOUNT_OPTION,
                                       BundleManager.get("clear.option"),
                                       false
                               )
                                       .setRequiredRange(MIN_AMOUNT, MAX_AMOUNT)
                       );
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (!event.isFromGuild()) {
            event.reply(BundleManager.get("clear.guild-only")).setEphemeral(true).queue();
            return;
        }

        GuildMessageChannel channel = event.getGuildChannel();
        Member author = event.getMember();

        if (author == null || !author.hasPermission(channel, Permission.MESSAGE_MANAGE)) {
            event.reply(BundleManager.get("clear.no-permission")).setEphemeral(true).queue();
            return;
        }

        Member self = event.getGuild().getSelfMember();
        if (!self.hasPermission(channel, Permission.MESSAGE_MANAGE, Permission.MESSAGE_HISTORY)) {
            event.reply(BundleManager.get("clear.bot-no-permission")).setEphemeral(true).queue();
            return;
        }

        int amount = event.getOption(AMOUNT_OPTION, MAX_AMOUNT, OptionMapping::getAsInt);

        event.deferReply(true).queue();
        channel.getIterableHistory()
               .takeAsync(amount)
               .thenCompose(msgs -> purge(channel, msgs))
               .thenAccept(deleted -> {
                   log.info("{} message(s) deleted by userId={} | username={} | guildId={} | channelId={}",
                           deleted,
                           author.getIdLong(),
                           author.getUser().getName(),
                           channel.getGuild().getIdLong(),
                           channel.getIdLong());
                   event.getHook()
                        .sendMessage(BundleManager.get("clear.success", deleted, FEEDBACK_TTL_SECONDS))
                        .queue(ignored -> event.getHook()
                                               .deleteOriginal()
                                               .queueAfter(FEEDBACK_TTL_SECONDS, TimeUnit.SECONDS, null, IGNORE_UNKNOWN_MESSAGE));
               })
               .exceptionally(failure -> {
                   log.warn("Failed to clear messages | requested by userId={} | username={} | guildId={} | channelId={}",
                           author.getIdLong(),
                           author.getUser().getName(),
                           channel.getGuild().getIdLong(),
                           channel.getIdLong(),
                           failure);
                   event.getHook().sendMessage(BundleManager.get("clear.failure", FEEDBACK_TTL_SECONDS)).queue();
                   return null;
               });
    }

    private CompletableFuture<Integer> purge(GuildMessageChannel channel, List<Message> messages) {
        CompletableFuture<?>[] deletions = channel.purgeMessages(messages).toArray(new CompletableFuture[0]);
        return CompletableFuture.allOf(deletions).thenApply(ignored -> messages.size());
    }
}