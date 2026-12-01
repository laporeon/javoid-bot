package com.laporeon.javoid.commands.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.BotCommand;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.ColorRoleManager;
import com.laporeon.javoid.listeners.ColorRoleListener;
import com.laporeon.javoid.helpers.enums.ColorRole;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Collectors;

@AutoService(BotCommand.class)
public class ColorCommand implements BotCommand {
    private static final Logger log = LoggerFactory.getLogger(ColorCommand.class);
    private static final String COMMAND_NAME = "cor";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public SlashCommandData getCommandData() {
        return Commands.slash(COMMAND_NAME, BundleManager.get("colors.description"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Guild guild = event.getGuild();
        if (guild == null) return;

        event.deferReply(true)
             .queue(hook -> ColorRoleManager.ensureAll(guild)
                                     .whenComplete((roles, error) -> {
                                         if (error != null) {
                                             log.error("failed to prepare color roles | guild_id={}", guild.getId(), error);
                                             hook.editOriginal(BundleManager.get("colors.failure")).queue();
                                             return;
                                         }

            String availableColors = roles.stream()
                                    .map(Role::getAsMention)
                                    .collect(Collectors.joining(" | "));

            EmbedBuilder embed = new EmbedBuilder()
                    .setTitle(BundleManager.get("colors.title"))
                    .setColor(ColorRole.ROXO.color())
                    .setDescription(BundleManager.get("colors.body", availableColors));

            var menu = StringSelectMenu.create(ColorRoleListener.MENU_ID)
                                       .setPlaceholder(BundleManager.get("colors.placeholder"));

            for (ColorRole color : ColorRole.values()) {
                menu.addOption(color.roleName(), color.name());
            }

            var removeButton = Button.danger(ColorRoleListener.REMOVE_BUTTON_ID, BundleManager.get("colors.button.remove"));

            hook.editOriginalEmbeds(embed.build())
                .setComponents(ActionRow.of(menu.build()), ActionRow.of(removeButton))
                .queue();
        }));
    }
}
