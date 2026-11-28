package net.malisis.doors.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.registry.MDRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A carriage or medieval door: one door and at least five of the same block, anywhere in the grid; the block becomes the frame
 * (1.12.2: BigDoorRecipe).
 */
public class BigDoorRecipe extends CustomRecipe {
    private static final int FRAME_BLOCKS = 5;

    public static final MapCodec<BigDoorRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("door").forGetter(recipe -> recipe.door),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(recipe -> recipe.result))
        .apply(instance, BigDoorRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BigDoorRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.door,
        ByteBufCodecs.registry(Registries.ITEM), recipe -> recipe.result,
        BigDoorRecipe::new);

    private final Ingredient door;
    private final Item result;

    public BigDoorRecipe(Ingredient door, Item result) {
        this.door = door;
        this.result = result;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !getFrame(input).isEmpty();
    }

    /**
     * Gets the frame block's stack if the grid has one door and enough of one block, else an empty stack.
     */
    private ItemStack getFrame(CraftingInput input) {
        boolean hasDoor = false;
        ItemStack frame = ItemStack.EMPTY;
        int frameCount = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (door.test(stack)) {
                if (hasDoor) {
                    return ItemStack.EMPTY;
                }
                hasDoor = true;
                continue;
            }
            if (!(stack.getItem() instanceof BlockItem) || (!frame.isEmpty() && !ItemStack.isSameItemSameComponents(frame, stack))) {
                return ItemStack.EMPTY;
            }
            frame = stack;
            frameCount++;
        }
        return hasDoor && frameCount >= FRAME_BLOCKS ? frame : ItemStack.EMPTY;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack frame = getFrame(input);
        if (frame.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack door = new ItemStack(result);
        door.set(MDDataComponents.FRAME.get(), ((BlockItem) frame.getItem()).getBlock().defaultBlockState());
        return door;
    }

    @Override
    public RecipeSerializer<BigDoorRecipe> getSerializer() {
        return MDRecipes.BIG_DOOR.get();
    }
}
