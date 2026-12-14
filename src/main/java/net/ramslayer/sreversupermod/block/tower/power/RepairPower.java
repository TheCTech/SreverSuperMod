package net.ramslayer.sreversupermod.block.tower.power;

import net.minecraft.server.world.ServerWorld;
import net.ramslayer.sreversupermod.block.tower.TowerBaseBlockEntity;
import net.minecraft.text.Text;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;

import java.util.List;

public class RepairPower implements TowerPower {
    private final int amount;
    private final int interval; // ticks

    public RepairPower(int amount, int interval) {
        this.amount = amount;
        this.interval = interval;
    }

    @Override public boolean apply(ServerWorld world, TowerBaseBlockEntity base) { return base.repair(world, amount); }
    public int getAmount() { return amount; }
    public int getInterval() { return interval; }
    @Override public int getInterval(TowerBaseBlockEntity base) { return interval; }
    @Override public void addStats(int range, List<Text> lines) {
        lines.add(Text.translatable("container.sreversupermod.tower_power.repair_interval",
                amount, interval / 20));
    }
}