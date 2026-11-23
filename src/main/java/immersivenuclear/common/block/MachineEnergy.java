package immersivenuclear.common.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.energy.EnergyStorage;

/**
 * A machine's energy buffer (23/11/2026, the code review: the 13 machines each had the same inner class): takes Forge Energy from
 * IE's connectors (marking the master dirty so it is saved), gives none out; the machine spends it with {@link #use}.
 */
public class MachineEnergy extends EnergyStorage
{
	final TileEntity owner;

	public MachineEnergy(TileEntity owner, int capacity)
	{
		super(capacity, capacity, 0);
		this.owner = owner;
	}

	@Override
	public int receiveEnergy(int maxReceive, boolean simulate)
	{
		int got = super.receiveEnergy(maxReceive, simulate);
		if(got > 0 && !simulate)
			owner.markDirty();
		return got;
	}

	/** Loaded from NBT (or synced): kept within the buffer. */
	public void set(int value)
	{
		energy = Math.max(0, Math.min(capacity, value));
	}

	/** Spends amount if it is there; false (and nothing spent) otherwise. */
	public boolean use(int amount)
	{
		if(energy < amount)
			return false;
		energy -= amount;
		return true;
	}
}
