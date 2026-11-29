package com.megapickaxe;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

public class DecorationSmithingRecipe extends SimpleSmithingRecipe {
	private final Ingredient template;
	private final Ingredient base;
	private final Ingredient addition;
	private final String decoration;

	public DecorationSmithingRecipe(Ingredient template, Ingredient base, Ingredient addition, String decoration) {
		super(new Recipe.CommonInfo(true));
		this.template = template;
		this.base = base;
		this.addition = addition;
		this.decoration = decoration;
	}

	@Override
	public boolean matches(SmithingRecipeInput input, Level level) {
		return this.template.test(input.template())
				&& this.base.test(input.base())
				&& this.addition.test(input.addition());
	}

	@Override
	public ItemStack assemble(SmithingRecipeInput input) {
		ItemStack output = input.base().copy();
		output.setCount(1);
		output.set(DataComponents.CUSTOM_MODEL_DATA,
				new CustomModelData(List.of(), List.of(), List.of(this.decoration), List.of()));
		return output;
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.of(this.template);
	}

	@Override
	public Ingredient baseIngredient() {
		return this.base;
	}

	@Override
	public Optional<Ingredient> additionIngredient() {
		return Optional.of(this.addition);
	}

	@Override
	protected PlacementInfo createPlacementInfo() {
		return PlacementInfo.createFromOptionals(List.of(
				Optional.of(this.template),
				Optional.of(this.base),
				Optional.of(this.addition)));
	}

	@Override
	public RecipeSerializer<DecorationSmithingRecipe> getSerializer() {
		return MegaPickaxeMod.APPLY_DECORATION_SERIALIZER;
	}

	public Ingredient getTemplate() {
		return this.template;
	}

	public Ingredient getBase() {
		return this.base;
	}

	public Ingredient getAddition() {
		return this.addition;
	}

	public String getDecoration() {
		return this.decoration;
	}

	public static final class Serializer {
		private static final MapCodec<DecorationSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
				instance.group(
						Ingredient.CODEC.fieldOf("template").forGetter(DecorationSmithingRecipe::getTemplate),
						Ingredient.CODEC.fieldOf("base").forGetter(DecorationSmithingRecipe::getBase),
						Ingredient.CODEC.fieldOf("addition").forGetter(DecorationSmithingRecipe::getAddition),
						Codec.STRING.fieldOf("decoration").forGetter(DecorationSmithingRecipe::getDecoration)
				).apply(instance, DecorationSmithingRecipe::new)
		);

		private static final StreamCodec<RegistryFriendlyByteBuf, DecorationSmithingRecipe> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, DecorationSmithingRecipe::getTemplate,
				Ingredient.CONTENTS_STREAM_CODEC, DecorationSmithingRecipe::getBase,
				Ingredient.CONTENTS_STREAM_CODEC, DecorationSmithingRecipe::getAddition,
				ByteBufCodecs.STRING_UTF8, DecorationSmithingRecipe::getDecoration,
				DecorationSmithingRecipe::new
		);

		public static final RecipeSerializer<DecorationSmithingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

		private Serializer() {
		}
	}
}
