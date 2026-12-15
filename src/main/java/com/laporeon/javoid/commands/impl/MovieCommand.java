package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.clients.TmdbClient;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.enums.ColorRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@AutoService(BotCommand.class)
public class MovieCommand implements BotCommand {
    private static final Logger log = LoggerFactory.getLogger(MovieCommand.class);
    private static final String COMMAND_NAME = "filmes";
    private static final String TITLE_OPTION = "titulo";
    private static final Map<String, String> STATUS_KEYS = Map.of(
            "Returning Series", "movies.status.returning",
            "Ended", "movies.status.ended",
            "Canceled", "movies.status.canceled",
            "In Production", "movies.status.in-production",
            "Planned", "movies.status.planned",
            "Pilot", "movies.status.pilot");
    private static final int MAX_SUMMARY_LENGTH = 3500;

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("movies.description"))
                .setContexts(InteractionContextType.GUILD)
                .addOption(OptionType.STRING, TITLE_OPTION, BundleManager.get("movies.option.title"), true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String query = event.getOption(TITLE_OPTION).getAsString().trim();

        event.deferReply().queue();
        TmdbClient.search(query)
                .thenAccept(result -> {
                    if (result.isEmpty()) {
                        event.getHook()
                                .sendMessage(BundleManager.get("movies.empty", query))
                                .setEphemeral(true)
                                .queue();
                        return;
                    }
                    event.getHook().sendMessageEmbeds(toEmbed(result.get())).queue();
                })
                .exceptionally(failure -> {
                    log.error(
                            "Failed to search movie | requested by userId={} | guildId={} | channelId={} | query={}",
                            event.getUser().getIdLong(),
                            event.getGuild().getIdLong(),
                            event.getChannelIdLong(),
                            query,
                            failure);
                    event.getHook()
                            .sendMessage(BundleManager.get("movies.failure", query))
                            .setEphemeral(true)
                            .queue();
                    return null;
                });
    }

    private MessageEmbed toEmbed(TmdbClient.Title title) {
        String notInformed = BundleManager.get("movies.not-informed");
        String name = title.title().isBlank() ? notInformed : title.title();
        String year = year(title.releaseDate());

        EmbedBuilder embed = new EmbedBuilder()
                .setColor(ColorRole.ROXO.color())
                .setTitle(year == null ? name : name + " (" + year + ")", title.url())
                .setDescription(description(title, notInformed))
                .setFooter(footer(title));

        if (title.posterUrl() != null) {
            embed.setThumbnail(title.posterUrl());
        }

        return embed.build();
    }

    private String footer(TmdbClient.Title title) {
        List<String> parts = new ArrayList<>();
        parts.add(BundleManager.get(title.series() ? "movies.type.series" : "movies.type.movie"));
        if (!title.series() && title.runtimeMinutes() > 0) {
            parts.add(formatRuntime(title.runtimeMinutes()));
        }
        if (title.series()) {
            if (title.episodeCount() > 0) {
                parts.add(BundleManager.get(
                        title.episodeCount() == 1 ? "movies.episodes.one" : "movies.episodes.many",
                        title.episodeCount()));
            }
            if (title.status() != null && STATUS_KEYS.containsKey(title.status())) {
                parts.add(BundleManager.get("movies.status", BundleManager.get(STATUS_KEYS.get(title.status()))));
            }
        }
        return String.join(" | ", parts);
    }

    private String formatRuntime(int minutes) {
        int hours = minutes / 60;
        int rest = minutes % 60;
        if (hours == 0) return rest + "min";
        return rest == 0 ? hours + "h" : hours + "h " + rest + "min";
    }

    private String description(TmdbClient.Title title, String notInformed) {
        String description = summary(title.overview(), notInformed);
        if (title.providers().isEmpty()) return description;
        return description + "\n\n" + BundleManager.get("movies.providers", String.join(", ", title.providers()));
    }

    private String year(String date) {
        return date != null && date.length() >= 4 ? date.substring(0, 4) : null;
    }

    private String summary(String overview, String fallback) {
        if (overview == null || overview.isBlank()) return fallback;
        return overview.length() > MAX_SUMMARY_LENGTH ? overview.substring(0, MAX_SUMMARY_LENGTH - 1) + "…" : overview;
    }
}
