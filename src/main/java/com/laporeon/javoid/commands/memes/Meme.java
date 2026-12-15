package com.laporeon.javoid.commands.memes;

import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;

public interface Meme {
    String getName();

    void reply(IReplyCallback event);
}
