package net.ramslayer.sreversupermod.block.redstone;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.UseAction;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.block.ModBlockEntities;
import net.ramslayer.sreversupermod.item.ModItems;
import net.ramslayer.sreversupermod.item.soulorb.SoulOrbItem;
import net.ramslayer.sreversupermod.power.RedstoneSnifferAdvancements;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

// Holds the Item User's two slots and right-clicks with the used item through a fake player.
// A redstone signal acts like holding right-click: the click happens when it turns on, and items that
// charge (bows, crossbows, tridents, food) are released when it turns off.
public class ItemUserBlockEntity extends LockableContainerBlockEntity implements SidedInventory {
    public static final int USE_SLOT = 0;
    public static final int ORB_SLOT = 1;
    private static final int[] HOPPER_SLOTS = {USE_SLOT};
    // How far in front of the block's center the fake player's eyes are
    private static final double EYE_OFFSET = 0.7;
    // Must be a valid player name (letters, digits, _), or items that store it (like a soul orb) can't be saved
    private static final GameProfile ANONYMOUS = new GameProfile(
            UUID.fromString("5a1d6e2c-7f43-4b8e-9c1a-3e5f0b7d2a64"), "ItemUser");

    private DefaultedList<ItemStack> inventory = DefaultedList.ofSize(2, ItemStack.EMPTY);
    // World time the current item started being used (bow drawn, food eaten), or -1
    private long chargeStart = -1;
    @Nullable
    private Item chargeItem;
    // Where the ammo for a bow or crossbow was taken from during one action
    @Nullable
    private Inventory ammoSource;
    private int ammoSlot = -1;

    public ItemUserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ITEM_USER, pos, state);
    }

    @Override
    protected Text getContainerName() {
        return Text.translatable("container.sreversupermod.item_user");
    }

    @Override
    protected DefaultedList<ItemStack> getHeldStacks() {
        return inventory;
    }

    @Override
    protected void setHeldStacks(DefaultedList<ItemStack> inventory) {
        this.inventory = inventory;
    }

    @Override
    public int size() {
        return inventory.size();
    }

    @Override
    protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
        return new ItemUserScreenHandler(syncId, playerInventory, this);
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return slot == USE_SLOT || stack.isOf(ModItems.SOUL_ORB);
    }

    // Hoppers only see the used item, never the soul orb
    @Override
    public int[] getAvailableSlots(Direction side) {
        return HOPPER_SLOTS;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction dir) {
        return slot == USE_SLOT;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        return slot == USE_SLOT;
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        inventory = DefaultedList.ofSize(size(), ItemStack.EMPTY);
        Inventories.readNbt(nbt, inventory, registryLookup);
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        Inventories.writeNbt(nbt, inventory, registryLookup);
    }

    public boolean isCharging() {
        return chargeStart >= 0;
    }

    // Projectiles an Item User threw for a bound player, for the Redstone Sniffer pearl advancement
    public static final String ITEM_USER_PROJECTILE_TAG = "sreversupermod_item_user";

    // Redstone Sniffer advancement: the bound player gets it when their Item User acts for them
    private void soulAdvancement(ServerWorld world) {
        GameProfile profile = SoulOrbItem.getBoundProfile(getStack(ORB_SLOT));
        if (profile != null && profile.getId() != null) {
            ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(profile.getId());
            if (owner != null && !(owner instanceof FakePlayer)) {
                RedstoneSnifferAdvancements.grant(owner, "soul_user");
            }
        }
    }

    // The player the actions belong to: the soul orb's owner, or an anonymous one without an orb
    private GameProfile getProfile() {
        GameProfile profile = SoulOrbItem.getBoundProfile(getStack(ORB_SLOT));
        return profile != null ? profile : ANONYMOUS;
    }

    // Right-click once, like a player would: the mob in front, then the block in front, then the item itself
    public void use(ServerWorld world, BlockPos pos, BlockState state) {
        if (isCharging()) {
            release(world, pos, state);
        }
        Direction facing = state.get(ItemUserBlock.FACING);
        FakePlayer player = preparePlayer(world, pos, facing);
        BlockPos front = pos.offset(facing);
        Hand hand = Hand.MAIN_HAND;
        player.getItemCooldownManager().remove(player.getMainHandStack().getItem());

        ActionResult result = ActionResult.PASS;
        Entity target = findTarget(world, front, player);
        if (target != null) {
            Vec3d hit = target.getBoundingBox().getCenter();
            result = target.interactAt(player, hit.subtract(target.getPos()), hand);
            if (!result.isAccepted()) {
                result = player.interact(target, hand);
            }
        }
        if (!result.isAccepted()) {
            Vec3d hit = Vec3d.ofCenter(front).add(Vec3d.of(facing.getOpposite().getVector()).multiply(0.5));
            BlockHitResult blockHit = new BlockHitResult(hit, facing.getOpposite(), front, false);
            result = player.interactionManager.interactBlock(player, world, player.getMainHandStack(), hand, blockHit);
        }
        if (!result.isAccepted()) {
            result = player.interactionManager.interactItem(player, world, player.getMainHandStack(), hand);
        }
        if (result.shouldSwingHand()) {
            player.swingHand(hand);
        }

        boolean started = player.isUsingItem();
        ItemStack active = player.getActiveItem();
        player.clearActiveItem();
        if (started && !active.isEmpty()) {
            chargeStart = world.getTime();
            chargeItem = active.getItem();
            if (isConsumed(active)) {
                // Food and drinks finish on their own once eaten, even while still powered
                world.scheduleBlockTick(pos, state.getBlock(), active.getMaxUseTime(player));
            }
        }
        finishAction(world, player);
        soulAdvancement(world);

        // The signal was already gone again: a short pulse is a quick tap
        if (isCharging() && !world.getBlockState(pos).get(ItemUserBlock.TRIGGERED)) {
            release(world, pos, world.getBlockState(pos));
        }
    }

    // Let go of right-click: shoot the bow, throw the trident, finish eating
    public void release(ServerWorld world, BlockPos pos, BlockState state) {
        if (!isCharging()) {
            return;
        }
        long elapsed = world.getTime() - chargeStart;
        Item item = chargeItem;
        chargeStart = -1;
        chargeItem = null;
        Direction facing = state.get(ItemUserBlock.FACING);
        FakePlayer player = preparePlayer(world, pos, facing);
        ItemStack stack = player.getMainHandStack();
        if (!stack.isEmpty() && stack.isOf(item)) {
            int maxUseTime = stack.getMaxUseTime(player);
            if (isConsumed(stack)) {
                if (elapsed >= maxUseTime) {
                    player.setStackInHand(Hand.MAIN_HAND, stack.finishUsing(world, player));
                }
            } else {
                stack.onStoppedUsing(world, player, (int) Math.max(0, maxUseTime - elapsed));
            }
        }
        finishAction(world, player);
    }

    // Scheduled tick while eating: finish once the food has been held long enough
    public void finishEatingIfDone(ServerWorld world, BlockPos pos, BlockState state) {
        ItemStack stack = getStack(USE_SLOT);
        if (isCharging() && stack.isOf(chargeItem) && isConsumed(stack)) {
            FakePlayer player = FakePlayer.get(world, getProfile());
            if (world.getTime() - chargeStart >= stack.getMaxUseTime(player)) {
                release(world, pos, state);
            }
        }
    }

    private static boolean isConsumed(ItemStack stack) {
        UseAction action = stack.getUseAction();
        return action == UseAction.EAT || action == UseAction.DRINK;
    }

    // Stand the fake player in front of the block, looking where it faces, holding the used item
    private FakePlayer preparePlayer(ServerWorld world, BlockPos pos, Direction facing) {
        FakePlayer player = FakePlayer.get(world, getProfile());
        Vec3d eye = Vec3d.ofCenter(pos).add(Vec3d.of(facing.getVector()).multiply(EYE_OFFSET));
        float yaw = facing.getAxis().isHorizontal() ? facing.asRotation() : 0.0F;
        float pitch = facing == Direction.UP ? -90.0F : facing == Direction.DOWN ? 90.0F : 0.0F;
        player.refreshPositionAndAngles(eye.x, eye.y - player.getStandingEyeHeight(), eye.z, yaw, pitch);
        player.setHeadYaw(yaw);
        player.setSneaking(false);
        player.setVelocity(Vec3d.ZERO);
        player.clearActiveItem();
        player.getInventory().clear();
        player.setStackInHand(Hand.MAIN_HAND, getStack(USE_SLOT));
        loadAmmo(world, pos, facing, player);
        return player;
    }

    // Bows and crossbows take their arrows from the container behind the block
    private void loadAmmo(ServerWorld world, BlockPos pos, Direction facing, FakePlayer player) {
        ammoSource = null;
        ammoSlot = -1;
        if (!(player.getMainHandStack().getItem() instanceof RangedWeaponItem weapon)) {
            return;
        }
        Inventory source = HopperBlockEntity.getInventoryAt(world, pos.offset(facing.getOpposite()));
        if (source == null || source == this) {
            return;
        }
        for (int slot = 0; slot < source.size(); slot++) {
            ItemStack stack = source.getStack(slot);
            if (!stack.isEmpty() && weapon.getHeldProjectiles().test(stack)) {
                player.setStackInHand(Hand.OFF_HAND, stack);
                ammoSource = source;
                ammoSlot = slot;
                return;
            }
        }
    }

    @Nullable
    private static Entity findTarget(ServerWorld world, BlockPos front, FakePlayer player) {
        Vec3d eye = player.getEyePos();
        List<Entity> entities = world.getOtherEntities(player, new Box(front),
                entity -> !entity.isSpectator() && entity.isAlive() && !(entity instanceof ProjectileEntity));
        return entities.stream().min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(eye))).orElse(null);
    }

    // Put everything the fake player is holding back where it belongs
    private void finishAction(ServerWorld world, FakePlayer player) {
        giveProjectilesToOwner(world, player);

        if (ammoSource != null) {
            ItemStack ammo = player.getOffHandStack();
            ammoSource.setStack(ammoSlot, ammo.isEmpty() ? ItemStack.EMPTY : ammo);
            ammoSource.markDirty();
            player.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
            ammoSource = null;
            ammoSlot = -1;
        }

        ItemStack held = player.getMainHandStack();
        inventory.set(USE_SLOT, held.isEmpty() ? ItemStack.EMPTY : held);
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);

        // Anything else it got (milk bucket from a stack of buckets, bottles, ...) goes in the slot or drops out
        PlayerInventory leftovers = player.getInventory();
        Vec3d eye = player.getEyePos();
        for (int slot = 0; slot < leftovers.size(); slot++) {
            ItemStack stack = leftovers.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack inSlot = getStack(USE_SLOT);
            if (inSlot.isEmpty()) {
                inventory.set(USE_SLOT, stack);
            } else {
                if (ItemStack.areItemsAndComponentsEqual(inSlot, stack)) {
                    int moved = Math.min(stack.getCount(), inSlot.getMaxCount() - inSlot.getCount());
                    inSlot.increment(moved);
                    stack.decrement(moved);
                }
                if (!stack.isEmpty()) {
                    ItemScatterer.spawn(world, eye.x, eye.y, eye.z, stack);
                }
            }
        }
        leftovers.clear();
        player.clearActiveItem();
        markDirty();
    }

    // Things the fake player just shot or threw belong to the real bound player if they are online,
    // so pearls teleport them and arrow kills count as theirs
    private void giveProjectilesToOwner(ServerWorld world, FakePlayer player) {
        if (player.getGameProfile() == ANONYMOUS) {
            return;
        }
        ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(player.getUuid());
        if (owner == null || owner instanceof FakePlayer) {
            return;
        }
        Box area = new Box(player.getEyePos(), player.getEyePos()).expand(3.0);
        for (ProjectileEntity projectile : world.getEntitiesByClass(ProjectileEntity.class, area,
                projectile -> projectile.getOwner() == player && !(projectile instanceof FishingBobberEntity))) {
            projectile.setOwner(owner);
            projectile.addCommandTag(ITEM_USER_PROJECTILE_TAG);
        }
    }
}
