package net.ramslayer.sreversupermod.item.potatohoe;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.apoli.util.PowerUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.ToolMaterial;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.ramslayer.sreversupermod.SreverSuperMod;
import net.ramslayer.sreversupermod.entity.PotatoProjectileEntity;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.ModToolMaterials;

public class PotatoHoeItem extends HoeItem {
    public static final Identifier POTATO_COUNTER = SreverSuperMod.id("ancient_philosopher/potato_farmer_potato_counter");

    private static final float ATTACK_SPEED = -3f;


    public static final AttributeModifiersComponent NO_CLASS_MODIFIERS =
            createAttributeModifiers(ModToolMaterials.POTATO, -ModToolMaterials.POTATO.getAttackDamage() - 1, ATTACK_SPEED);

    private static final AttributeModifiersComponent[] LEVEL_MODIFIERS = new AttributeModifiersComponent[PotatoHoeLevels.MAX_LEVEL + 1];

    public PotatoHoeItem(ToolMaterial toolMaterial, Settings settings) {
        super(toolMaterial, settings);
    }

    public static AttributeModifiersComponent getLevelModifiers(int level) {
        if (LEVEL_MODIFIERS[level] == null) {
            LEVEL_MODIFIERS[level] = createAttributeModifiers(ModToolMaterials.POTATO, level * PotatoHoeLevels.DAMAGE_PER_LEVEL, ATTACK_SPEED);
        }
        return LEVEL_MODIFIERS[level];
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);

        if (!(world instanceof ServerWorld serverWorld) || !(entity instanceof PlayerEntity player)) {
            return;
        }

        boolean hasClass = hasClass(player);
        int level = hasClass ? getLevel(player) : 0;

        AttributeModifiersComponent modifiers = hasClass ? getLevelModifiers(level) : NO_CLASS_MODIFIERS;
        if (!modifiers.equals(stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS))) {
            stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, modifiers);
        }

        if (!hasClass) {
            return;
        }

        boolean inHand = selected || player.getOffHandStack() == stack;

        if (inHand && level >= PotatoHoeLevels.GROWTH_AURA && world.getTime() % 20 == 0) {
            growthAura(serverWorld, player, PotatoHoeLevels.growthAuraRadius(level));
        }

        if (inHand && level >= PotatoHoeLevels.MAGNET) {
            pullPotatoes(player, PotatoHoeLevels.MAGNET_RANGE);
        }

        if (level >= PotatoHoeLevels.FARMERS_STEP && world.getTime() % 10 == 0 && isOnFarmland(player)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 0, true, false, true));
        }
    }


    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        if (state.isOf(Blocks.POTATOES) && !PotatoHarvest.isMaturePotato(state) && !miner.isSneaking()) {
            return false;
        }
        return hasClass(miner) && super.canMine(state, world, pos, miner);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (!hasClass(player)) {
            return ActionResult.FAIL;
        }

        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        int level = getLevel(player);
        boolean wide = level >= PotatoHoeLevels.WIDE_TILL_AND_PLANT && !player.isSneaking();

        if (state.isOf(Blocks.FARMLAND) && level >= PotatoHoeLevels.PLANT) {
            return plantPotatoes(world, pos, player, wide);
        }

        if (wide) {
            ActionResult result = super.useOnBlock(context);
            if (!result.isAccepted()) {
                return result;
            }
            for (BlockPos other : BlockPos.iterate(pos.add(-1, 0, -1), pos.add(1, 0, 1))) {
                if (!other.equals(pos)) {
                    BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(other), context.getSide(), other.toImmutable(), false);
                    super.useOnBlock(new ItemUsageContext(player, context.getHand(), hit));
                }
            }
            return result;
        }

        return super.useOnBlock(context);
    }

    // Spud launcher
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!hasClass(player) || getLevel(player) < PotatoHoeLevels.SPUD_LAUNCHER) {
            return TypedActionResult.pass(stack);
        }

        int potatoSlot = player.getInventory().getSlotWithStack(new ItemStack(Items.POTATO));
        if (potatoSlot < 0 && !player.isCreative()) {
            return TypedActionResult.pass(stack);
        }

        if (!world.isClient()) {
            PotatoProjectileEntity potato = new PotatoProjectileEntity(world, player);
            potato.setItem(new ItemStack(Items.POTATO));
            potato.setVelocity(player, player.getPitch(), player.getYaw(), 0f, 1.5f, 1f);
            world.spawnEntity(potato);
            if (!player.isCreative()) {
                player.getInventory().getStack(potatoSlot).decrement(1);
            }
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.5f, 0.6f);
        player.getItemCooldownManager().set(this, 10);
        return TypedActionResult.success(stack, world.isClient());
    }


    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof PlayerEntity player && hasClass(player)
                && player.getRandom().nextFloat() < getLevel(player) * PotatoHoeLevels.POISON_CHANCE_PER_LEVEL) {
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0), attacker);
        }
        return super.postHit(stack, target, attacker);
    }

    private static ActionResult plantPotatoes(World world, BlockPos pos, PlayerEntity player, boolean wide) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        int radius = wide ? 1 : 0;
        boolean planted = false;
        for (BlockPos farmland : BlockPos.iterate(pos.add(-radius, 0, -radius), pos.add(radius, 0, radius))) {
            BlockPos above = farmland.up();
            if (!world.getBlockState(farmland).isOf(Blocks.FARMLAND) || !world.getBlockState(above).isAir()) {
                continue;
            }

            int potatoSlot = player.getInventory().getSlotWithStack(new ItemStack(Items.POTATO));
            if (potatoSlot < 0 && !player.isCreative()) {
                break;
            }

            world.setBlockState(above, Blocks.POTATOES.getDefaultState());
            if (!player.isCreative()) {
                player.getInventory().getStack(potatoSlot).decrement(1);
            }
            planted = true;
        }

        if (planted) {
            world.playSound(null, pos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1f, 1f);
        }
        return planted ? ActionResult.CONSUME : ActionResult.PASS;
    }

    private static void growthAura(ServerWorld world, PlayerEntity player, int radius) {
        BlockPos center = player.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -1, -radius), center.add(radius, 1, radius))) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && !crop.isMature(state) && world.random.nextFloat() < 0.25f) {
                state.randomTick(world, pos.toImmutable(), world.random);
            }
        }
    }

    private static void pullPotatoes(PlayerEntity player, int range) {
        Vec3d target = player.getPos().add(0, 0.5, 0);
        for (ItemEntity item : player.getWorld().getEntitiesByClass(ItemEntity.class, new Box(player.getBlockPos()).expand(range),
                item -> isPotato(item.getStack()))) {
            Vec3d toPlayer = target.subtract(item.getPos());
            if (toPlayer.lengthSquared() > 1) {
                item.setVelocity(toPlayer.normalize().multiply(0.225));
                item.velocityModified = true;
            }
        }
    }

    private static boolean isPotato(ItemStack stack) {
        return stack.isOf(Items.POTATO) || stack.isOf(Items.BAKED_POTATO) || stack.isOf(Items.POISONOUS_POTATO)
                || stack.isOf(ModItems.GOLDEN_POTATO);
    }

    private static boolean isOnFarmland(PlayerEntity player) {
        return player.getWorld().getBlockState(player.getBlockPos()).isOf(Blocks.FARMLAND)
                || player.getWorld().getBlockState(player.getBlockPos().down()).isOf(Blocks.FARMLAND);
    }


    public static boolean hasFarmersStep(Entity entity) {
        return entity instanceof PlayerEntity player && hasClass(player)
                && getLevel(player) >= PotatoHoeLevels.FARMERS_STEP;
    }

    public static boolean hasClass(Entity entity) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(entity);
        return component != null && PowerManager.getOptional(POTATO_COUNTER)
                .map(component::hasPower)
                .orElse(false);
    }

    public static int getLevel(PlayerEntity player) {
        return PotatoHoeLevels.levelFor(getPotatoCount(player));
    }

    public static int getPotatoCount(PlayerEntity player) {
        return getResource(player, POTATO_COUNTER);
    }

    private static int getResource(PlayerEntity player, Identifier id) {
        return PowerManager.getOptional(id)
                .map(power -> PowerUtil.getNullablePowerType(power, player))
                .map(PowerUtil::getResourceValue)
                .orElse(0);
    }
}