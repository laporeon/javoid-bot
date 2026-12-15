package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.clients.GupyClient;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.enums.BrazilState;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@AutoService(BotCommand.class)
public class JobsCommand implements BotCommand {
    private static final Logger log = LoggerFactory.getLogger(JobsCommand.class);
    private static final String COMMAND_NAME = "vagas";
    private static final String TERM_OPTION = "cargo";
    private static final String CITY_OPTION = "cidade";
    private static final String STATE_OPTION = "estado";
    private static final String WORKPLACE_OPTION = "modalidade";
    private static final String TYPE_OPTION = "contrato";
    private static final String PWD_OPTION = "pcd";
    private static final int RESULT_LIMIT = 5;
    private static final int MAX_MESSAGE_LENGTH = 2000;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("America/Sao_Paulo"));

    private static final Map<String, String> WORKPLACE_LABELS = Map.of(
            "on-site", "Presencial",
            "hybrid", "Híbrido",
            "remote", "Remoto");

    private static final Map<String, String> TYPE_LABELS = Map.ofEntries(
            Map.entry("vacancy_type_effective", "CLT"),
            Map.entry("vacancy_legal_entity", "PJ"),
            Map.entry("vacancy_type_internship", "Estágio"),
            Map.entry("vacancy_type_apprentice", "Aprendiz"),
            Map.entry("vacancy_type_trainee", "Trainee"),
            Map.entry("vacancy_type_temporary", "Temporário"),
            Map.entry("vacancy_type_freelancer", "Freelancer"),
            Map.entry("vacancy_type_outsource", "Terceirizado"),
            Map.entry("vacancy_type_intermittent", "Intermitente"),
            Map.entry("vacancy_type_summer", "Estágio de verão"),
            Map.entry("vacancy_type_parter", "Parceiro"),
            Map.entry("vacancy_type_volunteer", "Voluntário"),
            Map.entry("vacancy_type_talent_pool", "Banco de talentos"));

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("jobs.description"))
                .setContexts(InteractionContextType.GUILD)
                .addOptions(
                        new OptionData(OptionType.STRING, TERM_OPTION, BundleManager.get("jobs.option.term"), true),
                        new OptionData(OptionType.STRING, CITY_OPTION, BundleManager.get("jobs.option.city"), false),
                        new OptionData(OptionType.STRING, STATE_OPTION, BundleManager.get("jobs.option.state"), false),
                        new OptionData(
                                        OptionType.STRING,
                                        WORKPLACE_OPTION,
                                        BundleManager.get("jobs.option.workplace"),
                                        false)
                                .addChoices(
                                        new Command.Choice("Presencial", "on-site"),
                                        new Command.Choice("Híbrido", "hybrid"),
                                        new Command.Choice("Remoto", "remote")),
                        new OptionData(OptionType.STRING, TYPE_OPTION, BundleManager.get("jobs.option.type"), false)
                                .addChoices(
                                        new Command.Choice("CLT", "vacancy_type_effective"),
                                        new Command.Choice("PJ", "vacancy_legal_entity"),
                                        new Command.Choice("Estágio", "vacancy_type_internship"),
                                        new Command.Choice("Aprendiz", "vacancy_type_apprentice"),
                                        new Command.Choice("Trainee", "vacancy_type_trainee"),
                                        new Command.Choice("Temporário", "vacancy_type_temporary"),
                                        new Command.Choice("Freelancer", "vacancy_type_freelancer")),
                        new OptionData(OptionType.BOOLEAN, PWD_OPTION, BundleManager.get("jobs.option.pwd"), false));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Map<String, Object> arguments = buildArguments(event);

        event.deferReply(true).queue();
        GupyClient.searchJobs(arguments)
                .thenAccept(jobs -> {
                    if (jobs.isEmpty()) {
                        event.getHook()
                                .sendMessage(BundleManager.get("jobs.empty"))
                                .queue();
                        return;
                    }
                    event.getHook()
                            .sendMessage(toMessage(jobs, describeFilters(event)))
                            .queue();
                })
                .exceptionally(failure -> {
                    log.error(
                            "Failed to search jobs | requested by userId={} | guildId={} | channelId={} | arguments={}",
                            event.getUser().getIdLong(),
                            event.getGuild().getIdLong(),
                            event.getChannelIdLong(),
                            arguments,
                            failure);
                    event.getHook()
                            .sendMessage(BundleManager.get("jobs.failure"))
                            .setEphemeral(true)
                            .queue();
                    return null;
                });
    }

    private Map<String, Object> buildArguments(SlashCommandInteractionEvent event) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("term", event.getOption(TERM_OPTION).getAsString());
        arguments.put("limit", RESULT_LIMIT);
        arguments.put("sortBy", "publishedDate");
        arguments.put("sortOrder", "desc");

        putIfPresent(event, CITY_OPTION, "city", arguments, false);
        putIfPresent(event, STATE_OPTION, "state", arguments, true);
        putIfPresent(event, WORKPLACE_OPTION, "workplaceTypes", arguments, false);
        putIfPresent(event, TYPE_OPTION, "jobTypes", arguments, false);

        if (event.getOption(PWD_OPTION) != null && event.getOption(PWD_OPTION).getAsBoolean()) {
            arguments.put("pwd", true);
        }
        return arguments;
    }

    private void putIfPresent(
            SlashCommandInteractionEvent event,
            String option,
            String key,
            Map<String, Object> arguments,
            boolean isState) {
        if (event.getOption(option) == null) return;
        String value = event.getOption(option).getAsString().trim();
        if (value.isEmpty()) return;
        arguments.put(
                key,
                isState ? BrazilState.find(value).map(BrazilState::fullName).orElse(value) : value);
    }

    private String describeFilters(SlashCommandInteractionEvent event) {
        List<String> filters = new ArrayList<>();
        addFilter(filters, event, TERM_OPTION, Function.identity());
        addFilter(filters, event, CITY_OPTION, Function.identity());
        addFilter(filters, event, STATE_OPTION, Function.identity());
        addFilter(filters, event, WORKPLACE_OPTION, v -> WORKPLACE_LABELS.getOrDefault(v, v));
        addFilter(filters, event, TYPE_OPTION, v -> TYPE_LABELS.getOrDefault(v, v));
        if (event.getOption(PWD_OPTION) != null && event.getOption(PWD_OPTION).getAsBoolean()) {
            filters.add(PWD_OPTION + ": sim");
        }
        return String.join(" | ", filters);
    }

    private void addFilter(
            List<String> filters, SlashCommandInteractionEvent event, String option, Function<String, String> display) {
        if (event.getOption(option) == null) return;
        String value = event.getOption(option).getAsString().trim();
        if (!value.isEmpty()) {
            filters.add(option + ": " + display.apply(value));
        }
    }

    private String toMessage(List<GupyClient.Job> jobs, String filters) {
        String bullets = jobs.stream().map(this::toBullet).collect(Collectors.joining("\n\n"));

        String message = BundleManager.get("jobs.title", jobs.size()) + "\n\n" + bullets + "\n\n"
                + BundleManager.get("jobs.filters", filters);
        return message.length() > MAX_MESSAGE_LENGTH ? message.substring(0, MAX_MESSAGE_LENGTH) : message;
    }

    private String toBullet(GupyClient.Job job) {
        String notInformed = BundleManager.get("jobs.not-informed");
        String name = job.name().isBlank()
                ? notInformed
                : job.name().replace("[", "(").replace("]", ")");
        String heading = job.url() == null || job.url().isBlank() ? name : "[" + name + "](<" + job.url() + ">)";

        return "- " + heading + "\n"
                + "  "
                + BundleManager.get(
                        "jobs.details",
                        location(job, notInformed),
                        WORKPLACE_LABELS.getOrDefault(job.workplaceType(), notInformed),
                        TYPE_LABELS.getOrDefault(job.type(), notInformed),
                        formatDate(job.publishedDate(), notInformed));
    }

    private String location(GupyClient.Job job, String fallback) {
        if (job.city() == null || job.city().isBlank()) return fallback;
        return BrazilState.find(job.state())
                .map(BrazilState::uf)
                .map(uf -> job.city() + "/" + uf)
                .orElse(job.city());
    }

    private String formatDate(String publishedDate, String fallback) {
        if (publishedDate == null || publishedDate.isBlank()) return fallback;
        try {
            return DATE_FORMAT.format(Instant.parse(publishedDate));
        } catch (DateTimeParseException e) {
            log.warn("Unexpected publishedDate format from Gupy | value={}", publishedDate, e);
            return fallback;
        }
    }
}
