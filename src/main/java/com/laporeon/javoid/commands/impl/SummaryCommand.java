package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.clients.GeminiClient;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@AutoService(BotCommand.class)
public class SummaryCommand implements BotCommand {
    private static final Logger log = LoggerFactory.getLogger(SummaryCommand.class);
    private static final String COMMAND_NAME = "resumo";
    private static final int HISTORY_LIMIT = 150;
    private static final DateTimeFormatter FOOTER_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));
    private static final int MAX_MESSAGE_LENGTH = 1900;
    private static final String SYSTEM_INSTRUCTION =
            """
            Você resume conversas de um canal do Discord em português do Brasil.
            Responda apenas com uma lista de 5 a 6 tópicos, um por linha, exatamente neste formato \
(sem introdução, sem conclusão e sem linhas em branco):
            - **Tópico curto:** descrição objetiva do que foi dito ou decidido.
            Não repita assuntos e não liste mensagens uma a uma.
            Cada mensagem da conversa vem no formato "<@ID>: texto". Ao citar um participante, escreva \
sempre a menção exatamente como aparece (ex.: <@123456789>), nunca o nome em texto puro. \
Priorize os assuntos mais relevantes da conversa, e não quem mais falou; cite um participante apenas quando isso for importante para o tópico.""";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("summary.description"))
                .setContexts(InteractionContextType.GUILD);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (!event.isFromGuild()) {
            event.reply(BundleManager.get("summary.guild-only"))
                    .setEphemeral(true)
                    .queue();
            return;
        }

        GuildMessageChannel channel = event.getGuildChannel();

        if (!event.getGuild()
                .getSelfMember()
                .hasPermission(channel, Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY)) {
            event.reply(BundleManager.get("summary.bot-no-permission"))
                    .setEphemeral(true)
                    .queue();
            return;
        }

        event.deferReply().queue();
        channel.getIterableHistory()
                .takeAsync(HISTORY_LIMIT)
                .thenCompose(history -> {
                    List<Message> messages = chronological(history);
                    if (messages.isEmpty()) {
                        return CompletableFuture.completedFuture((Summary) null);
                    }
                    return GeminiClient.generate(SYSTEM_INSTRUCTION, buildTranscript(messages))
                            .thenApply(text -> new Summary(text, buildFooter(messages)));
                })
                .thenAccept(summary -> {
                    if (summary == null) {
                        event.getHook()
                                .sendMessage(BundleManager.get("summary.empty"))
                                .queue();
                        return;
                    }
                    String header = BundleManager.get("summary.intro") + "\n\n";
                    String footer = "\n\n" + summary.footer();
                    int available = MAX_MESSAGE_LENGTH - header.length() - footer.length();
                    String body = summary.text().length() > available
                            ? summary.text().substring(0, available)
                            : summary.text();
                    event.getHook()
                            .sendMessage(header + body + footer)
                            .setAllowedMentions(Collections.emptySet())
                            .queue();
                })
                .exceptionally(failure -> {
                    log.error(
                            "Failed to summarize channel | requested by userId={} | guildId={} | channelId={}",
                            event.getUser().getIdLong(),
                            channel.getGuild().getIdLong(),
                            channel.getIdLong(),
                            failure);
                    event.getHook()
                            .sendMessage(BundleManager.get("summary.failure"))
                            .setEphemeral(true)
                            .queue();
                    return null;
                });
    }

    private record Summary(String text, String footer) {}

    private List<Message> chronological(List<Message> history) {
        List<Message> messages =
                history.stream().filter(this::isRelevant).collect(Collectors.toCollection(ArrayList::new));
        Collections.reverse(messages);
        return messages;
    }

    private String buildTranscript(List<Message> messages) {
        return messages.stream()
                .map(m -> m.getAuthor().getAsMention() + ": " + m.getContentDisplay())
                .collect(Collectors.joining("\n"));
    }

    private String buildFooter(List<Message> messages) {
        return BundleManager.get(
                "summary.footer",
                messages.size(),
                FOOTER_TIME_FORMAT.format(messages.getFirst().getTimeCreated()),
                FOOTER_TIME_FORMAT.format(messages.getLast().getTimeCreated()));
    }

    private boolean isRelevant(Message message) {
        return !message.getAuthor().isBot()
                && !message.isWebhookMessage()
                && message.getInteractionMetadata() == null
                && !message.getType().isSystem()
                && !message.getContentDisplay().isBlank();
    }
}
