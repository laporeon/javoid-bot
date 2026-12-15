package com.laporeon.javoid.commands.memes.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.memes.Meme;
import com.laporeon.javoid.helpers.BundleManager;
import java.awt.*;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;

@AutoService(Meme.class)
public class OldMeme implements Meme {
    private static final String COMMAND_NAME = "velho";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public void reply(IReplyCallback event) {
        event.replyEmbeds(new EmbedBuilder()
                        .setColor(Color.GRAY)
                        .setTitle(BundleManager.get("old.title"))
                        .setThumbnail(BundleManager.get("old.imageUrl"))
                        .setDescription(BundleManager.get("old.body"))
                        .build())
                .queue();
    }
}
