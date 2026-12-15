package com.laporeon.javoid.listeners;

import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.ColorRoleManager;
import com.laporeon.javoid.helpers.enums.ColorRole;
import java.util.List;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.InteractionHook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ColorRoleListener extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(ColorRoleListener.class);

    public static final String MENU_ID = "color-menu";
    public static final String REMOVE_BUTTON_ID = "color-remove";

    @Override
    public void onStringSelectInteraction(StringSelectInteractionEvent event) {
        if (!MENU_ID.equals(event.getComponentId())) return;

        var chosen = ColorRole.fromValue(event.getValues().get(0));
        if (chosen.isEmpty()) return;

        handle(event, chosen.get());
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        if (!REMOVE_BUTTON_ID.equals(event.getComponentId())) return;

        handle(event, null);
    }

    private void handle(GenericComponentInteractionCreateEvent event, ColorRole chosen) {
        Guild guild = event.getGuild();
        Member member = event.getMember();
        if (guild == null || member == null) return;

        event.deferReply(true).queue(hook -> {
            List<Role> current = member.getRoles().stream()
                    .filter(r -> ColorRole.ROLE_NAMES.contains(r.getName()))
                    .toList();

            if (chosen == null) {
                guild.modifyMemberRoles(member, List.of(), current)
                        .queue(
                                ok -> hook.editOriginal(BundleManager.get("colors.removed"))
                                        .queue(),
                                error -> fail(hook, guild, member, error));
                return;
            }

            ColorRoleManager.ensureAll(guild).whenComplete((roles, error) -> {
                if (error != null) {
                    fail(hook, guild, member, error);
                    return;
                }
                Role target = roles.get(chosen.ordinal());
                List<Role> toRemove =
                        current.stream().filter(r -> !r.equals(target)).toList();

                try {
                    guild.modifyMemberRoles(member, List.of(target), toRemove)
                            .queue(
                                    ok -> hook.editOriginal(BundleManager.get("colors.success", chosen.roleName()))
                                            .queue(),
                                    err -> fail(hook, guild, member, err));
                } catch (RuntimeException e) {
                    fail(hook, guild, member, e);
                }
            });
        });
    }

    private void fail(InteractionHook hook, Guild guild, Member member, Throwable error) {
        log.error("failed to set color role | guild_id={} user_id={}", guild.getId(), member.getId(), error);
        hook.editOriginal(BundleManager.get("colors.failure")).queue();
    }
}
