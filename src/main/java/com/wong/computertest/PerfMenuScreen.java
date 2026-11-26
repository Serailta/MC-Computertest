package com.wong.computertest;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 赛博朋克风格主界面：开始 30/60 秒测试、风格占位、查看上次结果。
 * 整屏美术由 AWT 预渲染成一张贴图，点击区域按比例映射，不依赖任何前置模组。
 */
final class PerfMenuScreen extends Screen {
    private static final int ART_W = 1200;
    private static final int ART_H = 675;
    private static final Identifier BG_ID = Identifier.fromNamespaceAndPath("computertest", "menu_bg");

    private static final Color PANEL = new Color(10, 16, 28, 240);
    private static final Color PANEL_2 = new Color(14, 22, 36, 245);
    private static final Color TEXT = new Color(235, 245, 255);
    private static final Color MUTED = new Color(130, 150, 172);
    private static final Color CYAN = new Color(0, 240, 255);
    private static final Color MAGENTA = new Color(255, 42, 109);
    private static final Color YELLOW = new Color(249, 248, 113);
    private static final Color INK = new Color(8, 12, 20);

    private final Screen parent;
    private BufferedImage art;
    private DynamicTexture texture;
    private int drawX;
    private int drawY;
    private int drawW;
    private int drawH;

    private final List<int[]> rows = new ArrayList<>();
    private PerformanceSnapshot last;
    private boolean hasResult;

    PerfMenuScreen(Screen parent) {
        super(Component.literal("STA 性能测试"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.last = PerformanceTest.latestSnapshot();
        if (this.last == null) {
            this.last = ResultStore.load();
        }
        this.hasResult = this.last != null;

        drawW = this.width;
        drawH = drawW * ART_H / ART_W;
        if (drawH > this.height) {
            drawH = this.height;
            drawW = drawH * ART_W / ART_H;
        }
        drawX = (this.width - drawW) / 2;
        drawY = (this.height - drawH) / 2;

        rows.clear();
        // 艺术坐标中的热区：x, y, w, h
        rows.add(new int[]{60, 250, 520, 56});   // 30s
        rows.add(new int[]{60, 316, 520, 56});   // 60s
        rows.add(new int[]{60, 382, 520, 56});   // 风格
        rows.add(new int[]{60, 448, 520, 56});   // 查看上次结果
        rows.add(new int[]{60, 528, 240, 40});   // 关闭

        art = buildArt(this.last, this.hasResult, ResultStore.savedAt());
        upload();

        for (int i = 0; i < rows.size(); i++) {
            int[] r = rows.get(i);
            int x1 = toGuiX(r[0]);
            int y1 = toGuiY(r[1]);
            RowButton button = new RowButton(this, i, x1, y1,
                    Math.max(1, toGuiX(r[0] + r[2]) - x1),
                    Math.max(1, toGuiY(r[1] + r[3]) - y1));
            button.active = isEnabled(i);
            addRenderableWidget(button);
        }
    }

    /** 每个热区一个真实控件：点击、悬停、禁用都由原版控件系统处理。 */
    private static final class RowButton extends net.minecraft.client.gui.components.AbstractWidget {
        private final PerfMenuScreen owner;
        private final int row;

        RowButton(PerfMenuScreen owner, int row, int x, int y, int w, int h) {
            super(x, y, w, h, Component.literal("perf-row-" + row));
            this.owner = owner;
            this.row = row;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
            if (this.active && this.isHoveredOrFocused()) {
                extractor.fill(getX(), getY(), getX() + this.width, getY() + this.height, 0x3300F0FF);
            }
        }

        @Override
        public void onClick(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
            this.owner.activate(this.row);
        }

        @Override
        protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private void upload() {
        if (texture != null && this.minecraft != null) {
            this.minecraft.getTextureManager().release(BG_ID);
            texture = null;
        }
        if (art == null || this.minecraft == null) {
            return;
        }
        try {
            int w = art.getWidth();
            int h = art.getHeight();
            NativeImage image = new NativeImage(w, h, true);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = art.getRGB(x, y);
                    int abgr = (argb & 0xFF00FF00)
                            | ((argb & 0xFF) << 16)
                            | ((argb >> 16) & 0xFF);
                    image.setPixelABGR(x, y, abgr);
                }
            }
            texture = new DynamicTexture(() -> "computertest menu", image);
            this.minecraft.getTextureManager().register(BG_ID, texture);
        } catch (Throwable ignored) {
            texture = null;
        }
    }

    private int toGuiX(int artX) {
        return drawX + artX * drawW / ART_W;
    }

    private int toGuiY(int artY) {
        return drawY + artY * drawH / ART_H;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        extractor.fill(0, 0, this.width, this.height, 0xFF05080F);
        if (texture != null) {
            extractor.blit(RenderPipelines.GUI_TEXTURED, BG_ID, drawX, drawY, 0, 0,
                    drawW, drawH, ART_W, ART_H, ART_W, ART_H, -1);
        }
        int hovered = rowAt(mouseX, mouseY);
        if (hovered >= 0 && isEnabled(hovered)) {
            int[] r = rows.get(hovered);
            extractor.fill(toGuiX(r[0]), toGuiY(r[1]), toGuiX(r[0] + r[2]), toGuiY(r[1] + r[3]), 0x3300F0FF);
        }
        super.extractRenderState(extractor, mouseX, mouseY, partialTick);
    }

    private int rowAt(double mouseX, double mouseY) {
        for (int i = 0; i < rows.size(); i++) {
            int[] r = rows.get(i);
            int x1 = toGuiX(r[0]);
            int y1 = toGuiY(r[1]);
            int x2 = toGuiX(r[0] + r[2]);
            int y2 = toGuiY(r[1] + r[3]);
            if (mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2) {
                return i;
            }
        }
        return -1;
    }

    private boolean isEnabled(int row) {
        if (row == 2) {
            return false;
        }
        if (row == 3) {
            return hasResult;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        int row = rowAt(event.x(), event.y());
        if (row >= 0 && isEnabled(row) && event.button() == 0) {
            activate(row);
            return true;
        }
        return false;
    }

    private void activate(int row) {
        Minecraft client = this.minecraft;
        if (client == null) {
            return;
        }
        switch (row) {
            case 0 -> PerformanceTest.start(client, 30);
            case 1 -> PerformanceTest.start(client, 60);
            case 2 -> PerfChat.sendChat(client, Component.literal("风格选项保留，后续版本开放。"));
            case 3 -> PerformanceTest.openLatest(client);
            case 4 -> onClose();
            default -> {
            }
        }
    }

    @Override
    public void onClose() {
        if (texture != null && this.minecraft != null) {
            this.minecraft.getTextureManager().release(BG_ID);
            texture = null;
        }
        if (this.minecraft != null && parent != null) {
            this.minecraft.setScreenAndShow(parent);
        } else {
            super.onClose();
        }
    }

    // ---------------------------------------------------------------- 美术

    private static BufferedImage buildArt(PerformanceSnapshot last, boolean hasResult, long savedAt) {
        BufferedImage image = new BufferedImage(ART_W, ART_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g.setPaint(new GradientPaint(0, 0, new Color(9, 14, 26), 0, ART_H, new Color(5, 8, 15)));
        g.fillRect(0, 0, ART_W, ART_H);
        g.setColor(new Color(0, 240, 255, 16));
        for (int x = 0; x < ART_W; x += 40) {
            g.drawLine(x, 0, x, ART_H);
        }
        g.setColor(new Color(255, 42, 109, 12));
        for (int y = 0; y < ART_H; y += 40) {
            g.drawLine(0, y, ART_W, y);
        }
        g.setColor(new Color(255, 42, 109, 170));
        g.fillRect(0, 0, ART_W, 5);
        g.setColor(new Color(0, 240, 255, 170));
        g.fillRect(0, 5, ART_W, 3);
        g.setColor(new Color(255, 42, 109, 26));
        g.fillPolygon(new Polygon(new int[]{ART_W - 430, ART_W - 170, ART_W - 60, ART_W - 240},
                new int[]{0, 0, 150, 150}, 4));
        g.setColor(new Color(0, 240, 255, 20));
        g.fillPolygon(new Polygon(new int[]{0, 200, 80, 0},
                new int[]{ART_H - 170, ART_H - 170, ART_H, ART_H}, 4));

        // 头部
        g.setFont(font(Font.BOLD, 62));
        g.setColor(new Color(255, 42, 109, 110));
        g.drawString("NIGHT CITY", 62, 104);
        g.setColor(TEXT);
        g.drawString("NIGHT CITY", 59, 101);
        g.setFont(font(Font.BOLD, 18));
        g.setColor(CYAN);
        g.drawString("PERFORMANCE TERMINAL // 客户端性能诊断", 62, 134);
        g.setColor(MUTED);
        g.setFont(font(Font.PLAIN, 13));
        g.drawString("STA PERFORMANCE TEST  ·  LOCAL ONLY  ·  v0.1.0", 62, 158);

        g.setColor(MAGENTA);
        g.fillRoundRect(880, 60, 260, 32, 8, 8);
        g.setColor(INK);
        g.setFont(font(Font.BOLD, 13));
        centerText(g, "NIGHT CITY // MC 26.3", 880, 260, 81);

        g.setColor(new Color(0, 240, 255, 90));
        g.fillRect(60, 186, ART_W - 120, 1);

        // 左栏标题
        g.setColor(MAGENTA);
        g.setFont(font(Font.BOLD, 14));
        g.drawString("01 // TEST RUN", 60, 220);
        g.setColor(MUTED);
        g.setFont(font(Font.PLAIN, 12));
        g.drawString("点击任意行动开始，测试期间会自动打开网络图表", 220, 220);

        drawRow(g, 60, 250, 520, 56, "开始 30 秒测试", "快速采样 // 60 个样本", CYAN, true);
        drawRow(g, 60, 316, 520, 56, "开始 60 秒测试", "标准采样 // 推荐", MAGENTA, true);
        drawRow(g, 60, 382, 520, 56, "风格 // 保留", "占位，暂不生效", MUTED, false);
        drawRow(g, 60, 448, 520, 56, "查看上次结果", hasResult ? "读取本地存档的最近一次测试" : "暂无记录",
                CYAN, hasResult);
        drawRow(g, 60, 528, 240, 40, "关闭终端", "", MUTED, true);

        g.setColor(MUTED);
        g.setFont(font(Font.PLAIN, 11));
        g.drawString("ESC 退出  ·  结果保存在 config/computertest/last-result.json", 60, 646);
        g.setColor(CYAN);
        g.drawString("LOCAL ONLY // 本地生成", ART_W - 220, 646);

        drawLastRun(g, last, hasResult, savedAt);

        g.dispose();
        return image;
    }

    private static void drawRow(Graphics2D g, int x, int y, int w, int h, String title, String hint,
                                Color accent, boolean enabled) {
        g.setColor(PANEL_2);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, 10, 10));
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), enabled ? 190 : 70));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new RoundRectangle2D.Float(x, y, w, h, 10, 10));
        g.fillRect(x, y + 8, 4, h - 16);
        g.setColor(enabled ? TEXT : MUTED);
        g.setFont(font(Font.BOLD, 19));
        g.drawString(title, x + 22, y + (hint.isEmpty() ? h / 2 + 7 : 26));
        if (!hint.isEmpty()) {
            g.setColor(enabled ? MUTED : new Color(90, 105, 125));
            g.setFont(font(Font.PLAIN, 11));
            g.drawString(hint, x + 22, y + 44);
        }
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
        g.setFont(font(Font.BOLD, 18));
        g.drawString("›", x + w - 28, y + h / 2 + 6);
    }

    private static void drawLastRun(Graphics2D g, PerformanceSnapshot last, boolean hasResult, long savedAt) {
        int x = 640;
        int y = 200;
        int w = 500;
        int h = 400;
        g.setColor(PANEL);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, 16, 16));
        g.setColor(new Color(0, 240, 255, 200));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new RoundRectangle2D.Float(x, y, w, h, 16, 16));
        g.setColor(CYAN);
        g.setFont(font(Font.BOLD, 14));
        g.drawString("02 // LAST RUN", x + 22, y + 28);
        g.setColor(new Color(0, 240, 255, 90));
        g.fillRect(x + 22, y + 38, w - 44, 1);

        if (!hasResult) {
            g.setColor(MUTED);
            g.setFont(font(Font.BOLD, 22));
            g.drawString("NO DATA", x + 22, y + 84);
            g.setFont(font(Font.PLAIN, 12));
            g.drawString("还没有测试记录，先跑一次 30 秒测试。", x + 22, y + 108);
            g.setColor(new Color(0, 240, 255, 60));
            g.setFont(font(Font.PLAIN, 11));
            for (int i = 0; i < 6; i++) {
                g.drawString("▓▒█#@%&$?!<>/|01XZ  NO RECORD  //////////////////////", x + 22, y + 150 + i * 16);
            }
            return;
        }

        int danger = last.danger();
        Color accent = dangerColor(danger);
        g.setColor(MUTED);
        g.setFont(font(Font.PLAIN, 12));
        g.drawString("最近一次测试", x + 22, y + 64);
        g.setColor(TEXT);
        g.setFont(font(Font.BOLD, 13));
        g.drawString(savedAt > 0 ? formatTime(savedAt) : "本次会话", x + 22, y + 84);
        String instance = PerformanceCardRenderer.instanceName();
        int modCount = last.modCount() > 0 ? last.modCount() : PerfModList.count();
        String meta = "MODS " + modCount + (instance.isBlank() ? "" : "  ·  " + instance);
        g.setColor(CYAN);
        g.setFont(font(Font.PLAIN, 11));
        g.drawString(meta, x + w - 22 - width(g, meta, g.getFont()), y + 84);

        g.setColor(MAGENTA);
        g.setFont(font(Font.BOLD, 13));
        g.drawString("DANGER LEVEL", x + 22, y + 128);
        g.setColor(accent);
        g.setFont(font(Font.BOLD, 64));
        String score = String.valueOf(danger);
        g.drawString(score, x + 20, y + 186);
        g.setFont(font(Font.BOLD, 14));
        g.drawString(last.dangerTier(), x + 26 + width(g, score, font(Font.BOLD, 64)), y + 186);

        int bx = x + 22;
        int by = y + 210;
        int bw = w - 44;
        g.setColor(new Color(2, 8, 14));
        g.fillRect(bx, by, bw, 16);
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 45));
        g.fillRect(bx, by, bw, 16);
        g.setColor(accent);
        g.fillRect(bx, by, (int) Math.round(bw * danger / 1000.0), 16);
        g.setColor(new Color(0, 240, 255, 150));
        g.drawRect(bx, by, bw, 16);

        int[] scores = PerfRating.scores(last);
        String[] names = {"硬件", "帧率", "网络", "内存", "负载"};
        g.setFont(font(Font.PLAIN, 11));
        for (int i = 0; i < 5; i++) {
            int ry = y + 250 + i * 20;
            g.setColor(MUTED);
            g.drawString(names[i], x + 22, ry + 11);
            g.setColor(new Color(255, 255, 255, 26));
            g.fillRect(x + 70, ry + 2, 300, 12);
            Color c = scoreColor(scores[i]);
            g.setColor(c);
            g.fillRect(x + 70, ry + 2, (int) Math.round(300 * scores[i] / 100.0), 12);
            g.setColor(TEXT);
            g.drawString(String.valueOf(scores[i]), x + 382, ry + 11);
        }

        g.setColor(new Color(0, 240, 255, 90));
        g.fillRect(x + 22, y + 352, w - 44, 1);
        g.setColor(YELLOW);
        g.setFont(font(Font.BOLD, 13));
        drawFit(g, last.johnny(), x + 22, y + 372, w - 44);
        g.setColor(CYAN);
        g.setFont(font(Font.PLAIN, 11));
        drawFit(g, last.modernComment(), x + 22, y + 392, w - 44);
    }

    static Color dangerColor(int danger) {
        if (danger >= 780) return new Color(255, 50, 60);
        if (danger >= 640) return new Color(255, 145, 55);
        if (danger >= 500) return new Color(249, 248, 113);
        if (danger >= 360) return new Color(140, 255, 120);
        if (danger >= 220) return new Color(0, 240, 255);
        if (danger >= 100) return new Color(168, 178, 194);
        return new Color(248, 250, 255);
    }

    private static Color scoreColor(int score) {
        if (score >= 80) return new Color(140, 255, 120);
        if (score >= 60) return new Color(0, 240, 255);
        if (score >= 40) return new Color(249, 248, 113);
        if (score >= 20) return new Color(255, 150, 70);
        return new Color(255, 60, 100);
    }

    private static String formatTime(long epochMillis) {
        LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault());
        return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private static void centerText(Graphics2D g, String text, int x, int w, int baseline) {
        g.drawString(text, x + (w - width(g, text, g.getFont())) / 2f, baseline);
    }

    private static void drawFit(Graphics2D g, String text, int x, int y, int maxWidth) {
        String value = text == null ? "-" : text;
        while (value.length() > 1 && width(g, value, g.getFont()) > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        g.drawString(value, x, y);
    }

    private static int width(Graphics2D g, String text, Font font) {
        return g.getFontMetrics(font).stringWidth(text);
    }

    private static Font font(int style, int size) {
        Font yahei = new Font("Microsoft YaHei", style, size);
        if (yahei.canDisplay('中') && yahei.canDisplay('义')) {
            return yahei;
        }
        Font simsun = new Font("SimSun", style, size);
        if (simsun.canDisplay('中') && simsun.canDisplay('义')) {
            return simsun;
        }
        return new Font(Font.SANS_SERIF, style, size);
    }
}
