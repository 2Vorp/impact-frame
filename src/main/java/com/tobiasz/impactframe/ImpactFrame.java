package com.tobiasz.impactframe;

import java.util.Random;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ImpactFrame implements ClientModInitializer {
    // Tweak these to change the look (times in milliseconds)
    private static final long WHITE_MS = 70;
    private static final long BLACK_MS = 140;
    private static final long END_MS = 300;
    private static final long COOLDOWN_MS = 400; // limits rapid flashing
    private static final int LINES = 70;

    private static long hitTime = -10_000;
    private static long seed;

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && !player.isSpectator()
                    && entity instanceof LivingEntity
                    && player.getAttackStrengthScale(0.5f) >= 0.9f) {
                ItemStack weapon = player.getItemInHand(hand);
                long now = System.currentTimeMillis();
                if ((weapon.is(ItemTags.SWORDS) || weapon.is(Items.MACE))
                        && now - hitTime >= COOLDOWN_MS) {
                    hitTime = now;
                    seed = now;
                }
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("impactframe", "flash"),
                (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - hitTime;
        if (age > END_MS) return;

        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int lineColor;

        if (age < WHITE_MS) {            // frame 1: white, black lines
            g.fill(0, 0, w, h, 0xE6FFFFFF);
            lineColor = 0xFF000000;
        } else if (age < BLACK_MS) {     // frame 2: black, white lines
            g.fill(0, 0, w, h, 0xD9000000);
            lineColor = 0xFFFFFFFF;
        } else {                         // lines fade over the game
            int alpha = (int) (255 * (END_MS - age) / (END_MS - BLACK_MS));
            lineColor = (alpha << 24) | 0xFFFFFF;
        }

        // Same seed during one frame, new pattern on the next
        Random random = new Random(seed + (age < WHITE_MS ? 0 : 1));
        float radius = (float) Math.hypot(w, h) / 2f;

        for (int i = 0; i < LINES; i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            int start = (int) (radius * (0.18f + random.nextFloat() * 0.35f));
            int thickness = 2 + random.nextInt(7);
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
