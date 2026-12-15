package immersiveatomic.client;

import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Items' icons in greys, for a phosphor screen to tint: made once per item model while an interface is open, freed by {@link #clear}. */
final class PhosphorIcons
{
	private static final int SIZE = 16;
	private final Map<IBakedModel, DynamicTexture> icons = new IdentityHashMap<>();

	/** Binds the item's grey icon (16 x 16, the whole texture); false when it has no flat texture to make one from. */
	boolean bind(ItemStack stack)
	{
		Minecraft mc = Minecraft.getMinecraft();
		IBakedModel model = mc.getRenderItem().getItemModelWithOverrides(stack, mc.world, mc.player);
		if(!icons.containsKey(model))
			icons.put(model, make(mc, model));
		DynamicTexture t = icons.get(model);
		if(t == null)
			return false;
		GlStateManager.bindTexture(t.getGlTextureId());
		return true;
	}

	void clear()
	{
		for(DynamicTexture t : icons.values())
			if(t != null)
				t.deleteGlTexture();
		icons.clear();
	}

	private static DynamicTexture make(Minecraft mc, IBakedModel model)
	{
		if(model.isBuiltInRenderer())
			return null;
		Set<TextureAtlasSprite> layers = new LinkedHashSet<>();
		if(model.isGui3d())
			layers.add(model.getParticleTexture());          // a block: its face
		else
			for(BakedQuad q : model.getQuads(null, null, 0))
				layers.add(q.getSprite());
		int[] px = new int[SIZE * SIZE];
		for(TextureAtlasSprite s : layers)
		{
			ResourceLocation at = new ResourceLocation(s.getIconName());
			try(IResource r = mc.getResourceManager().getResource(new ResourceLocation(at.getNamespace(), "textures/" + at.getPath() + ".png")))
			{
				BufferedImage im = TextureUtil.readBufferedImage(r.getInputStream());
				int w = Math.min(im.getWidth(), im.getHeight());          // an animation's first frame
				for(int i = 0; i < px.length; i++)
				{
					int c = im.getRGB(i % SIZE * w / SIZE, i / SIZE * w / SIZE);
					if(c >>> 24 > 99)
						px[i] = c;
				}
			}
			catch(Exception e)
			{
				return null;          // a texture made at run time
			}
		}
		int lo = 255, hi = -1;
		for(int c : px)
			if(c != 0)
			{
				lo = Math.min(lo, grey(c));
				hi = Math.max(hi, grey(c));
			}
		if(hi < 0)
			return null;
		DynamicTexture t = new DynamicTexture(SIZE, SIZE);
		int[] out = t.getTextureData();
		for(int i = 0; i < px.length; i++)
			out[i] = px[i] == 0 ? 0 : 0xff000000 | 0x10101 * (int)(255 * (.28F + .72F * (grey(px[i]) - lo) / Math.max(1, hi - lo)));
		t.updateDynamicTexture();
		return t;
	}

	private static int grey(int c)
	{
		return ((c >> 16 & 255) * 30 + (c >> 8 & 255) * 59 + (c & 255) * 11) / 100;
	}
}
