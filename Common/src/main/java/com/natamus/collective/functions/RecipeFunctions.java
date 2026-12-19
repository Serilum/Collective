package com.natamus.collective.functions;

import com.natamus.collective.config.DuskConfigModToggles;
import com.natamus.collective.data.GlobalCaches;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.*;

public class RecipeFunctions {
	public static void unlockSerilumRecipesWithIngredient(ServerPlayer serverPlayer, ItemStack ingredientStack) {
		if (ingredientStack.isEmpty()) {
			return;
		}

		List<RecipeHolder<?>> recipesWithIngredient = getUnlockableRecipesByIngredient(serverPlayer.serverLevel().getServer()).get(ingredientStack.getItem());
		if (recipesWithIngredient == null) {
			return;
		}

		serverPlayer.awardRecipes(recipesWithIngredient);
	}

	public static HashMap<Item, List<RecipeHolder<?>>> getSerilumRecipesWithoutAdvancementByIngredient(MinecraftServer server) {
		Set<ResourceLocation> recipesUnlockedByAdvancements = getRecipesUnlockedByAdvancements(server);
		HashMap<Item, List<RecipeHolder<?>>> recipesByIngredient = new HashMap<>();

		for (RecipeHolder<?> recipeHolder : server.getRecipeManager().getRecipes()) {
			if (!isSerilumRecipe(recipeHolder) || recipesUnlockedByAdvancements.contains(recipeHolder.id())) {
				continue;
			}

			for (Item ingredientItem : getIngredientItems(recipeHolder.value())) {
				recipesByIngredient.computeIfAbsent(ingredientItem, item -> new ArrayList<>()).add(recipeHolder);
			}
		}

		return recipesByIngredient;
	}

	public static Set<ResourceLocation> getRecipesUnlockedByAdvancements(MinecraftServer server) {
		Set<ResourceLocation> unlockedRecipes = new HashSet<>();

		for (AdvancementHolder advancementHolder : server.getAdvancements().getAllAdvancements()) {
			unlockedRecipes.addAll(advancementHolder.value().rewards().recipes());
		}

		return unlockedRecipes;
	}

	public static Set<Item> getIngredientItems(Recipe<?> recipe) {
		Set<Item> ingredientItems = new HashSet<>();

		for (Ingredient ingredient : recipe.getIngredients()) {
			for (ItemStack ingredientStack : ingredient.getItems()) {
				ingredientItems.add(ingredientStack.getItem());
			}
		}

		return ingredientItems;
	}

	public static boolean isSerilumRecipe(RecipeHolder<?> recipeHolder) {
		return DuskConfigModToggles.isKnownMod(recipeHolder.id().getNamespace());
	}

	private static HashMap<Item, List<RecipeHolder<?>>> getUnlockableRecipesByIngredient(MinecraftServer server) {
		RecipeManager recipeManager = server.getRecipeManager();
		if (recipeManager != GlobalCaches.unlockableRecipesSource) {
			GlobalCaches.unlockableRecipesByIngredient = getSerilumRecipesWithoutAdvancementByIngredient(server);
			GlobalCaches.unlockableRecipesSource = recipeManager;
		}

		return GlobalCaches.unlockableRecipesByIngredient;
	}
}
