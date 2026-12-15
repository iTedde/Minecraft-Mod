package dev.craft.thermalexpansion.transport;

import dev.craft.buildcraft.power.PowerProvider;
import net.minecraft.core.Direction;

/**
 * {@code PowerProviderTeleport}, uncapped for Craft: the original 100 MJ buffer and input limit are raised to
 * 1,000,000 MJ, which no source reaches per tick; everything received still loses 25 %
 * ({@code transport.teleport.energy.loss}); no power loss over time. Not higher: the buffer is a float, and above a
 * million MJ small deliveries would round away.
 */
public class TesseractPowerProvider extends PowerProvider implements LossPowerProvider {
    public static final float TELEPORT_ENERGY_LOSS = 0.75F;
    public static final int TELEPORT_MAX_ENERGY = 1_000_000;

    public TesseractPowerProvider() {
        configure(0, TELEPORT_MAX_ENERGY, 0, TELEPORT_MAX_ENERGY);
        configurePowerPerdition(0, 72000);
    }

    @Override
    public void receiveEnergy(float quantity, Direction from) {
        setEnergyStored(Math.min(getMaxEnergyStored(), getEnergyStored() + quantity * TELEPORT_ENERGY_LOSS));
    }
}
