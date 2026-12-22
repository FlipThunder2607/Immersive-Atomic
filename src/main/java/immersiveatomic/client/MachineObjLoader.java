package immersiveatomic.client;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;

import org.apache.commons.io.IOUtils;

import immersiveatomic.ImmersiveAtomic;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.SimpleResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.client.model.obj.OBJModel;

/**
 * Loads the mod's OBJ models with Forge's loader, and a machine's _mirrored.obj from its normal OBJ when there is no such
 * file. It takes the place of OBJLoader.addDomain: Forge refuses a model two loaders accept.
 */
enum MachineObjLoader implements ICustomModelLoader
{
	INSTANCE;

	static final String MIRRORED = "_mirrored.obj";

	IResourceManager manager;

	@Override
	public void onResourceManagerReload(IResourceManager manager)
	{
		this.manager = manager;
	}

	@Override
	public boolean accepts(ResourceLocation model)
	{
		return model.getNamespace().equals(ImmersiveAtomic.MODID) && model.getPath().endsWith(".obj");
	}

	@Override
	public IModel loadModel(ResourceLocation model) throws Exception
	{
		String path = model.getPath();
		if(!path.endsWith(MIRRORED) || exists(model))
			return OBJLoader.INSTANCE.loadModel(model);
		ResourceLocation normal = new ResourceLocation(model.getNamespace(), path.substring(0, path.length() - MIRRORED.length()) + ".obj");
		try(IResource r = manager.getResource(normal))
		{
			byte[] obj = ObjMirror.mirror(IOUtils.toString(r.getInputStream(), "UTF-8")).getBytes(StandardCharsets.UTF_8);
			return new OBJModel.Parser(new SimpleResource(r.getResourcePackName(), new ResourceLocation(model.getNamespace(), path),
					new ByteArrayInputStream(obj), null, null), manager).parse();
		}
	}

	/** A resource pack may still bring its own mirrored model. */
	boolean exists(ResourceLocation file) throws java.io.IOException
	{
		try(IResource r = manager.getResource(new ResourceLocation(file.getNamespace(), file.getPath())))
		{
			return true;
		}
		catch(FileNotFoundException e)
		{
			return false;
		}
	}
}
