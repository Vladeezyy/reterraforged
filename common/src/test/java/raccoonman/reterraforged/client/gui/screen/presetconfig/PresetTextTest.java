package raccoonman.reterraforged.client.gui.screen.presetconfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

class PresetTextTest {
	private static final JsonElement PRESET = JsonParser.parseString("{\"world\":{\"continent\":{\"continentScale\":4321,\"continentType\":\"MULTI_IMPROVED\"},\"properties\":{\"seaLevel\":63}},\"rivers\":{\"riverCount\":11},\"values\":[0.125,-3,true]}");

	@Test
	void whatIsWrittenIsRead() throws IOException {
		PresetText.Named read = PresetText.read(PresetText.write("Мой пресет 1", PRESET));
		assertEquals("Мой пресет 1", read.name());
		assertEquals(PRESET, read.preset());
	}

	@Test
	void theCodeIsFoundInAMessage() throws IOException {
		String code = PresetText.write("Hills", PRESET).split("\n")[1];
		assertEquals(PRESET, PresetText.read("look at this:\n" + code + " what do you think?").preset());
		assertEquals(PRESET, PresetText.read("`" + code + "`").preset());
		assertEquals(PRESET, PresetText.read("> " + code + "\r\n\r\nnice\r\n").preset());
		// a line broken by a chat or a mail
		int half = code.length() / 2;
		assertEquals(PRESET, PresetText.read(code.substring(0, half) + "\n" + code.substring(half)).preset());
	}

	@Test
	void aPresetFilesJsonIsReadToo() throws IOException {
		assertEquals(PRESET, PresetText.read(" " + PRESET + "\n").preset());
	}

	@Test
	void otherTextIsNoPreset() throws IOException {
		assertNull(PresetText.read(""));
		assertNull(PresetText.read("hello RTF"));
		assertNull(PresetText.read("{\"a\":1}"));
	}

	@Test
	void aDamagedCodeIsRefused() throws IOException {
		String text = PresetText.write("Hills", PRESET);
		assertThrows(IOException.class, () -> PresetText.read(text.substring(0, text.length() - 12)));
		assertThrows(IOException.class, () -> PresetText.read("RTF1:AAAA"));
		assertThrows(IOException.class, () -> PresetText.read("RTF1:abcdefghijklmnop"));
	}

	@Test
	void theTextFitsInAChatMessage() throws IOException {
		assertTrue(PresetText.write("Hills", PRESET).length() < 300);
	}
}
