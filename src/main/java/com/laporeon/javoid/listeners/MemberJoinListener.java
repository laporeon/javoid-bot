package com.laporeon.javoid.listeners;

import com.laporeon.javoid.config.EnvironmentConfiguration;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.WelcomeCardGenerator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MemberJoinListener extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(MemberJoinListener.class);

    public MemberJoinListener() {
        CompletableFuture.runAsync(WelcomeCardGenerator::warmUp);
    }

    @Override
    public void onGuildMemberJoin(GuildMemberJoinEvent event) {
        Member member = event.getMember();
        log.info(
                "member joined | guild_id={} user_id={} bot={}",
                event.getGuild().getId(),
                member.getId(),
                member.getUser().isBot());
        if (member.getUser().isBot()) return;

        sendWelcome(event.getGuild(), member);
    }

    public static void sendWelcome(Guild guild, Member member) {
        TextChannel channel = guild.getTextChannelById(EnvironmentConfiguration.welcomeChannelId());
        if (channel == null) {
            log.warn("welcome channel not found | guild_id={}", guild.getId());
            return;
        }

        long memberCount = guild.getMembers().stream()
                .filter(guildMember -> !guildMember.getUser().isBot())
                .count();
        String message = buildWelcomeMessage(member, memberCount);

        CompletableFuture.supplyAsync(() -> {
                    try {
                        return WelcomeCardGenerator.createWelcomeCard(
                                member.getEffectiveName(),
                                member.getUser().getName(),
                                member.getEffectiveAvatarUrl() + "?size=256");
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })
                .orTimeout(60, TimeUnit.SECONDS)
                .whenComplete((card, error) -> {
                    try {
                        if (error != null) {
                            log.error(
                                    "failed to generate welcome card | guild_id={} user_id={}",
                                    guild.getId(),
                                    member.getId(),
                                    error);
                            channel.sendMessage(message).queue(null, failure -> logSendFailure(guild, member, failure));
                            return;
                        }
                        channel.sendMessage(message)
                                .addFiles(card)
                                .queue(
                                        sent -> log.info(
                                                "welcome message sent | guild_id={} user_id={}",
                                                guild.getId(),
                                                member.getId()),
                                        failure -> logSendFailure(guild, member, failure));
                    } catch (RuntimeException e) {
                        logSendFailure(guild, member, e);
                    }
                });
    }

    private static String buildWelcomeMessage(Member member, long memberCount) {
        String body = BundleManager.get("welcome.body", member.getAsMention(), memberCount);
        var rulesChannelId = EnvironmentConfiguration.rulesChannelId();
        var introductionChannelId = EnvironmentConfiguration.introductionChannelId();
        if (rulesChannelId.isEmpty() || introductionChannelId.isEmpty()) return body;

        return body
                + "\n\n"
                + BundleManager.get(
                        "welcome.body.complement",
                        "<#" + rulesChannelId.get() + ">",
                        "<#" + introductionChannelId.get() + ">");
    }

    private static void logSendFailure(Guild guild, Member member, Throwable failure) {
        log.error("failed to send welcome message | guild_id={} user_id={}", guild.getId(), member.getId(), failure);
    }
}
