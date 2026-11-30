package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.awt.*;

@AutoService(BotCommand.class)
public class OldCommand implements BotCommand {
    private static final String COMMAND_NAME = "velho";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("old.description"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.replyEmbeds(
                new EmbedBuilder()
                .setColor(Color.GRAY)
                .setTitle(BundleManager.get("old.title"))
                .setThumbnail(BundleManager.get("old.imageUrl"))
                .setDescription(BundleManager.get("old.body")).build()
        ).queue();
    }
}
