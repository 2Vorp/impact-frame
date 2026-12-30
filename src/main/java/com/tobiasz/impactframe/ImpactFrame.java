package com.tobiasz.impactframe;

import java.util.List;
import java.util.Random;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ImpactFrame implements ClientModInitializer {
    private static final long FADE_MS = 150; // speed lines fading out
    private static final int LINES = 110;

    private static long hitTime = -10_000;
    private static long seed;
    private static int phase; // 0 = off, 1 = ink, 2 = inverted ink

    @Override
    public void onInitializeClient() {
        Settings.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("impactframe", "main"));
        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.impactframe.menu", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_O, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new SettingsScreen());
            }
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && !player.isSpectator()
                    && entity instanceof LivingEntity
                    && player.getAttackStrengthScale(0.5f) >= 0.9f) {
                ItemStack weapon = player.getItemInHand(hand);
                Settings.Mode mode = weapon.is(ItemTags.SWORDS) ? Settings.sword
                        : weapon.is(Items.MACE) ? Settings.mace
                        : weapon.is(ItemTags.AXES) ? Settings.axe
                        : Settings.Mode.OFF;
                long now = System.currentTimeMillis();
                // never more often than this, to limit rapid flashing
                long cooldown = Math.max(400, Settings.duration + 250);
                if ((mode == Settings.Mode.ALL || (mode == Settings.Mode.CRIT && isCritical(player)))
                        && now - hitTime >= cooldown) {
                    hitTime = now;
                    seed = now;
                }
            }
            return InteractionResult.PASS;
        });

        // Safety net so the shader still switches off with the HUD hidden
        ClientTickEvents.END_CLIENT_TICK.register(client -> updateShader());

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("impactframe", "flash"),
                (graphics, delta) -> draw(graphics));
    }

    // Same conditions the game uses for a critical hit
    private static boolean isCritical(Player player) {
        return player.fallDistance > 0 && !player.onGround() && !player.onClimbable()
                && !player.isInWater() && !player.isPassenger() && !player.isSprinting()
                && !player.hasEffect(MobEffects.BLINDNESS);
    }

    private static void updateShader() {
        long age = System.currentTimeMillis() - hitTime;
        int next = age < Settings.duration / 2 ? 1 : age < Settings.duration ? 2 : 0;
        Minecraft mc = Minecraft.getInstance();
        if (next == phase || mc.player == null) return;
        phase = next;
        mc.player.setActivePostEffects(next == 0 ? List.of() : List.of(
                Identifier.fromNamespaceAndPath("impactframe", next == 1 ? "ink" : "ink_inv")));
    }

    private static void draw(GuiGraphicsExtractor g) {
        updateShader();
        long age = System.currentTimeMillis() - hitTime;
        if (age > Settings.duration + FADE_MS) return;

        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int lineColor;

        if (age < Settings.duration / 2) {            // frame 1: black lines
            lineColor = 0xFF000000;
        } else if (age < Settings.duration) {     // frame 2: white lines
            lineColor = 0xFFFFFFFF;
        } else {                         // lines fade over the game
            int alpha = (int) (255 * (Settings.duration + FADE_MS - age) / FADE_MS);
            lineColor = (alpha << 24) | 0xFFFFFF;
        }

        // Same seed during one frame, new pattern on the next
        Random random = new Random(seed + (age < Settings.duration / 2 ? 0 : 1));
        float radius = (float) Math.hypot(w, h) / 2f;

        for (int i = 0; i < LINES; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            int start = (int) (radius * (0.45f + random.nextFloat() * 0.35f));
            int thickness = 1 + random.nextInt(5);
            int step = Math.max(1, ((int) radius - start) / 8);

            g.pose().pushMatrix();
            g.pose().translate(w / 2f, h / 2f);
            g.pose().rotate(angle);
            // 8 segments that get thicker outwards = a tapered speed line
            for (int s = 0; s < 8; s++) {
                int half = Math.max(1, thickness * (s + 1) / 8);
                int x = start + s * step;
                g.fill(x, -half, x + step + 1, half, lineColor);
            }
            g.pose().popMatrix();
        }
    }
}
