package immersiveatomic.common.radiation;

/** A tile entity that radiates. It registers itself with {@link Radiation#add} in onLoad and leaves with {@link Radiation#remove}. */
public interface IRadiationSource
{
	/** R per minute at one block; 0 when it gives off nothing now. */
	double radiation();

	/** Blocks. */
	double radiationRange();
}
