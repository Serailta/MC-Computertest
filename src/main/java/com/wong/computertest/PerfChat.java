package com.wong.computertest;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** 客户端本地聊天输出：只进本地聊天栏，不经过服务器。 */
final class PerfChat {
    private PerfChat() {
    }

    static void sendChat(Minecraft client, Component message) {
        if (client == null || client.gui == null) {
            return;
        }
        client.gui.chatListener().handleSystemMessage(message, false);
    }
}
