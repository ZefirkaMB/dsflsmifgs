package com.zefirka.swap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ZefirkaScreen extends Screen {

    private final Screen parent;

    public ZefirkaScreen(Screen parent) {
        super(Component.literal("ZefirkaSwap"));
        this.parent = parent;
    }

    private static Component onOff(boolean v) {
        return Component.literal(v ? "ВКЛ" : "ВЫКЛ");
    }

    @Override
    protected void init() {
        ZefirkaConfig cfg = ZefirkaConfig.get();
        int cx = this.width / 2;
        int y = this.height / 4;
        int w = 200;

        addRenderableWidget(Button.builder(Component.literal("Мод: ").append(onOff(cfg.enabled)), b -> {
            cfg.enabled = !cfg.enabled;
            b.setMessage(Component.literal("Мод: ").append(onOff(cfg.enabled)));
        }).bounds(cx - w / 2, y, w, 20).build());

        addRenderableWidget(Button.builder(modeText(cfg), b -> {
            cfg.mode = cfg.mode == ZefirkaConfig.Mode.FAST ? ZefirkaConfig.Mode.NORMAL : ZefirkaConfig.Mode.FAST;
            b.setMessage(modeText(cfg));
        }).bounds(cx - w / 2, y + 26, w, 20).build());

        addRenderableWidget(Button.builder(weaponText(cfg), b -> {
            cfg.weapon = cfg.weapon == ZefirkaConfig.Weapon.CROSSBOW ? ZefirkaConfig.Weapon.BOW : ZefirkaConfig.Weapon.CROSSBOW;
            b.setMessage(weaponText(cfg));
        }).bounds(cx - w / 2, y + 52, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Полублок свап: ").append(onOff(cfg.slabSwap)), b -> {
            cfg.slabSwap = !cfg.slabSwap;
            b.setMessage(Component.literal("Полублок свап: ").append(onOff(cfg.slabSwap)));
        }).bounds(cx - w / 2, y + 78, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Счётчик TNT карт: ").append(onOff(cfg.showCounter)), b -> {
            cfg.showCounter = !cfg.showCounter;
            b.setMessage(Component.literal("Счётчик TNT карт: ").append(onOff(cfg.showCounter)));
        }).bounds(cx - w / 2, y + 104, w, 20).build());

        // delay: [-]  text  [+]
        final Button[] delayBtn = new Button[1];
        addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            cfg.delayTicks = Math.max(1, cfg.delayTicks - 1);
            delayBtn[0].setMessage(delayText(cfg));
        }).bounds(cx - w / 2, y + 130, 30, 20).build());

        delayBtn[0] = addRenderableWidget(Button.builder(delayText(cfg), b -> { })
                .bounds(cx - w / 2 + 34, y + 130, w - 68, 20).build());

        addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            cfg.delayTicks = Math.min(20, cfg.delayTicks + 1);
            delayBtn[0].setMessage(delayText(cfg));
        }).bounds(cx + w / 2 - 30, y + 130, 30, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(cx - w / 2, y + 166, w, 20).build());
    }

    private static Component modeText(ZefirkaConfig cfg) {
        return Component.literal("Режим: " + (cfg.mode == ZefirkaConfig.Mode.FAST ? "Быстрый" : "Обычный"));
    }

    private static Component weaponText(ZefirkaConfig cfg) {
        return Component.literal("Тип карт пвп: " + (cfg.weapon == ZefirkaConfig.Weapon.CROSSBOW ? "Арбалет" : "Лук"));
    }

    private static Component delayText(ZefirkaConfig cfg) {
        return Component.literal("Задержка: " + cfg.delayTicks + " тик.");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFD700);
    }

    @Override
    public void onClose() {
        ZefirkaConfig.save();
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }
}
