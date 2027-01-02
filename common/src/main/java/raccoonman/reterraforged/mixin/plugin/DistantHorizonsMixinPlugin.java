package raccoonman.reterraforged.mixin.plugin;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import raccoonman.reterraforged.platform.ModLoaderUtil;

/**
 * The mixins into Distant Horizons' own classes, which are no API: a config of their own that is not required, so a DH
 * version whose classes changed only loses them (its far land is then as DH makes it) and the game starts all the same.
 */
public class DistantHorizonsMixinPlugin implements IMixinConfigPlugin {
	private static final String HEIGHT_FINDER = "com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return true;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	// listed here and not in the config: a missing class (DH before 3.5) is then no warning in the log
	@Override
	public List<String> getMixins() {
		return ModLoaderUtil.isLoaded("distanthorizons") && exists(HEIGHT_FINDER) ? List.of("MixinRoughSurfaceHeightFinder", "MixinRoughSurfaceBlockRequest", "MixinRoughSurfaceGenerator") : null;
	}

	private static boolean exists(String name) {
		try {
			return MixinService.getService().getBytecodeProvider().getClassNode(name) != null;
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
