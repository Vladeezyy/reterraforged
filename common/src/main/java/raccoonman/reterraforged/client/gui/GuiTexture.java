package raccoonman.reterraforged.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * A texture drawn by the mod (the preset preview, the preset maps): pixels in memory, uploaded when they change.
 * 26.4 has no DynamicTexture; this is what vanilla's FaviconTexture does, with the GPU texture kept between uploads.
 */
public final class GuiTexture implements AutoCloseable {
	private final Identifier id;
	private final NativeImage pixels;
	private final TextureResources resources;

	public GuiTexture(Identifier id, String label, int width, int height, FilterMode filter) {
		this.id = id;
		this.pixels = new NativeImage(width, height, false);
		this.resources = TextureResources.from2dImage(() -> label, this.pixels, RenderSystem.getSamplerCache().getRepeat(filter));
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(this.resources));
	}

	public Identifier id() {
		return this.id;
	}

	public NativeImage getPixels() {
		return this.pixels;
	}

	public void upload() {
		this.pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.resources.texture());
	}

	/** Unregisters and frees it: the TextureManager does not close an external texture itself */
	@Override
	public void close() {
		Minecraft.getInstance().getTextureManager().release(this.id);
		this.resources.close();
		this.pixels.close();
	}
}
