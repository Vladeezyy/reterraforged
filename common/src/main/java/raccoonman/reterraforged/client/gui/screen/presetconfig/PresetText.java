package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * A preset as one line of text for a chat message: a line for people, then "RTF1:" and the preset's JSON, compressed and
 * in Base64. The compressor starts from a dictionary, Default's JSON as it was when the format was made, so a preset
 * takes a few hundred characters; the text still has every setting. The dictionary never changes: another one needs
 * another number after "RTF".
 */
final class PresetText {
	private static final String MARK = "RTF1:";
	private static final Pattern CODE = Pattern.compile(MARK + "\\s*([A-Za-z0-9_\\-\\s]+)");
	private static final String DICTIONARY = "/assets/reterraforged/preset_text_1.json";
	// a preset is some 20 KB; nothing pasted may fill the memory
	private static final int MAX_BYTES = 1 << 20;

	private PresetText() {
	}

	record Named(String name, JsonElement preset) {
	}

	static String write(String name, JsonElement preset) throws IOException {
		JsonObject root = new JsonObject();
		root.addProperty("name", name);
		root.add("preset", sorted(preset));
		Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
		try {
			deflater.setDictionary(dictionary());
			deflater.setInput(root.toString().getBytes(StandardCharsets.UTF_8));
			deflater.finish();
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			while(!deflater.finished()) {
				out.write(buffer, 0, deflater.deflate(buffer));
			}
			return "ReTerraForged preset \"" + name + "\"\n" + MARK + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
		} finally {
			deflater.end();
		}
	}

	/** The preset in a text, or null when there is none: the code anywhere in it, or a preset file's own JSON */
	static Named read(String text) throws IOException {
		Matcher matcher = CODE.matcher(text);
		try {
			if(matcher.find()) {
				byte[] packed = Base64.getUrlDecoder().decode(code(text, matcher));
				JsonElement root = JsonParser.parseString(new String(unpack(packed), StandardCharsets.UTF_8));
				if(root.isJsonObject() && root.getAsJsonObject().get("preset") instanceof JsonObject preset) {
					JsonElement name = root.getAsJsonObject().get("name");
					return new Named(name != null && name.isJsonPrimitive() ? name.getAsString() : "", preset);
				}
				return null;
			}
			String json = text.strip();
			if(json.startsWith("{") && json.length() <= MAX_BYTES && JsonParser.parseString(json) instanceof JsonObject preset && preset.has("world")) {
				return new Named("", preset);
			}
		} catch(IllegalArgumentException | DataFormatException | JsonParseException e) {
			throw new IOException("damaged or incomplete preset text", e);
		}
		return null;
	}

	// in the dictionary's order
	private static JsonElement sorted(JsonElement element) {
		if(!(element instanceof JsonObject object)) {
			return element;
		}
		JsonObject sorted = new JsonObject();
		object.keySet().stream().sorted().forEach((key) -> sorted.add(key, sorted(object.get(key))));
		return sorted;
	}

	// a chat may break the line; words after the code on the same line are not part of it
	private static String code(String text, Matcher matcher) {
		StringBuilder code = new StringBuilder();
		for(String line : matcher.group(1).split("\\R")) {
			String part = line.strip();
			int space = part.indexOf(' ');
			code.append(space < 0 ? part : part.substring(0, space));
			// the lines of a broken code are long; a short one is its end
			if(space >= 0 || part.isEmpty() && code.length() > 0) {
				break;
			}
		}
		return code.toString();
	}

	private static byte[] unpack(byte[] packed) throws IOException, DataFormatException {
		Inflater inflater = new Inflater(true);
		try {
			inflater.setDictionary(dictionary());
			inflater.setInput(packed);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			while(!inflater.finished()) {
				int count = inflater.inflate(buffer);
				if(count == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
					throw new IOException("damaged or incomplete preset text");
				}
				out.write(buffer, 0, count);
				if(out.size() > MAX_BYTES) {
					throw new IOException("the preset text is too long");
				}
			}
			return out.toByteArray();
		} finally {
			inflater.end();
		}
	}

	private static byte[] dictionary() throws IOException {
		try(InputStream in = PresetText.class.getResourceAsStream(DICTIONARY)) {
			if(in == null) {
				throw new IOException("missing " + DICTIONARY);
			}
			return in.readAllBytes();
		}
	}
}
