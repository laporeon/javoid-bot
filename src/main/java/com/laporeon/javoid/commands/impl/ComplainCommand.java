package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import java.awt.*;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

@AutoService(BotCommand.class)
public class ComplainCommand implements BotCommand {
    private static final String COMMAND_NAME = "reclamar";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("complain.description"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.replyEmbeds(new EmbedBuilder()
                        .setColor(Color.YELLOW)
                        .setTitle(BundleManager.get("complain.title"))
                        .setImage(BundleManager.get("complain.imageUrl"))
                        .setDescription(BundleManager.get("complain.body"))
                        .build())
                .queue();
    }
}
