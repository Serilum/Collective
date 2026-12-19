package com.natamus.collective.functions;

import com.natamus.collective.config.DuskConfigModToggles;
import com.natamus.collective.data.GlobalCaches;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.*;

public class RecipeFunctions {
	public static void unlockSerilumRecipesWithIngredient(ServerPlayer serverPlayer, ItemStack ingredientStack) {
		if (ingredientStack.isEmpty()) {
			return;
		}

		List<Recipe<?>> recipesWithIngredient = getUnlockableRecipesByIngredient(serverPlayer.serverLevel().getServer()).get(ingredientStack.getItem());
		if (recipesWithIngredient == null) {
			return;
		}

		serverPlayer.awardRecipes(recipesWithIngredient);
	}

	public static HashMap<Item, List<Recipe<?>>> getSerilumRecipesWithoutAdvancementByIngredient(MinecraftServer server) {
		Set<ResourceLocation> recipesUnlockedByAdvancements = getRecipesUnlockedByAdvancements(server);
		HashMap<Item, List<Recipe<?>>> recipesByIngredient = new HashMap<>();

		for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
			if (!isSerilumRecipe(recipe) || recipesUnlockedByAdvancements.contains(recipe.getId())) {
				continue;
			}

			for (Item ingredientItem : getIngredientItems(recipe)) {
				recipesByIngredient.computeIfAbsent(ingredientItem, item -> new ArrayList<>()).add(recipe);
			}
		}

		return recipesByIngredient;
	}

	public static Set<ResourceLocation> getRecipesUnlockedByAdvancements(MinecraftServer server) {
		Set<ResourceLocation> unlockedRecipes = new HashSet<>();

		for (Advancement advancement : server.getAdvancements().getAllAdvancements()) {
			unlockedRecipes.addAll(Arrays.asList(advancement.getRewards().getRecipes()));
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

	public static boolean isSerilumRecipe(Recipe<?> recipe) {
		return DuskConfigModToggles.isKnownMod(recipe.getId().getNamespace());
	}

	private static HashMap<Item, List<Recipe<?>>> getUnlockableRecipesByIngredient(MinecraftServer server) {
		RecipeManager recipeManager = server.getRecipeManager();
		if (recipeManager != GlobalCaches.unlockableRecipesSource) {
			GlobalCaches.unlockableRecipesByIngredient = getSerilumRecipesWithoutAdvancementByIngredient(server);
			GlobalCaches.unlockableRecipesSource = recipeManager;
		}

		return GlobalCaches.unlockableRecipesByIngredient;
	}
}
