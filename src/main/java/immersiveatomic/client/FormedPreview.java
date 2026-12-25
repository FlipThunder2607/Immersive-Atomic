package immersiveatomic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.item.ItemStack;

/**
 * The formed machine for IMultiblock.renderFormedStructure (IE's manual, Immersive Petroleum's projector): our 3D item
 * model (the whole machine, as the blockstate's inventory variant) drawn where the blocks would be. Those screens
 * draw block structure[h][l][w] at (l, h, w), so l (template dz) runs along x and w along z; a quarter turn puts the
 * model the same way round without mirroring it, and the structure arrays fill w as MAX_DX - dx to match that turn
 * (with w = dx - MIN_DX the blocks came out mirrored, front and back swapped against the formed model).
 */
public class FormedPreview
{
	/**
	 * @param masterX template position of the master block, from the structure's lowest corner (dx - MIN_DX, ...)
	 * @param width   the structure's size along dx (structure[0][0].length)
	 */
	public static void render(ItemStack item, int masterX, int masterY, int masterZ, int width)
	{
		Minecraft mc = Minecraft.getMinecraft();
		// The whole model: these screens turn it, and the icon's model only keeps the faces its one angle shows
		IBakedModel model = mc.getRenderItem().getItemModelMesher().getModelManager().getModel(new net.minecraft.client.renderer.block.model.ModelResourceLocation(item.getItem().getRegistryName(), "preview"));
		model = unwrap(model);
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, 0, width);
		GlStateManager.rotate(90, 0, 1, 0);
		GlStateManager.translate(masterX, masterY, masterZ);
		// renderItem centres the model on the block (-0.5), the OBJ is in the master block's own space
		GlStateManager.translate(0.5, 0.5, 0.5);
		if(mc.currentScreen != null)
		{
			// The inventory's light, set outside the page's matrix so it doesn't turn with the model
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			RenderHelper.enableGUIStandardItemLighting();
			GlStateManager.popMatrix();
		}
		else
			RenderHelper.enableStandardItemLighting();
		// The page enlarges the model; without this its normals are off scale and only the ambient light is left
		GlStateManager.enableRescaleNormal();
		mc.getRenderItem().renderItem(item, model);
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
	}

	/**
	 * The model under any wrapper that draws nothing out of the world. Chisel's CTM wraps every model that uses a connected
	 * texture (the IE radiator in the electrolyzer and the conversion unit), and its wrapper gives no faces without a block
	 * and a render layer, so those two machines were invisible in the manual (dev.59). The wrapped model draws as usual.
	 */
	private static IBakedModel unwrap(IBakedModel model)
	{
		for(int depth = 0; depth < 4 && model != null && model.getQuads(null, null, 0).isEmpty(); depth++)
		{
			IBakedModel inner = parent(model);
			if(inner == null || inner == model)
				break;
			model = inner;
		}
		return model;
	}

	/** What a wrapper like CTM's holds, null when the model is no wrapper. */
	static IBakedModel parent(IBakedModel model)
	{
		try
		{
			java.lang.reflect.Method getParent = model.getClass().getMethod("getParent");
			if(IBakedModel.class.isAssignableFrom(getParent.getReturnType()))
				return (IBakedModel)getParent.invoke(model);
		}
		catch(ReflectiveOperationException | RuntimeException ignored)
		{
		}
		return null;
	}
}
