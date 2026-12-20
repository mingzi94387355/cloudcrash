package com.chapple.cloudcrash;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/**
 * 崩溃报错界面。
 *
 * <p>和原版崩溃不一样：这里**不会关闭游戏**，只是把 "Never gonna give you up..."
 * 摆在屏幕上（完整崩溃报告照样写进 {@code crash-reports/} 和日志），
 * 然后云原神在后台启动。</p>
 */
public final class GenshinCrashScreen extends Screen {

    public static final Text TITLE = Text.literal("Never gonna give you up...")
            .formatted(Formatting.RED, Formatting.BOLD);

    private final String reason;
    private final List<Text> lines = new ArrayList<>();

    public GenshinCrashScreen(String reason) {
        super(TITLE);
        this.reason = reason;
    }

    @Override
    protected void init() {
        CloudCrash.LOGGER.info("[Cloud Crash] 报错界面已显示：{}（游戏保持运行）", TITLE.getString());

        lines.clear();
        lines.add(Text.literal("Never gonna let you down,").formatted(Formatting.GOLD));
        lines.add(Text.literal("Never gonna run around and desert you...").formatted(Formatting.GOLD));
        lines.add(Text.empty());
        lines.add(Text.literal(this.reason).formatted(Formatting.WHITE));
        lines.add(Text.literal("游戏没有关闭 —— 因为原神更重要。").formatted(Formatting.GRAY));
        lines.add(Text.literal("顺便用浏览器放了一首歌，请欣赏。").formatted(Formatting.GRAY));
        lines.add(Text.empty());
        lines.add(Text.literal("完整崩溃报告已写入 crash-reports/，也打印在 logs/latest.log 里。")
                .formatted(Formatting.DARK_GRAY));
        lines.add(Text.empty());
        lines.add(Text.literal("原神，启动！").formatted(Formatting.AQUA, Formatting.BOLD));

        int buttonWidth = 160;
        int y = this.height - 44;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("原神，启动！"), button ->
                        GenshinTakeover.runAsync("Cloud Crash - launch", GenshinTakeover::launchGenshinNow))
                .dimensions(this.width / 2 - buttonWidth - 5, y, buttonWidth, 20)
                .build());
        this.addDrawableChild(new RedButton(this.width / 2 + 5, y, buttonWidth, 20,
                Text.literal("崩溃游戏"), button -> crashNow()));
    }

    /** 真的把游戏崩掉：在 tick 里抛异常，客户端会写崩溃报告然后退出。 */
    private void crashNow() {
        CloudCrash.LOGGER.info("[Cloud Crash] 你按下了“崩溃游戏”按钮，那就崩了");
        throw new GenshinTakeover.CloudCrashException("你按下了“崩溃游戏”按钮");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, TITLE, this.width / 2, 34, 0xFF5555);

        int y = 64;
        for (Text line : lines) {
            context.drawCenteredTextWithShadow(this.textRenderer, line, this.width / 2, y, 0xFFFFFF);
            y += 11;
        }
    }

    /** 别让玩家按 Esc 就把报错关掉。 */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** 文字是红色的普通按钮 —— 原版按钮会把文字画成白色，所以得自己重画一遍。 */
    private static final class RedButton extends ButtonWidget {

        private RedButton(int x, int y, int width, int height, Text message, PressAction onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION_SUPPLIER);
        }

        @Override
        public void drawMessage(DrawContext context, TextRenderer textRenderer, int color) {
            this.drawScrollableText(context, textRenderer, 2, 0xFF5555);
        }
    }
}
