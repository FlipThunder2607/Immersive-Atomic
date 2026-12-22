package immersiveatomic.common.gui;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;

/**
 * Window properties travel as shorts, and a tank or an energy buffer can hold more than 32767 (the config sets their size):
 * each value goes as two properties, the upper half first.
 */
final class WideValues
{
	private int upper;
	/** The last whole value received. */
	int value;

	static void send(Container container, IContainerListener listener, int id, int value)
	{
		listener.sendWindowProperty(container, id * 2 + 1, value >> 16);
		listener.sendWindowProperty(container, id * 2, value & 0xFFFF);
	}

	/** True when the value is whole; its id is then id / 2. */
	boolean receive(int id, int data)
	{
		if((id & 1) == 1)
		{
			upper = data;
			return false;
		}
		value = upper << 16 | data & 0xFFFF;
		return true;
	}
}
