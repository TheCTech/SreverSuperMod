package net.ramslayer.sreversupermod.item.scrap;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;

/**
 * Scrap that can be right-clicked to salvage it into loot.
 * Each tier rolls data/sreversupermod/loot_table/scrap/&lt;name&gt;.json.
 * Sneak + right-click salvages the whole stack at once.
 */
public class ScrapItem extends Item {
    private final RegistryKey<LootTable> lootTable;

    public ScrapItem(String name, Settings settings) {
        super(settings);
        this.lootTable = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(SreverSuperMod.MOD_ID, "scrap/" + name));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (world instanceof ServerWorld serverWorld) {
            int count = user.isSneaking() ? stack.getCount() : 1;
            LootTable table = serverWorld.getServer().getReloadableRegistries().getLootTable(lootTable);
            LootContextParameterSet params = new LootContextParameterSet.Builder(serverWorld)
                    .add(LootContextParameters.THIS_ENTITY, user)
                    .add(LootContextParameters.ORIGIN, user.getPos())
                    .luck(user.getLuck())
                    .build(LootContextTypes.GIFT);

            for (int i = 0; i < count; i++) {
                for (ItemStack loot : table.generateLoot(params)) {
                    user.getInventory().offerOrDrop(loot);
                }
            }

            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.8f, 0.8f + world.random.nextFloat() * 0.4f);
            user.incrementStat(Stats.USED.getOrCreateStat(this));
            stack.decrementUnlessCreative(count, user);
        }

        return TypedActionResult.success(stack, world.isClient());
    }
}
