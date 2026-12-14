package net.ramslayer.sreversupermod.item.memento;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

import java.util.List;

// Use to consume it: counts as having visited the 8 hard to reach biomes of seed 5408
// for every location criterion (Adventuring Time and the like)
public class PhotoAlbumItem extends Item {
    public record Photo(RegistryKey<Biome> biome, int x, int z) {
    }

    public static final List<Photo> PHOTOS = List.of(
            new Photo(BiomeKeys.WINDSWEPT_HILLS, -480, 2160),
            new Photo(BiomeKeys.SAVANNA_PLATEAU, 2592, -544),
            new Photo(BiomeKeys.STONY_PEAKS, 2352, 1168),
            new Photo(BiomeKeys.FROZEN_PEAKS, -2096, 1808),
            new Photo(BiomeKeys.JAGGED_PEAKS, 3056, -832),
            new Photo(BiomeKeys.WINDSWEPT_FOREST, -2928, 1456),
            new Photo(BiomeKeys.SWAMP, -3008, 1552),
            new Photo(BiomeKeys.SUNFLOWER_PLAINS, -4944, 0));

    public PhotoAlbumItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(stack);
        }
        ServerPlayerEntity player = (ServerPlayerEntity) user;
        for (Photo photo : PHOTOS) {
            VisitCredit.grantBiome(player, photo.biome());
        }
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.0f, 1.0f);
        user.sendMessage(Text.translatable("message.sreversupermod.photo_album.used"), true);
        stack.decrementUnlessCreative(1, user);
        return TypedActionResult.consume(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.sreversupermod.photo_album").formatted(Formatting.GRAY));
        for (Photo photo : PHOTOS) {
            tooltip.add(Text.translatable("tooltip.sreversupermod.memento.place",
                    Text.translatable(Util.createTranslationKey("biome", photo.biome().getValue())),
                    photo.x(), photo.z()).formatted(Formatting.DARK_GRAY));
        }
    }
}
