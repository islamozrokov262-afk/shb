package ru.shieldbreaker;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class ShieldBreakerManager {
    private static int restoreUseKeyTicks = 0;

    public static void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        // Восстановление useKey
        if (restoreUseKeyTicks > 0) {
            restoreUseKeyTicks--;
            if (restoreUseKeyTicks == 0) {
                mc.options.useKey.setPressed(true);
            }
        }

        ShieldBreakerConfig cfg = ShieldBreakerConfig.get();
        if (!cfg.enabled) return;

        LivingEntity target = findShieldTarget(mc);
        if (target == null) return;

        // Отжимаем свой щит
        if (cfg.unpressShield
                && mc.player.isUsingItem()
                && mc.player.getActiveItem().getItem() == Items.SHIELD
                && mc.options.useKey.isPressed()) {
            mc.interactionManager.stopUsingItem(mc.player);
            mc.options.useKey.setPressed(false);
            restoreUseKeyTicks = 1;
        }

        // Ломаем щит
        if (cfg.breakShield) {
            tryBreakShield(mc, target);
        }
    }

    private static LivingEntity findShieldTarget(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        ShieldBreakerConfig cfg = ShieldBreakerConfig.get();

        double maxDistSq = (double) cfg.maxDistance * cfg.maxDistance;
        double cosFov = Math.cos(Math.toRadians(cfg.fov / 2.0));
        Vec3d lookVec = player.getRotationVec(1.0f).normalize();

        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;

        for (PlayerEntity pe : mc.world.getPlayers()) {
            if (pe == player) continue;
            if (!pe.isAlive() || pe.isSpectator()) continue;
            if (pe.getActiveItem().getItem() != Items.SHIELD) continue;
            if (!isActiveItemStackBlocking(pe, 2)) continue;

            double distSq = player.getEntityPos().squaredDistanceTo(pe.getEntityPos());
            if (distSq > maxDistSq) continue;

            Vec3d dir = pe.getEntityPos().subtract(player.getEntityPos()).normalize();
            if (lookVec.dotProduct(dir) < cosFov) continue;

            // Угол щита цели (<= 110°, как в AttackAura)
            double dot = pe.getRotationVec(1.0f).normalize()
                    .dotProduct(player.getEntityPos().subtract(pe.getEntityPos()).normalize());
            double angle = Math.toDegrees(Math.acos(MathHelper.clamp(dot, -1.0, 1.0)));
            if (angle > 110.0) continue;

            if (distSq < bestDist) {
                bestDist = distSq;
                best = pe;
            }
        }
        return best;
    }

    private static boolean isActiveItemStackBlocking(LivingEntity entity, int ticks) {
        if (!entity.isUsingItem()) return false;
        ItemStack stack = entity.getActiveItem();
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item.getUseAction(stack) == UseAction.BLOCK
                && item.getMaxUseTime(stack, entity) - entity.getItemUseTimeLeft() >= ticks;
    }

    private static void tryBreakShield(MinecraftClient mc, LivingEntity target) {
        ClientPlayerEntity player = mc.player;
        ClientPlayerInteractionManager im = mc.interactionManager;
        if (im == null) return;

        int axeSlot = findAxeSlot(player);
        if (axeSlot == -1) return;

        int syncId = player.currentScreenHandler.syncId;
        int originalSelected = player.getInventory().getSelectedSlot();
        boolean wasSprinting = player.isSprinting();

        if (wasSprinting) {
            player.networkHandler.sendPacket(new ClientCommandC2SPacket(
                    player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
            player.setSprinting(false);
        }

        // Свап топора
        int hotbarSlot = originalSelected;
        if (axeSlot >= 9) {
            im.clickSlot(syncId, axeSlot, hotbarSlot, SlotActionType.SWAP, player);
        } else {
            hotbarSlot = axeSlot;
        }

        player.getInventory().setSelectedSlot(hotbarSlot);
        player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(hotbarSlot));

        // Удар
        im.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);

        // Возврат
        if (axeSlot >= 9) {
            im.clickSlot(syncId, axeSlot, hotbarSlot, SlotActionType.SWAP, player);
        }
        player.getInventory().setSelectedSlot(originalSelected);
        player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(originalSelected));

        if (wasSprinting) {
            player.networkHandler.sendPacket(new ClientCommandC2SPacket(
                    player, ClientCommandC2SPacket.Mode.START_SPRINTING));
            player.setSprinting(true);
        }
    }

    private static int findAxeSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) return i;
        }
        return -1;
    }
}
