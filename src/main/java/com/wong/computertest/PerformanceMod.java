package com.wong.computertest;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * 客户端性能测试模组入口：只做采样驱动、断线清理和 /ptest 命令。
 */
public final class PerformanceMod implements ClientModInitializer {
    public static final String MOD_ID = "computertest";

    private static boolean pendingWelcome;

    @Override
    public void onInitializeClient() {
        PerformanceSnapshot.prewarmHardware();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            FpsHistory.tick(client);
            NetworkHistory.tick(client);
            PerformanceTest.tick(client);
            if (pendingWelcome) {
                pendingWelcome = false;
                sendWelcome(client);
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> pendingWelcome = true);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PerformanceTest.abort());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal("ptest")
                        .executes(context -> {
                            PerformanceTest.openMenu(Minecraft.getInstance());
                            return 1;
                        })
                        .then(ClientCommands.literal("menu")
                                .executes(context -> {
                                    PerformanceTest.openMenu(Minecraft.getInstance());
                                    return 1;
                                }))
                        .then(ClientCommands.literal("start")
                                .executes(context -> {
                                    PerformanceTest.start(Minecraft.getInstance(), 60);
                                    return 1;
                                })
                                .then(ClientCommands.argument("seconds", StringArgumentType.word())
                                        .executes(context -> {
                                            int seconds = parseSeconds(StringArgumentType.getString(context, "seconds"));
                                            PerformanceTest.start(Minecraft.getInstance(), seconds);
                                            return 1;
                                        })))
                        .then(ClientCommands.literal("report")
                                .executes(context -> {
                                    PerformanceTest.openLatest(Minecraft.getInstance());
                                    return 1;
                                }))
                        .then(ClientCommands.literal("abort")
                                .executes(context -> {
                                    PerformanceTest.abort();
                                    return 1;
                                }))));
    }

    private static void sendWelcome(Minecraft client) {
        if (client == null) {
            return;
        }
        MutableComponent start = Component.literal("[开始]")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD, ChatFormatting.UNDERLINE)
                .withStyle(style -> style
                        .withClickEvent(new ClickEvent.RunCommand("/ptest menu"))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("打开性能测试界面"))));
        PerfChat.sendChat(client, Component.literal("★ 您已加载STA性能测试MOD，点击")
                .append(start)
                .append(Component.literal("进行测试"))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        PerfChat.sendChat(client, Component.literal("提示：点击无反应时，直接输入 /ptest 打开同一界面。")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    private static int parseSeconds(String value) {
        try {
            int seconds = Integer.parseInt(value.trim());
            return Math.max(10, Math.min(600, seconds));
        } catch (NumberFormatException ex) {
            return 60;
        }
    }
}
