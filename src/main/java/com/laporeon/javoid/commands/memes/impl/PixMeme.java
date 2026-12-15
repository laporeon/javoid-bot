package com.laporeon.javoid.commands.memes.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.commands.memes.Meme;
import com.laporeon.javoid.helpers.FileManager;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;

@AutoService(Meme.class)
public class PixMeme implements Meme {
    private static final String COMMAND_NAME = "pix";
    private static final String AUDIO_FILENAME = "pix.ogg";
    private static final double AUDIO_SECONDS = 5.15;

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public void reply(IReplyCallback event) {
        event.replyFiles(FileManager.voiceMessage(AUDIO_FILENAME, AUDIO_SECONDS))
                .setVoiceMessage(true)
                .queue();
    }
}
