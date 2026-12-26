package immersiveatomic.client;

import immersiveatomic.common.block.BlockRadiationDetector;
import immersiveatomic.common.block.TileRadiationDetector;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

/** The placed detector's needle and knob; the rest of it is in the chunk (blockstates/radiation_detector.json). */
public class RenderRadiationDetector extends TileEntitySpecialRenderer<TileRadiationDetector>
{
	@Override
	public void render(TileRadiationDetector te, double x, double y, double z, float partialTicks, int destroyStage, float alpha)
	{
		IBlockState state = te.getWorld().getBlockState(te.getPos());
		if(!(state.getBlock() instanceof BlockRadiationDetector))
			return;
		boolean wall = state.getValue(BlockRadiationDetector.WALL);
		GlStateManager.pushMatrix();
		GlStateManager.translate(x + .5, y, z + .5);
		// the models face south on a wall and north on a floor
		GlStateManager.rotate((wall ? 0 : 180) - state.getValue(BlockRadiationDetector.FACING).getHorizontalAngle(), 0, 1, 0);
		if(wall)
		{
			GlStateManager.translate(-6.525 / 80, 36.3 / 80, -38.55 / 80);
		}
		else
			GlStateManager.translate(-6.525 / 80, 20.3 / 80, -10.875 / 80);
		GlStateManager.rotate(90, 1, 0, 0);          // upright, its dial to the front
		GlStateManager.scale(1.45, 1.45, 1.45);
		GlStateManager.enableRescaleNormal();
		bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		PlayerDetectors.dial(te.needle.at(partialTicks), te.getScale(), te.getWorld().getCombinedLight(te.getPos(), 0));
		GlStateManager.disableRescaleNormal();
		GlStateManager.popMatrix();
		RenderHelper.enableStandardItemLighting();
	}
}
