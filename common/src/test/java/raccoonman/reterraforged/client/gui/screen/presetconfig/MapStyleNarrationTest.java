package raccoonman.reterraforged.client.gui.screen.presetconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Optional;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;

// the map style button shows only its value: the name the narrator reads was null
class MapStyleNarrationTest {

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everyStyleHasANameForTheNarrator() {
		for (RenderMode style : MapStyles.ALL) {
			CycleButton<RenderMode> button = PresetWidgets.createCycle(MapStyles.ALL, style, Optional.empty(), (b, value) -> {}, RenderMode::name);
			// "%s button" around "name: value"
			TranslatableContents whole = assertInstanceOf(TranslatableContents.class, button.createDefaultNarrationMessage().getContents());
			TranslatableContents narration = assertInstanceOf(TranslatableContents.class, assertInstanceOf(Component.class, whole.getArgs()[0]).getContents());
			assertEquals("options.generic_value", narration.getKey());
			for (Object part : narration.getArgs()) assertInstanceOf(Component.class, part);
			assertEquals(button.getMessage(), narration.getArgs()[1]);
		}
	}
}
