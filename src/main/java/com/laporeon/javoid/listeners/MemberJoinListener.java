package com.laporeon.javoid.listeners;

import com.laporeon.javoid.config.EnvironmentConfiguration;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.helpers.WelcomeCardGenerator;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.utils.FileUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

public class MemberJoinListener extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(MemberJoinListener.class);

    private final WelcomeCardGenerator cardGenerator = new WelcomeCardGenerator();

    @Override
    public void onGuildMemberJoin(GuildMemberJoinEvent event) {
        Member member = event.getMember();
        log.info("member joined | guild_id={} user_id={} bot={}",
                event.getGuild().getId(), member.getId(), member.getUser().isBot());
        if (member.getUser().isBot()) return;

        Guild guild = event.getGuild();
        TextChannel channel = guild.getTextChannelById(EnvironmentConfiguration.welcomeChannelId());
        if (channel == null) {
            log.warn("welcome channel not found | guild_id={}", guild.getId());
            return;
        }

        int memberCount = guild.getMemberCount();
        String message = BundleManager.get("welcome.body", member.getAsMention(), memberCount);

        CompletableFuture.supplyAsync(() -> {
            try {
                return cardGenerator.generate(member);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }).whenComplete((image, error) -> {
            if (error != null) {
                log.error("failed to generate welcome card | guild_id={} user_id={}", guild.getId(), member.getId(), error);
                channel.sendMessage(message).queue();
                return;
            }
            channel.sendMessage(message)
                   .addFiles(FileUpload.fromData(image, "welcome.png"))
                   .queue(sent -> log.info("welcome message sent | guild_id={} user_id={}", guild.getId(), member.getId()), failure -> log.error("failed to send welcome message | guild_id={} user_id={}",
                           guild.getId(), member.getId(), failure));
        });
    }
}
