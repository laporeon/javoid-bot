package com.laporeon.javoid.commands.memes.impl;

import com.google.auto.service.AutoService;
import com.laporeon.javoid.helpers.BundleManager;
import com.laporeon.javoid.commands.memes.Meme;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;

@AutoService(Meme.class)
public class HelloMeme implements Meme {
    private static final String COMMAND_NAME = "ola";

    @Override
    public String getName() {
        return COMMAND_NAME;
    }

    @Override
    public void reply(IReplyCallback event) {
        event.reply(BundleManager.get("hello.body")).queue();
    }
}
