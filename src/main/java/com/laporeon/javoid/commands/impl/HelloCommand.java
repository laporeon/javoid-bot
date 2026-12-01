package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

@AutoService(BotCommand.class)
public class HelloCommand implements BotCommand {
    private static final String COMMAND_NAME = "ola";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("hello.description"));
    }
    
    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.reply(BundleManager.get("hello.body")).queue();
    }
}
