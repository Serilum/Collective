package com.natamus.collective.functions;

import com.natamus.collective.config.DuskConfigModToggles;
import com.natamus.collective.data.GlobalCaches;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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

		List<RecipeHolder<?>> recipesWithIngredient = getUnlockableRecipesByIngredient(serverPlayer.level().getServer()).get(ingredientStack.getItem());
		if (recipesWithIngredient == null) {
			return;
		}

		serverPlayer.awardRecipes(recipesWithIngredient);
	}

	public static HashMap<Item, List<RecipeHolder<?>>> getSerilumRecipesWithoutAdvancementByIngredient(MinecraftServer server) {
		Set<ResourceKey<Recipe<?>>> recipesUnlockedByAdvancements = getRecipesUnlockedByAdvancements(server);
		List<Holder.Reference<Item>> allItems = server.registryAccess().lookupOrThrow(Registries.ITEM).listElements().toList();
		HashMap<Item, List<RecipeHolder<?>>> recipesByIngredient = new HashMap<>();

		for (RecipeHolder<?> recipeHolder : server.getRecipeManager().getRecipes()) {
			if (!isSerilumRecipe(recipeHolder) || recipesUnlockedByAdvancements.contains(recipeHolder.id())) {
				continue;
			}

			for (Item ingredientItem : getIngredientItems(allItems, recipeHolder.value())) {
				recipesByIngredient.computeIfAbsent(ingredientItem, item -> new ArrayList<>()).add(recipeHolder);
			}
		}

		return recipesByIngredient;
	}

	public static Set<ResourceKey<Recipe<?>>> getRecipesUnlockedByAdvancements(MinecraftServer server) {
		Set<ResourceKey<Recipe<?>>> unlockedRecipes = new HashSet<>();

		for (AdvancementHolder advancementHolder : server.getAdvancements().getAllAdvancements()) {
			unlockedRecipes.addAll(advancementHolder.value().rewards().recipes());
		}

		return unlockedRecipes;
	}

	public static Set<Item> getIngredientItems(List<Holder.Reference<Item>> allItems, Recipe<?> recipe) {
		Set<Item> ingredientItems = new HashSet<>();
		List<Ingredient> ingredients = recipe.placementInfo().ingredients();

		for (Holder.Reference<Item> itemHolder : allItems) {
			if (isAcceptedByAny(ingredients, itemHolder)) {
				ingredientItems.add(itemHolder.value());
			}
		}

		return ingredientItems;
	}

	public static boolean isAcceptedByAny(List<Ingredient> ingredients, Holder<Item> itemHolder) {
		for (Ingredient ingredient : ingredients) {
			if (ingredient.acceptsItem(itemHolder)) {
				return true;
			}
		}

		return false;
	}

	public static boolean isSerilumRecipe(RecipeHolder<?> recipeHolder) {
		return DuskConfigModToggles.isKnownMod(recipeHolder.id().identifier().getNamespace());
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
