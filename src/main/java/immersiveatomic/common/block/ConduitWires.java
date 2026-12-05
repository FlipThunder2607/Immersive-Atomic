package immersiveatomic.common.block;

import java.util.Arrays;
import java.util.List;
import net.minecraftforge.common.property.IUnlistedProperty;

/**
 * What the model needs to draw the wires of one conduit: for each wire its kind, its lanes and its two sides. It goes
 * into the block's extended state, so the wires are baked into the chunk with the tray instead of being drawn every
 * frame by a special renderer. Equal wiring is an equal key, so the baked wires are shared between conduits.
 */
public final class ConduitWires
{
	public static final ConduitWires NONE = new ConduitWires(new int[0]);

	public static final IUnlistedProperty<ConduitWires> PROPERTY = new IUnlistedProperty<ConduitWires>()
	{
		@Override
		public String getName()
		{
			return "wires";
		}

		@Override
		public boolean isValid(ConduitWires value)
		{
			return value != null;
		}

		@Override
		public Class<ConduitWires> getType()
		{
			return ConduitWires.class;
		}

		@Override
		public String valueToString(ConduitWires value)
		{
			return value.toString();
		}
	};

	/** Five numbers per wire: kind, lane A, lane B, side A, side B (EnumFacing indexes). */
	private final int[] data;
	private final int hash;

	private ConduitWires(int[] data)
	{
		this.data = data;
		this.hash = Arrays.hashCode(data);
	}

	public static ConduitWires of(List<TileConduit.Wire> wires)
	{
		if(wires.isEmpty())
			return NONE;
		int[] data = new int[wires.size() * 5];
		for(int i = 0; i < wires.size(); i++)
		{
			TileConduit.Wire w = wires.get(i);
			data[i * 5] = w.kind;
			data[i * 5 + 1] = w.laneA;
			data[i * 5 + 2] = w.laneB;
			data[i * 5 + 3] = w.sideA.getIndex();
			data[i * 5 + 4] = w.sideB.getIndex();
		}
		return new ConduitWires(data);
	}

	public int size()
	{
		return data.length / 5;
	}

	public boolean isEmpty()
	{
		return data.length == 0;
	}

	public int kind(int i)
	{
		return data[i * 5];
	}

	public int laneA(int i)
	{
		return data[i * 5 + 1];
	}

	public int laneB(int i)
	{
		return data[i * 5 + 2];
	}

	public int sideA(int i)
	{
		return data[i * 5 + 3];
	}

	public int sideB(int i)
	{
		return data[i * 5 + 4];
	}

	@Override
	public boolean equals(Object o)
	{
		return o instanceof ConduitWires && Arrays.equals(data, ((ConduitWires)o).data);
	}

	@Override
	public int hashCode()
	{
		return hash;
	}

	@Override
	public String toString()
	{
		return Arrays.toString(data);
	}
}
