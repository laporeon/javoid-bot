package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.RandomMessages;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

@AutoService(BotCommand.class)
public class GoodMorningCommand implements BotCommand {
    private static final String COMMAND_NAME = "bdia";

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
        event.reply(BundleManager.get("morning.body", message)).queue();
    }
}
