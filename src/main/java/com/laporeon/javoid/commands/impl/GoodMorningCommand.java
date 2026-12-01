package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.RandomMessages;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.time.LocalTime;
import java.time.ZoneId;

@AutoService(BotCommand.class)
public class GoodMorningCommand implements BotCommand {
    private static final String COMMAND_NAME = "bdia";
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("morning.description"));
    }
    
    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String message = RandomMessages.generateMessage(RandomMessages.GOOD_MORNING_MESSAGES);
        event.reply(BundleManager.get(bodyKey(LocalTime.now(SAO_PAULO)), message)).queue();
    }

    private static String bodyKey(LocalTime now) {
        int hour = now.getHour();
        if (hour >= 5 && hour < 12) return "morning.body.day";
        if (hour >= 12 && hour < 18) return "morning.body.afternoon";
        return "morning.body.night";
    }
}
