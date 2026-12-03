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
		GlStateManager.pushMatrix();
		GlStateManager.translate(0, 0, width);
		GlStateManager.rotate(90, 0, 1, 0);
		GlStateManager.translate(masterX, masterY, masterZ);
		// renderItem centres the model on the block (-0.5), the OBJ is in the master block's own space
		GlStateManager.translate(0.5, 0.5, 0.5);
		RenderHelper.enableStandardItemLighting();
		mc.getRenderItem().renderItem(item, model);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.popMatrix();
	}
}
