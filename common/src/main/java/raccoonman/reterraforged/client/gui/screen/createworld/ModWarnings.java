package raccoonman.reterraforged.client.gui.screen.createworld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;

/**
 * The installed mods that are known to spoil a ReTerraForged world, for a line on the create world screen. It only tells:
 * the world can be made all the same. Only mods whose problem was seen in a test are listed.
 */
public final class ModWarnings {
	private static final List<Entry> KNOWN = List.of(
		// its noise router takes the place of ours when its datapack is above the preset (3.0.28 on 1.21.1, 3.0.19 on 1.21.11)
		new Entry("tectonic", "Tectonic", RTFTranslationKeys.GUI_MOD_WARNING_TERRAIN),
		// one to two minutes before "Preparing spawn area"
		new Entry("roadweaver", "Road Weaver", RTFTranslationKeys.GUI_MOD_WARNING_SLOW_CREATION)
	);

	private ModWarnings() {
	}

	private record Entry(String id, String name, String reason) {
	}

	/** What the line names and what its tooltip says about it */
	public record Warning(Component name, Component text) {
	}

	/** One per problem, empty without one */
	public static List<Warning> find(Predicate<String> loaded, RegistryAccess registries) {
		List<Warning> warnings = new ArrayList<>();
		boolean replaced = isTerrainReplaced(registries), named = false;
		for (Entry entry : KNOWN) {
			if (loaded.test(entry.id())) {
				// whose land it is depends on the order of the datapacks: on this screen the preset usually lies on top
				boolean terrain = entry.reason().equals(RTFTranslationKeys.GUI_MOD_WARNING_TERRAIN);
				String reason = terrain && !replaced ? RTFTranslationKeys.GUI_MOD_WARNING_TERRAIN_UNUSED : entry.reason();
				warnings.add(new Warning(Component.literal(entry.name()), Component.translatable(reason, entry.name())));
				named |= terrain;
			}
		}
		// any other mod or datapack with overworld noise settings of its own on top of the preset's
		if (replaced && !named) {
			warnings.add(new Warning(Component.translatable(RTFTranslationKeys.GUI_MOD_WARNING_UNKNOWN), Component.translatable(RTFTranslationKeys.GUI_MOD_WARNING_TERRAIN_UNKNOWN)));
		}
		return warnings;
	}

	public static boolean isTerrainReplaced(RegistryAccess registries) {
		return registries.lookup(Registries.NOISE_SETTINGS).flatMap((settings) -> settings.get(NoiseGeneratorSettings.OVERWORLD)).filter((settings) -> {
			Set<DensityFunction> visited = Collections.newSetFromMap(new IdentityHashMap<>());
			boolean[] ours = { false };
			new DfRewriteRule() {

				@Override
				public DensityFunction rewrite(DensityFunction function) {
					if (function instanceof CellSampler.Marker) {
						ours[0] = true;
					} else if (!ours[0] && visited.add(function)) {
						function.rewriteChildren(this);
					}
					return function;
				}
			}.rewrite(settings.value().noiseRouter().finalDensity());
			return !ours[0];
		}).isPresent();
	}

	/** The names, or how many when they do not fit */
	public static Component title(List<Warning> warnings, Font font, int width) {
		MutableComponent names = Component.empty();
		for (Warning warning : warnings) {
			if (warning != warnings.get(0)) {
				names.append(", ");
			}
			names.append(warning.name());
		}
		Component title = Component.translatable(RTFTranslationKeys.GUI_MOD_WARNING_TITLE, names).withStyle(ChatFormatting.GOLD);
		return font.width(title) <= width ? title : Component.translatable(RTFTranslationKeys.GUI_MOD_WARNING_TITLE, warnings.size()).withStyle(ChatFormatting.GOLD);
	}

	public static Component tooltip(List<Warning> warnings) {
		MutableComponent text = Component.empty();
		for (Warning warning : warnings) {
			text.append(warning.text()).append("\n\n");
		}
		return text.append(Component.translatable(RTFTranslationKeys.GUI_MOD_WARNING_HINT).withStyle(ChatFormatting.GRAY));
	}
}
