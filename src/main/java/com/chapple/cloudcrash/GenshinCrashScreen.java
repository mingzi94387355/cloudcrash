package com.chapple.cloudcrash;

import net.minecraft.ChatFormatting;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 崩溃报错界面。
 *
 * <p>和原版崩溃不一样：这里**不会关闭游戏**，只是把 "Never gonna give you up..."
 * 摆在屏幕上（完整崩溃报告照样写进 {@code crash-reports/} 和日志），
 * 然后原神在后台启动。</p>
 */
public final class GenshinCrashScreen extends Screen {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final Component TITLE =
            Component.literal("Never gonna give you up...").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);

    private final String reason;
    private MultiLineLabel body;

    public GenshinCrashScreen(String reason) {
        super(TITLE);
        this.reason = reason;
    }

    @Override
    protected void init() {
        LOGGER.info("[Cloud Crash] 报错界面已显示：{}（游戏保持运行）", TITLE.getString());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Never gonna let you down,").withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("Never gonna run around and desert you...").withStyle(ChatFormatting.GOLD));
        lines.add(Component.empty());
        lines.add(Component.literal(this.reason).withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal("游戏没有关闭 —— 因为原神更重要。").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("顺便用浏览器放了一首歌，请欣赏。").withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());
        lines.add(Component.literal("完整崩溃报告已写入 crash-reports/，也打印在 logs/latest.log 里。")
                .withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.empty());
        lines.add(Component.literal("原神，启动！").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));

        MutableComponent text = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                text.append(Component.literal("\n"));
            }
            text.append(lines.get(i));
        }
        this.body = MultiLineLabel.create(this.font, text, Math.max(120, this.width - 80));

        int buttonWidth = 160;
        int y = this.height - 44;
        this.addRenderableWidget(Button.builder(Component.literal("原神，启动！"), button ->
                        GenshinTakeover.runAsync("Cloud Crash - launch", GenshinTakeover::launchGenshinNow))
                .bounds(this.width / 2 - buttonWidth - 5, y, buttonWidth, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("崩溃游戏"), button -> crashNow())
                .bounds(this.width / 2 + 5, y, buttonWidth, 20)
                .build(builder -> new RedButton(builder)));
    }

    /** 真的把游戏崩掉：写崩溃报告 + 退出（走原版崩溃流程）。 */
    private void crashNow() {
        LOGGER.info("[Cloud Crash] 你按下了“崩溃游戏”按钮，那就崩了");
        Minecraft.crash(CrashReport.forThrowable(
                new GenshinTakeover.CloudCrashException("你按下了“崩溃游戏”按钮"),
                "Cloud Crash（手动崩溃）"));
    }

    /** 文字是红色的普通按钮 —— 原版按钮会把文字画成白色，所以得自己重画一遍。 */
    private static final class RedButton extends Button {

        private RedButton(Builder builder) {
            super(builder);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            super.renderString(graphics, font, 0xFF5555);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, TITLE, this.width / 2, 34, 0xFF5555);
        if (this.body != null) {
            this.body.renderCentered(graphics, this.width / 2, 64);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** 别让玩家按 Esc 就把报错关掉。 */
    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
