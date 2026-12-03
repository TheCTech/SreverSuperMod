package net.ramslayer.sreversupermod.item.infusion;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.Optional;

// Iron Fortune and Autosmelt, added to every block and entity loot table (LootTableEvents.MODIFY).
// The tool is the block breaking tool, or the killer's main hand for mob drops. Iron tools always work,
// other tools only while the holder has Forged Focus.
//   Iron Fortune (pickaxe): vanilla ore_drops formula on raw iron from iron ores.
//   Autosmelt: pickaxe -> iron ore (III: every ore), cobblestone always comes out as stone
//              axe -> logs into charcoal, shovel -> sand into glass, hoe -> crops into cooked food,
//              sword -> mob food drops cooked, without setting the mob on fire
//   Autosmelt II+ also drops the exact furnace XP of the smelting recipe.
public class InfusionLootFunction implements LootFunction {
    public static final InfusionLootFunction INSTANCE = new InfusionLootFunction();
    public static final LootFunctionType<InfusionLootFunction> TYPE = Registry.register(Registries.LOOT_FUNCTION_TYPE,
            SreverSuperMod.id("infusions"), new LootFunctionType<>(MapCodec.unit(INSTANCE)));

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            String path = key.getValue().getPath();
            if (path.startsWith("blocks/") || path.startsWith("entities/")) {
                tableBuilder.apply(() -> INSTANCE);
            }
        });
    }

    @Override
    public LootFunctionType<InfusionLootFunction> getType() {
        return TYPE;
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        BlockState state = context.get(LootContextParameters.BLOCK_STATE);
        Entity holder = state != null ? context.get(LootContextParameters.THIS_ENTITY) : context.get(LootContextParameters.ATTACKING_ENTITY);
        ItemStack tool = state != null ? context.get(LootContextParameters.TOOL) : killerWeapon(context);
        if (stack.isEmpty() || tool == null || !Infusions.isInfused(tool) || !Infusions.isActive(tool, holder)) {
            return stack;
        }

        int fortune = Infusions.level(tool, Infusions.IRON_FORTUNE);
        if (fortune > 0 && state != null && state.isIn(ConventionalBlockTags.IRON_ORES) && stack.isOf(Items.RAW_IRON)) {
            int bonus = Math.max(0, context.getRandom().nextInt(fortune + 2) - 1);
            stack.setCount(stack.getCount() * (bonus + 1));
        }

        int autosmelt = Infusions.level(tool, Infusions.AUTOSMELT);
        if (autosmelt <= 0 || !shouldSmelt(stack, tool, state, autosmelt)) {
            return stack;
        }
        ServerWorld world = context.getWorld();
        Optional<RecipeEntry<SmeltingRecipe>> recipe = world.getRecipeManager()
                .getFirstMatch(RecipeType.SMELTING, new SingleStackRecipeInput(stack), world);
        if (recipe.isEmpty()) {
            return stack;
        }
        ItemStack result = recipe.get().value().getResult(world.getRegistryManager());
        if (autosmelt >= 2) {
            dropExperience(context, recipe.get().value().getExperience() * stack.getCount());
        }
        return result.copyWithCount(result.getCount() * stack.getCount());
    }

    private static ItemStack killerWeapon(LootContext context) {
        Entity attacker = context.get(LootContextParameters.ATTACKING_ENTITY);
        return attacker instanceof LivingEntity living ? living.getMainHandStack() : null;
    }

    private static boolean shouldSmelt(ItemStack stack, ItemStack tool, BlockState state, int level) {
        if (state == null) {
            return tool.isIn(ItemTags.SWORDS) && isFood(stack);
        }
        if (tool.isIn(ItemTags.PICKAXES)) {
            return stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.COBBLED_DEEPSLATE)
                    || state.isIn(ConventionalBlockTags.IRON_ORES)
                    || (level >= 3 && state.isIn(ConventionalBlockTags.ORES));
        }
        if (tool.isIn(ItemTags.AXES)) {
            return stack.isIn(ItemTags.LOGS_THAT_BURN);
        }
        if (tool.isIn(ItemTags.SHOVELS)) {
            return stack.isIn(ItemTags.SMELTS_TO_GLASS);
        }
        if (tool.isIn(ItemTags.HOES)) {
            return isFood(stack);
        }
        return false;
    }

    private static boolean isFood(ItemStack stack) {
        return stack.contains(DataComponentTypes.FOOD);
    }

    // same rounding as a furnace: whole part, plus the fraction as a chance for one more
    private static void dropExperience(LootContext context, float experience) {
        Vec3d origin = context.get(LootContextParameters.ORIGIN);
        if (origin == null || experience <= 0) {
            return;
        }
        int amount = MathHelper.floor(experience);
        float fraction = MathHelper.fractionalPart(experience);
        if (fraction != 0 && context.getRandom().nextFloat() < fraction) {
            amount++;
        }
        if (amount > 0) {
            ExperienceOrbEntity.spawn(context.getWorld(), origin, amount);
        }
    }
}
