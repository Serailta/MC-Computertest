package com.wong.computertest;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** 自选性能卡打码项目。 */
final class PerformanceMaskScreen extends Screen {
    private final Screen parent;
    private final PerformanceMaskOptions options;
    private final List<Button> toggles = new ArrayList<>();
    private Button allButton;
    private static final String[] LABELS = {
            "玩家名", "服务器名", "玩家头像", "CPU 型号", "GPU 型号", "系统", "内存", "Java",
            "FPS 与帧率曲线", "延迟 Ping", "网络速率与图表", "游戏数据（实体/坐标等）", "评语", "模组列表", "实例包名"
    };

    PerformanceMaskScreen(Screen parent, PerformanceMaskOptions options) {
        super(Component.literal("打码选项"));
        this.parent = parent;
        this.options = options;
    }

    @Override
    protected void init() {
        toggles.clear();
        int left = (this.width - 280) / 2;
        int top = 24;
        allButton = addRenderableWidget(Button.builder(Component.literal(allLabel()), b -> {
            options.setAll(!options.all());
            refreshLabels();
        }).bounds(left, top, 280, 22).build());
        top += 25;
        for (int i = 0; i < LABELS.length; i++) {
            int index = i;
            Button button = addRenderableWidget(Button.builder(Component.literal(label(LABELS[i])), b -> {
                setFlag(index, !getFlag(index));
                refreshLabels();
            }).bounds(left, top, 280, 20).build());
            toggles.add(button);
            top += 21;
        }
        top += 4;

        int by = Math.min(this.height - 28, top + 2);
        addRenderableWidget(Button.builder(Component.literal("完成"), b -> onClose())
                .bounds(left, by, 136, 22).build());
        addRenderableWidget(Button.builder(Component.literal("全不选"), b -> {
            options.setAll(false);
            refreshLabels();
        }).bounds(left + 144, by, 136, 22).build());
    }

    private boolean getFlag(int index) {
        return switch (index) {
            case 0 -> options.player;
            case 1 -> options.server;
            case 2 -> options.avatar;
            case 3 -> options.cpu;
            case 4 -> options.gpu;
            case 5 -> options.system;
            case 6 -> options.memory;
            case 7 -> options.java;
            case 8 -> options.fps;
            case 9 -> options.ping;
            case 10 -> options.network;
            case 11 -> options.game;
            case 12 -> options.comment;
            case 13 -> options.mods;
            case 14 -> options.pack;
            default -> false;
        };
    }

    private void setFlag(int index, boolean value) {
        switch (index) {
            case 0 -> options.player = value;
            case 1 -> options.server = value;
            case 2 -> options.avatar = value;
            case 3 -> options.cpu = value;
            case 4 -> options.gpu = value;
            case 5 -> options.system = value;
            case 6 -> options.memory = value;
            case 7 -> options.java = value;
            case 8 -> options.fps = value;
            case 9 -> options.ping = value;
            case 10 -> options.network = value;
            case 11 -> options.game = value;
            case 12 -> options.comment = value;
            case 13 -> options.mods = value;
            case 14 -> options.pack = value;
            default -> {
            }
        }
    }

    private void refreshLabels() {
        allButton.setMessage(Component.literal(allLabel()));
        for (int i = 0; i < LABELS.length && i < toggles.size(); i++) {
            toggles.get(i).setMessage(Component.literal(label(LABELS[i])));
        }
    }

    private String label(String text) {
        int index = 0;
        for (int i = 0; i < LABELS.length; i++) {
            if (LABELS[i].equals(text)) {
                index = i;
                break;
            }
        }
        return (getFlag(index) ? "[x] " : "[ ] ") + text;
    }

    private String allLabel() {
        return (options.all() ? "[x] " : "[ ] ") + "全选（" + options.count() + "/" + LABELS.length + "）";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        extractor.fill(0, 0, this.width, this.height, 0xD8000000);
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(parent);
        }
    }
}
