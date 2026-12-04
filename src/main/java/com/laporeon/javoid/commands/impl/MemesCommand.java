package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.commands.memes.Meme;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.Comparator;
import java.util.List;
import java.util.ServiceLoader;

@AutoService(BotCommand.class)
public class MemesCommand implements BotCommand {
    private static final String COMMAND_NAME = "memes";
    private static final String MEME_OPTION = "meme";

    private static final List<Meme> MEMES = ServiceLoader.load(Meme.class)
                                                         .stream()
                                                         .map(ServiceLoader.Provider::get)
                                                         .sorted(Comparator.comparing(Meme::getName))
                                                         .toList();

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("memes.description"))
                       .addOptions(new OptionData(OptionType.STRING, MEME_OPTION, BundleManager.get("memes.option.name"), true)
                               .addChoices(MEMES.stream()
                                                .map(meme -> new Command.Choice(meme.getName(), meme.getName()))
                                                .toList()));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String name = event.getOption(MEME_OPTION).getAsString();
        MEMES.stream()
             .filter(meme -> meme.getName().equals(name))
             .findFirst()
             .ifPresent(meme -> meme.reply(event));
    }
}
