package com.megapickaxe;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class MegaPickaxeItem extends Item {
	public MegaPickaxeItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
		long now = System.currentTimeMillis();
		long expiry = stack.getOrDefault(MegaPickaxeMod.EXPIRY_AT, 0L);

		if (expiry == 0L) {
			stack.set(MegaPickaxeMod.EXPIRY_AT, now + MegaPickaxeMod.DEFAULT_LIFETIME_MILLIS);
		} else if (now >= expiry && entity instanceof ServerPlayer player) {
			removeExpiredStacks(player);
		}
	}

	private static void removeExpiredStacks(ServerPlayer player) {
		boolean removed = false;

		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);

			if (stack.getItem() == MegaPickaxeMod.MEGA_PICKAXE) {
				long expiry = stack.getOrDefault(MegaPickaxeMod.EXPIRY_AT, 0L);

				if (expiry != 0L && System.currentTimeMillis() >= expiry) {
					player.getInventory().setItem(i, ItemStack.EMPTY);
					removed = true;
				}
			}
		}

		if (removed) {
			player.displayClientMessage(Component.translatable("item.megapickaxe.mega_pickaxe.expired"), false);
			player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 1.0F, 0.5F);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		long expiry = stack.getOrDefault(MegaPickaxeMod.EXPIRY_AT, 0L);

		if (expiry == 0L) {
			tooltip.accept(Component.translatable("item.megapickaxe.mega_pickaxe.time_fresh").withStyle(ChatFormatting.GOLD));
			return;
		}

		long remaining = expiry - System.currentTimeMillis();

		if (remaining <= 0L) {
			tooltip.accept(Component.translatable("item.megapickaxe.mega_pickaxe.expired").withStyle(ChatFormatting.RED));
		} else {
			tooltip.accept(Component.translatable("item.megapickaxe.mega_pickaxe.time", formatDuration(remaining)).withStyle(ChatFormatting.GOLD));
		}
	}

	public static String formatDuration(long millis) {
		long totalMinutes = millis / 60000L;
		long days = totalMinutes / 1440L;
		long hours = (totalMinutes % 1440L) / 60L;
		long minutes = totalMinutes % 60L;

		if (days > 0L) {
			return days + " j " + hours + " h " + minutes + " min";
		}

		if (hours > 0L) {
			return hours + " h " + minutes + " min";
		}

		return minutes + " min";
	}
}
