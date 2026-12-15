package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.RandomMessages;
import java.time.LocalTime;
import java.time.ZoneId;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

@AutoService(BotCommand.class)
public class GreetingCommand implements BotCommand {
    private static final String COMMAND_NAME = "salve";
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("greeting.description"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String message = RandomMessages.generateMessage(RandomMessages.GREETING_MESSAGES);
        event.reply(BundleManager.get(bodyKey(LocalTime.now(SAO_PAULO)), message))
                .queue();
    }

    private static String bodyKey(LocalTime now) {
        int hour = now.getHour();
        if (hour >= 5 && hour < 12) return "greeting.body.day";
        if (hour >= 12 && hour < 18) return "greeting.body.afternoon";
        return "greeting.body.night";
    }
}
