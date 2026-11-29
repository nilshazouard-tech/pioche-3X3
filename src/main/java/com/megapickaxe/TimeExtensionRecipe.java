package com.megapickaxe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public class TimeExtensionRecipe extends ShapelessRecipe {
	private final ItemStackTemplate ownResult;
	private final List<Ingredient> ownIngredients;
	private final long bonusMillis;

	public TimeExtensionRecipe(String group, CraftingBookCategory category, ItemStackTemplate result,
			List<Ingredient> ingredients, long bonusMillis) {
		super(
				new Recipe.CommonInfo(true),
				new CraftingRecipe.CraftingBookInfo(category, group),
				result,
				ingredients
		);
		this.ownResult = result;
		this.ownIngredients = ingredients;
		this.bonusMillis = bonusMillis;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		long now = System.currentTimeMillis();
		long remaining = 0L;

		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);

			if (stack.getItem() == MegaPickaxeMod.MEGA_PICKAXE) {
				long expiry = stack.getOrDefault(MegaPickaxeMod.EXPIRY_AT, 0L);

				if (expiry == 0L) {
					remaining += MegaPickaxeMod.DEFAULT_LIFETIME_MILLIS;
				} else {
					remaining += Math.max(0L, expiry - now);
				}
			}
		}

		ItemStack output = this.ownResult.create();
		output.set(MegaPickaxeMod.EXPIRY_AT, now + remaining + this.bonusMillis);
		return output;
	}

	public ItemStackTemplate getResult() {
		return this.ownResult;
	}

	public List<Ingredient> getRecipeIngredients() {
		return this.ownIngredients;
	}

	public long getBonusMillis() {
		return this.bonusMillis;
	}

	public static final class Serializer {
		private static final MapCodec<TimeExtensionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
				instance.group(
						Codec.STRING.optionalFieldOf("group", "").forGetter(ShapelessRecipe::group),
						CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapelessRecipe::category),
						ItemStackTemplate.CODEC.fieldOf("result").forGetter(TimeExtensionRecipe::getResult),
						Codec.list(Ingredient.CODEC, 1, 9).fieldOf("ingredients").forGetter(TimeExtensionRecipe::getRecipeIngredients),
						Codec.LONG.optionalFieldOf("bonus_milliseconds", 0L).forGetter(TimeExtensionRecipe::getBonusMillis)
				).apply(instance, TimeExtensionRecipe::new)
		);

		private static final StreamCodec<RegistryFriendlyByteBuf, TimeExtensionRecipe> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, ShapelessRecipe::group,
				CraftingBookCategory.STREAM_CODEC, ShapelessRecipe::category,
				ItemStackTemplate.STREAM_CODEC, TimeExtensionRecipe::getResult,
				ByteBufCodecs.collection(NonNullList::createWithCapacity, Ingredient.CONTENTS_STREAM_CODEC), TimeExtensionRecipe::getRecipeIngredients,
				ByteBufCodecs.VAR_LONG, TimeExtensionRecipe::getBonusMillis,
				TimeExtensionRecipe::new
		);

		public static final RecipeSerializer<TimeExtensionRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

		private Serializer() {
		}
	}
}
