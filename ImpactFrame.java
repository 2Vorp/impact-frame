package com.tobiasz.impactframe;

import java.util.List;
import java.util.Random;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tobiasz.impactframe.Settings.Option;

public class ImpactFrame implements ClientModInitializer {
    private static final String[] THEMES = {"mono", "red", "blue", "purple"};
    private static final int[] PAPER = {0xFFFFFF, 0xD90A0F, 0xD9F2FF, 0xEDD9FF};
    private static final int[] INK = {0x000000, 0x000000, 0x050D40, 0x210038};

    private static long hitTime = -100_000;
    private static String effect = ""; // shader that is on right now
    private static LivingEntity watched; // waiting to see if this one dies
    private static long watchUntil;
    private static long spearUntil;

    @Override
    public void onInitializeClient() {
        Settings.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("impactframe", "main"));
        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.impactframe.menu", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_O, category));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && !player.isSpectator()
                    && entity instanceof LivingEntity target && !target.isDeadOrDying()) {
                onAttack(player, player.getItemInHand(hand), target);
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new SettingsScreen());
            }
            if (watched != null) {
                if (System.currentTimeMillis() > watchUntil) {
                    watched = null;
                } else if (watched.isDeadOrDying()) {
                    watched = null;
                    trigger();
                }
            }
            checkSpear(client);
            updateShader();
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("impactframe", "flash"),
                (graphics, delta) -> draw(graphics));
    }

    private static void onAttack(Player player, ItemStack weapon, LivingEntity target) {
        Option kind = weapon.is(ItemTags.SWORDS) ? Option.SWORD
                : weapon.is(Items.MACE) ? Option.MACE
                : weapon.is(ItemTags.AXES) ? Option.AXE
                : Option.OTHER;
        if (weapon.is(ItemTags.SPEARS)) return; // handled by checkSpear
        int mode = kind.index(); // 0 off, 1 all, 2 crits, 3 kills
        boolean charged = player.getAttackStrengthScale(0.5f) >= 0.9f;

        if (mode == 3) {
            watched = target;
            watchUntil = System.currentTimeMillis() + 1000;
        } else if (charged && (mode == 1 || (mode == 2 && isCritical(player)))) {
            trigger();
        }
    }

    // Spear jabs and charges don't use the normal attack event,
    // so look for a mob in front of you that has just been hurt
    private static void checkSpear(Minecraft mc) {
        Player player = mc.player;
        int mode = Option.SPEAR.index(); // 0 off, 1 all, 2 kills
        if (player == null || mc.level == null || mode == 0) return;
        if (!player.getMainHandItem().is(ItemTags.SPEARS)) return;
        // remember the attack for a moment, the hurt arrives a bit later
        if (mc.options.keyAttack.isDown() || player.isUsingItem()) {
            spearUntil = System.currentTimeMillis() + 500;
        }
        if (System.currentTimeMillis() > spearUntil) return;

        for (LivingEntity target : mc.level.getEntitiesOfClass(
                LivingEntity.class, player.getBoundingBox().inflate(7))) {
            if (target == player || target.hurtTime < 9) continue;
            var toTarget = target.getBoundingBox().getCenter()
                    .subtract(player.getEyePosition()).normalize();
            if (toTarget.dot(player.getLookAngle()) < 0.85) continue;

            if (mode == 1) {
                trigger();
            } else {
                watched = target;
                watchUntil = System.currentTimeMillis() + 1000;
            }
            return;
        }
    }

    private static void trigger() {
        long now = System.currentTimeMillis();
        // never more often than the cooldown, to limit rapid flashing
        long wait = Math.max(Option.COOLDOWN.number(), Option.DURATION.number() + 250);
        if (now - hitTime >= wait) hitTime = now;
    }

    // Used by the Test button: aim at a mob before opening the menu
    public static void test() {
        trigger();
    }

    private static boolean isCritical(Player player) {
        return player.fallDistance > 0 && !player.onGround() && !player.onClimbable()
                && !player.isInWater() && !player.isPassenger() && !player.isSprinting()
                && !player.hasEffect(MobEffects.BLINDNESS);
    }

    // 1 = second half with swapped colours
    private static int half(long age) {
        return Option.INVERT.index() == 1 && age >= Option.DURATION.number() / 2 ? 1 : 0;
    }

    private static void updateShader() {
        long age = System.currentTimeMillis() - hitTime;
        String next = "";
        if (Option.SILHOUETTE.index() == 1 && age < Option.DURATION.number()) {
            next = THEMES[Option.STYLE.index()] + "_" + Option.OUTLINE.index() + "_" + half(age);
        }
        Minecraft mc = Minecraft.getInstance();
        if (next.equals(effect) || mc.player == null) return;
        effect = next;
        mc.player.setActivePostEffects(next.isEmpty() ? List.of()
                : List.of(Identifier.fromNamespaceAndPath("impactframe", next)));
    }

    private static void draw(GuiGraphicsExtractor g) {
        updateShader();
        long age = System.currentTimeMillis() - hitTime;
        int duration = Option.DURATION.number();
        int fade = Option.FADE.number();
        if (age >= duration + fade) return;

        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        int style = Option.STYLE.index();

        int color;
        if (age < duration) {
            color = 0xFF000000 | (half(age) == 0 ? INK[style] : PAPER[style]);
        } else {
            int alpha = (int) (255 * (duration + fade - age) / fade);
            color = (alpha << 24) | PAPER[style];
        }

        Random random = new Random(hitTime + half(age));
        float radius = (float) Math.hypot(w, h) / 2f;
        float gap = new float[] {0.15f, 0.3f, 0.45f}[Option.GAP.index()];
        int thick = new int[] {2, 5, 9, 16}[Option.THICKNESS.index()];

        for (int i = 0; i < Option.LINES.number(); i++) {
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            int start = (int) (radius * (gap + random.nextFloat() * 0.35f));
            int thickness = 1 + random.nextInt(thick);
            int step = Math.max(1, ((int) radius - start) / 8);

            g.pose().pushMatrix();
            g.pose().translate(w / 2f, h / 2f);
            g.pose().rotate(angle);
            for (int s = 0; s < 8; s++) {
                int half = Math.max(1, thickness * (s + 1) / 8);
                int x = start + s * step;
                g.fill(x, -half, x + step + 1, half, color);
            }
            g.pose().popMatrix();
        }
    }
}
