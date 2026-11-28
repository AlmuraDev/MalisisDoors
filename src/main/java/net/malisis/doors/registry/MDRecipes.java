package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.recipe.BigDoorRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MDRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MalisisDoors.MOD_ID);

    /** malisisdoors:big_door, the carriage and medieval doors (1.12.2's recipe type of the same name). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BigDoorRecipe>> BIG_DOOR = REGISTER.register("big_door",
        () -> new RecipeSerializer<>(BigDoorRecipe.MAP_CODEC, BigDoorRecipe.STREAM_CODEC));

    private MDRecipes() {}
}
