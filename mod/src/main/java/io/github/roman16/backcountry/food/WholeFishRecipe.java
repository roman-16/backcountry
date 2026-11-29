package io.github.roman16.backcountry.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Cuts;
import io.github.roman16.backcountry.Things;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public final class WholeFishRecipe extends CampfireCookingRecipe {
    public WholeFishRecipe(int cookingTime) {
        super("", CookingBookCategory.FOOD, Ingredient.of(Cuts.fish().stream()), Fish.cook(Cuts.fish().getFirst()), 0, cookingTime);
    }

    public static boolean cooks(ItemStack stack) {
        return Fish.is(stack.getItem()) && Cuts.livesOnTheIsland(BuiltInRegistries.ITEM.getKey(stack.getItem())) && !Fish.cooked(stack);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return cooks(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return Fish.cook(input.item());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Things.WHOLE_FISH.get();
    }

    public static final class Serializer implements RecipeSerializer<WholeFishRecipe> {
        private static final MapCodec<WholeFishRecipe> CODEC = Codec.INT.fieldOf("cookingtime").xmap(WholeFishRecipe::new, WholeFishRecipe::getCookingTime);
        private static final StreamCodec<RegistryFriendlyByteBuf, WholeFishRecipe> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(WholeFishRecipe::new, WholeFishRecipe::getCookingTime)
                .cast();

        @Override
        public MapCodec<WholeFishRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WholeFishRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
