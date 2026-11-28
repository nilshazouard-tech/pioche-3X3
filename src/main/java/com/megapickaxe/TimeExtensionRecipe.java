package com.megapickaxe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public class TimeExtensionRecipe extends ShapelessRecipe {
	private final ItemStack ownResult;
	private final List<Ingredient> ownIngredients;
	private final long bonusMillis;

	public TimeExtensionRecipe(String group, CraftingBookCategory category, ItemStack result,
			List<Ingredient> ingredients, long bonusMillis) {
		super(group, category, result, ingredients);
		this.ownResult = result.copy();
		this.ownIngredients = ingredients;
		this.bonusMillis = bonusMillis;
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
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

		ItemStack output = this.ownResult.copy();
		output.set(MegaPickaxeMod.EXPIRY_AT, now + remaining + this.bonusMillis);
		return output;
	}

	public ItemStack getResult() {
		return this.ownResult;
	}

	public List<Ingredient> getRecipeIngredients() {
		return this.ownIngredients;
	}

	public long getBonusMillis() {
		return this.bonusMillis;
	}

	public static class Serializer implements RecipeSerializer<TimeExtensionRecipe> {
		private static final MapCodec<TimeExtensionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
				instance.group(
						Codec.STRING.optionalFieldOf("group", "").forGetter(ShapelessRecipe::group),
						CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(ShapelessRecipe::category),
						ItemStack.CODEC.fieldOf("result").forGetter(TimeExtensionRecipe::getResult),
						Codec.list(Ingredient.CODEC, 1, 9).fieldOf("ingredients").forGetter(TimeExtensionRecipe::getRecipeIngredients),
						Codec.LONG.optionalFieldOf("bonus_milliseconds", 0L).forGetter(TimeExtensionRecipe::getBonusMillis)
				).apply(instance, TimeExtensionRecipe::new)
		);

		private static final StreamCodec<RegistryFriendlyByteBuf, TimeExtensionRecipe> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, ShapelessRecipe::group,
				CraftingBookCategory.STREAM_CODEC, ShapelessRecipe::category,
				ItemStack.STREAM_CODEC, TimeExtensionRecipe::getResult,
				ByteBufCodecs.collection(NonNullList::createWithCapacity, Ingredient.CONTENTS_STREAM_CODEC), TimeExtensionRecipe::getRecipeIngredients,
				ByteBufCodecs.VAR_LONG, TimeExtensionRecipe::getBonusMillis,
				TimeExtensionRecipe::new
		);

		@Override
		public MapCodec<TimeExtensionRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, TimeExtensionRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
