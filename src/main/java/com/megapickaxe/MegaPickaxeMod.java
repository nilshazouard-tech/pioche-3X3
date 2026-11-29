package com.megapickaxe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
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

	public static final RecipeSerializer<TimeExtensionRecipe> EXTEND_TIME_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			id("extend_time"),
			TimeExtensionRecipe.Serializer.SERIALIZER
	);

	public record Decoration(String id, Item template, Item material) {
	}

	public static final List<Decoration> DECORATIONS = List.of(
			decoration("rubis", Items.REDSTONE),
			decoration("saphir", Items.LAPIS_LAZULI),
			decoration("emeraude", Items.EMERALD),
			decoration("soleil", Items.GOLD_INGOT),
			decoration("amethyste", Items.AMETHYST_SHARD),
			decoration("ombre", Items.OBSIDIAN)
	);

	private static Decoration decoration(String name, Item material) {
		Item template = Registry.register(
				BuiltInRegistries.ITEM,
				ResourceKey.create(Registries.ITEM, id("deco_" + name)),
				new SmithingTemplateItem(
						Component.translatable("megapickaxe.template.applies_to"),
						Component.translatable("megapickaxe.template.ingredients"),
						Component.translatable("megapickaxe.template.base_slot"),
						Component.translatable("megapickaxe.template.addition_slot"),
						List.of(Identifier.withDefaultNamespace("container/slot/smithing_template_netherite_upgrade")),
						List.of(Identifier.withDefaultNamespace("container/slot/smithing_template_netherite_upgrade")),
						new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id("deco_" + name))).fireResistant()
				)
		);
		return new Decoration(name, template, material);
	}

	public static final RecipeSerializer<DecorationSmithingRecipe> APPLY_DECORATION_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			id("apply_decoration"),
			DecorationSmithingRecipe.Serializer.SERIALIZER
	);

	@Override
	public void onInitialize() {
		CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
																																	Identifier.withDefaultNamespace("tools_and_utilities")))
				.register(output -> output.accept(new ItemStack(MEGA_PICKAXE),
						CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));

		PlayerBlockBreakEvents.AFTER.register(MegaPickaxeMod::afterBlockBreak);

		if (Boolean.getBoolean("megapickaxe.selftest") || Boolean.parseBoolean(System.getenv().getOrDefault("MEGAPICKAXE_SELFTEST", "false"))) {
			ServerLifecycleEvents.SERVER_STARTED.register(server -> runDebugTests(server));
		}

		registerDebugCommand();

		LOGGER.info("Pioche Colossale initialisee !");
	}

	private static void registerDebugCommand() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("megapickaxe_debug")
						.requires(source -> source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
						.executes(context -> {
							runDebugTests(context.getSource().getServer());
							context.getSource().sendSuccess(
									() -> Component.literal("Diagnostic termine, regarde la console du serveur."), false);
							return 1;
						}))
		);
	}

	private static void runDebugTests(net.minecraft.server.MinecraftServer server) {
		ServerLevel level = server.overworld();
		RecipeManager recipes = server.getRecipeManager();

		List<ItemStack> craftInput = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			craftInput.add(new ItemStack(Items.NETHERITE_PICKAXE));
		}

		debugTest(level, recipes, "9 pioches netherite", craftInput, 3, 3);
		debugTest(level, recipes, "pioche + lingot",
				List.of(new ItemStack(MEGA_PICKAXE), new ItemStack(Items.NETHERITE_INGOT)), 2, 1);
		debugTest(level, recipes, "pioche + fragment",
				List.of(new ItemStack(MEGA_PICKAXE), new ItemStack(Items.NETHERITE_SCRAP)), 2, 1);

		for (Decoration decoration : DECORATIONS) {
			debugDecorationTest(level, recipes, decoration);
		}

		LOGGER.info("[megapickaxe] Diagnostic termine.");
	}

	private static void debugTest(ServerLevel level, RecipeManager recipes, String label,
			List<ItemStack> items, int width, int height) {
		CraftingInput input = CraftingInput.of(width, height, new ArrayList<>(items));
		Optional<RecipeHolder<CraftingRecipe>> found = recipes.getRecipeFor(RecipeType.CRAFTING, input, level);
		String result = found.map(holder -> holder.id().toString()).orElse("AUCUNE recette trouvee !");

		if (found.isPresent() && found.get().value() instanceof TimeExtensionRecipe extensionRecipe) {
			ItemStack output = extensionRecipe.assemble(input);
			long expiry = output.getOrDefault(EXPIRY_AT, 0L);
			long remainingHours = Math.max(0L, expiry - System.currentTimeMillis()) / (60L * 60L * 1000L);
			result += " | temps restant resultat : " + remainingHours + " h";
		}

		LOGGER.info("[megapickaxe] Test craft [{}] -> {}", label, result);
	}

	private static void debugDecorationTest(ServerLevel level, RecipeManager recipes, Decoration decoration) {
		SmithingRecipeInput input = new SmithingRecipeInput(
				new ItemStack(decoration.template()),
				new ItemStack(MEGA_PICKAXE),
				new ItemStack(decoration.material())
		);
		Optional<RecipeHolder<SmithingRecipe>> found = recipes.getRecipeFor(RecipeType.SMITHING, input, level);
		String result = found.map(holder -> holder.id().toString()).orElse("AUCUNE recette trouvee !");

		if (found.isPresent()) {
			ItemStack output = found.get().value().assemble(input);
			CustomModelData customModelData = output.get(DataComponents.CUSTOM_MODEL_DATA);
			result += " | decoration : " + (customModelData != null ? customModelData.getString(0) : "aucune");
		}

		LOGGER.info("[megapickaxe] Test deco [{}] -> {}", decoration.id(), result);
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
