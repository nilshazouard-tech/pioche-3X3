package com.megapickaxe;

import com.mojang.serialization.Codec;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MegaPickaxeMod implements ModInitializer {
	public static final String MOD_ID = "megapickaxe";
	public static final long DEFAULT_LIFETIME_MILLIS = 24L * 60L * 60L * 1000L;
	public static final long HOUR_MILLIS = 60L * 60L * 1000L;

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final DataComponentType<Long> EXPIRY_AT = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			id("expiry_at"),
			DataComponentType.<Long>builder()
					.persistent(Codec.LONG)
					.networkSynchronized(ByteBufCodecs.VAR_LONG)
					.build()
	);

	private static Item.Properties baseProperties() {
		return new Item.Properties()
				.setId(ResourceKey.create(Registries.ITEM, id("mega_pickaxe")))
				.component(EXPIRY_AT, 0L)
				.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
				.pickaxe(ToolMaterial.NETHERITE, 1.0F, -3.0F)
				.fireResistant()
				.rarity(Rarity.EPIC);
	}

	public static final Item MEGA_PICKAXE = Registry.register(
			BuiltInRegistries.ITEM,
			ResourceKey.create(Registries.ITEM, id("mega_pickaxe")),
			new MegaPickaxeItem(baseProperties())
	);

	public static final TimeExtensionRecipe.Serializer EXTEND_TIME_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			id("extend_time"),
			new TimeExtensionRecipe.Serializer()
	);

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entries -> entries.accept(MEGA_PICKAXE));

		PlayerBlockBreakEvents.AFTER.register(MegaPickaxeMod::afterBlockBreak);

		LOGGER.info("Pioche Colossale initialisee !");
	}

	private static void afterBlockBreak(Level level, Player player, BlockPos pos,
			BlockState state, @Nullable BlockEntity blockEntity) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}

		if (!player.getMainHandItem().is(MEGA_PICKAXE)) {
			return;
		}

		if (player.isShiftKeyDown()) {
			return;
		}

		Direction face = getBreakFace(player, pos);

		if (face == null) {
			return;
		}

		breakAround(serverLevel, player, pos, face.getAxis(), player.getMainHandItem());
	}

	private static void breakAround(ServerLevel level, Player player, BlockPos pos,
			Direction.Axis axis, ItemStack tool) {
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				if (a == 0 && b == 0) {
					continue;
				}

				BlockPos target = offset(pos, axis, a, b);
				BlockState targetState = level.getBlockState(target);

				if (targetState.isAir() || targetState.liquid()) {
					continue;
				}

				if (targetState.getDestroySpeed(level, target) < 0.0F) {
					continue;
				}

				BlockEntity targetEntity = level.getBlockEntity(target);
				targetState.spawnAfterBreak(level, target, ItemStack.EMPTY, true);
				Block.dropResources(targetState, level, target, targetEntity, player, tool);
				level.destroyBlock(target, false, player, 512);
			}
		}
	}

	private static BlockPos offset(BlockPos pos, Direction.Axis axis, int a, int b) {
		return switch (axis) {
			case X -> pos.offset(0, a, b);
			case Y -> pos.offset(a, 0, b);
			case Z -> pos.offset(a, b, 0);
		};
	}

	private static Direction getBreakFace(Player player, BlockPos pos) {
		Vec3 center = Vec3.atCenterOf(pos);
		Vec3 diff = player.getEyePosition().subtract(center);
		double ax = Math.abs(diff.x);
		double ay = Math.abs(diff.y);
		double az = Math.abs(diff.z);

		if (ay >= ax && ay >= az) {
			return diff.y > 0.0 ? Direction.UP : Direction.DOWN;
		}

		if (ax >= az) {
			return diff.x > 0.0 ? Direction.EAST : Direction.WEST;
		}

		return diff.z > 0.0 ? Direction.SOUTH : Direction.NORTH;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
