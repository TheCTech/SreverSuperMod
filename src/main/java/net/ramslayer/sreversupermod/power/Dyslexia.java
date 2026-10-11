package net.ramslayer.sreversupermod.power;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.message.v1.ServerMessageDecoratorEvent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.ramslayer.sreversupermod.SreverSuperMod;

import java.util.ArrayList;
import java.util.List;

// Dyslexia: chat messages and anvil names get one pair of neighbouring letters swapped
public class Dyslexia {
    public static final Identifier POWER = SreverSuperMod.id("redstone_sniffer/dyslexia");
    private static final Random RANDOM = Random.create();

    public static void register() {
        ServerMessageDecoratorEvent.EVENT.register(ServerMessageDecoratorEvent.CONTENT_PHASE, (sender, message) ->
                sender != null && hasPower(sender) ? Text.literal(scramble(message.getString())) : message);
    }

    public static boolean hasPower(PlayerEntity player) {
        PowerHolderComponent component = PowerHolderComponent.getNullable(player);
        return component != null && PowerManager.getOptional(POWER).map(component::hasPower).orElse(false);
    }

    public static String scramble(String text) {
        List<Integer> swappable = new ArrayList<>();
        for (int i = 0; i < text.length() - 1; i++) {
            char a = text.charAt(i);
            char b = text.charAt(i + 1);
            if (Character.isLetter(a) && Character.isLetter(b) && Character.toLowerCase(a) != Character.toLowerCase(b)) {
                swappable.add(i);
            }
        }
        if (swappable.isEmpty()) {
            return text;
        }

        int i = swappable.get(RANDOM.nextInt(swappable.size()));
        char[] chars = text.toCharArray();
        char first = chars[i];
        chars[i] = chars[i + 1];
        chars[i + 1] = first;
        return new String(chars);
    }
}