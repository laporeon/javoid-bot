package com.laporeon.javoid.helpers;

import com.laporeon.javoid.helpers.enums.ColorRole;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ColorRoleManager {
    private static final Logger log = LoggerFactory.getLogger(ColorRoleManager.class);
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "color-roles");
        t.setDaemon(true);
        return t;
    });

    private ColorRoleManager() {}

    /**
     * Returns the guild's color roles in enum order, creating the missing ones, and keeps all of them
     * directly below the bot's highest role (the highest spot a bot can reach), so a color always wins
     * over any other role the member has.
     * <p>
     * JDA forbids blocking calls on its own threads, so the work runs on a dedicated single thread
     * (which also serializes concurrent calls, avoiding duplicated roles).
     */
    public static CompletableFuture<List<Role>> ensureAll(Guild guild) {
        return CompletableFuture.supplyAsync(() -> ensureAllBlocking(guild), EXECUTOR);
    }

    private static List<Role> ensureAllBlocking(Guild guild) {
        boolean created = false;
        Role[] roles = new Role[ColorRole.values().length];

        for (ColorRole color : ColorRole.values()) {
            Role role = guild.getRolesByName(color.roleName(), false).stream()
                    .findFirst()
                    .orElse(null);
            if (role == null) {
                role = guild.createRole()
                        .setName(color.roleName())
                        .setColor(color.color())
                        .setPermissions(0L)
                        .complete();
                awaitCached(guild, role);
                created = true;
            }
            roles[color.ordinal()] = role;
        }

        List<Role> colorRoles = List.of(roles);
        Role botTop = guild.getSelfMember().getRoles().get(0);
        if (created || !areOnTop(guild, colorRoles, botTop)) {
            try {
                var order = guild.modifyRolePositions();
                for (int i = colorRoles.size() - 1; i >= 0; i--) {
                    order.selectPosition(colorRoles.get(i)).moveBelow(botTop);
                }
                order.complete();
            } catch (RuntimeException e) {
                log.warn("could not move color roles to the top | guild_id={}", guild.getId(), e);
            }
        }
        return colorRoles;
    }

    private static boolean areOnTop(Guild guild, List<Role> colorRoles, Role botTop) {
        List<Role> all = guild.getRoles(); // highest first
        int start = all.indexOf(botTop) + 1;
        return colorRoles.stream().allMatch(r -> {
            int i = all.indexOf(r);
            return i >= start && i < start + colorRoles.size();
        });
    }

    /** A new role only shows up in JDA's cache once the gateway event arrives; reordering needs it there. */
    private static void awaitCached(Guild guild, Role role) {
        for (int i = 0; i < 30 && guild.getRoleById(role.getIdLong()) == null; i++) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
