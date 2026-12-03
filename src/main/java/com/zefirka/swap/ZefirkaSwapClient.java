package com.zefirka.swap;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class ZefirkaSwapClient implements ClientModInitializer {

    public static KeyMapping menuKey;

    private static class Task {
        int left;
        final Runnable run;
        Task(int left, Runnable run) { this.left = left; this.run = run; }
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static boolean selfInteract = false;
    private static boolean wasUsingBow = false;

    @Override
    public void onInitializeClient() {
        ZefirkaConfig.get();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("zefirkaswap", "main"));
        // Russian "Б" is physically the comma key
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.zefirkaswap.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_COMMA, category));

        ClientTickEvents.END_CLIENT_TICK.register(ZefirkaSwapClient::onTick);
        UseBlockCallback.EVENT.register(ZefirkaSwapClient::onUseBlock);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("zefirkaswap", "cart_counter"),
                ZefirkaSwapClient::renderCounter);
    }

    // ---------- HUD: TNT minecart counter ----------

    private static void renderCounter(GuiGraphics g, DeltaTracker dt) {
        ZefirkaConfig cfg = ZefirkaConfig.get();
        if (!cfg.enabled || !cfg.showCounter) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;

        int count = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()
                    && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("tnt_minecart")) {
                count += s.getCount();
            }
        }
        int color = count > 0 ? 0xFFFFFFFF : 0xFFFF5555;
        g.drawString(mc.font, "TNT карты: " + count, 6, 30, color, true);
    }

    // ---------- tick ----------

    private static void onTick(Minecraft mc) {
        while (menuKey.consumeClick()) {
            mc.setScreen(new ZefirkaScreen(mc.screen));
        }

        LocalPlayer p = mc.player;
        if (p == null) {
            TASKS.clear();
            wasUsingBow = false;
            return;
        }

        ZefirkaConfig cfg = ZefirkaConfig.get();

        // bow style: when the bow is released -> swap to rails
        boolean usingBow = p.isUsingItem() && p.getUseItem().is(Items.BOW);
        if (wasUsingBow && !usingBow && cfg.enabled && cfg.weapon == ZefirkaConfig.Weapon.BOW) {
            schedule(cfg.delayTicks, () -> select(ZefirkaSwapClient::isRail));
        }
        wasUsingBow = usingBow;

        if (!TASKS.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Task t : TASKS) {
                if (--t.left <= 0) due.add(t);
            }
            TASKS.removeAll(due);
            for (Task t : due) t.run.run();
        }
    }

    // ---------- place events ----------

    private static InteractionResult onUseBlock(net.minecraft.world.entity.player.Player player,
                                                net.minecraft.world.level.Level level,
                                                InteractionHand hand,
                                                BlockHitResult hit) {
        ZefirkaConfig cfg = ZefirkaConfig.get();
        if (selfInteract || !cfg.enabled || hand != InteractionHand.MAIN_HAND
                || !(player instanceof LocalPlayer)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getMainHandItem();

        if (isRail(held)) {
            BlockPos railPos = hit.getBlockPos().relative(hit.getDirection());
            if (cfg.mode == ZefirkaConfig.Mode.FAST) {
                schedule(cfg.delayTicks, () -> placeCart(railPos));
            } else {
                schedule(cfg.delayTicks, () -> select(ZefirkaSwapClient::isCart));
            }
        } else if (isCart(held)) {
            if (cfg.slabSwap) {
                schedule(cfg.delayTicks, () -> select(ZefirkaSwapClient::isSlab));
            }
        }
        return InteractionResult.PASS;
    }

    // ---------- actions ----------

    private static void placeCart(BlockPos railPos) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) return;

        if (!select(ZefirkaSwapClient::isCart)) return;

        BlockHitResult h = new BlockHitResult(Vec3.atCenterOf(railPos), Direction.UP, railPos, false);
        selfInteract = true;
        try {
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, h);
            p.swing(InteractionHand.MAIN_HAND);
        } finally {
            selfInteract = false;
        }

        ZefirkaConfig cfg = ZefirkaConfig.get();
        if (cfg.slabSwap) {
            schedule(cfg.delayTicks, () -> select(ZefirkaSwapClient::isSlab));
        }
    }

    private static boolean select(Predicate<ItemStack> pred) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        for (int i = 0; i < 9; i++) {
            if (pred.test(p.getInventory().getItem(i))) {
                p.getInventory().setSelectedSlot(i);
                return true;
            }
        }
        return false;
    }

    private static void schedule(int ticks, Runnable r) {
        TASKS.add(new Task(Math.max(1, ticks), r));
    }

    // ---------- item checks ----------

    private static boolean isRail(ItemStack s) {
        return !s.isEmpty() && s.is(ItemTags.RAILS);
    }

    private static boolean isSlab(ItemStack s) {
        return !s.isEmpty() && s.is(ItemTags.SLABS);
    }

    private static boolean isCart(ItemStack s) {
        return !s.isEmpty()
                && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("minecart");
    }
}
