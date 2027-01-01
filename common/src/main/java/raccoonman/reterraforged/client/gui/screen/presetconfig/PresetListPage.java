package raccoonman.reterraforged.client.gui.screen.presetconfig;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import com.mojang.blaze3d.Blaze3D;
import com.mojang.serialization.DataResult.Error;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.util.internal.StringUtil;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.Toasts;
import raccoonman.reterraforged.client.gui.Tooltips;
import raccoonman.reterraforged.client.gui.screen.page.BisectedPage;
import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen.Page;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.client.gui.widget.Label;
import raccoonman.reterraforged.client.gui.widget.WidgetList.Entry;
import raccoonman.reterraforged.mixin.ScreenInvoker;
import raccoonman.reterraforged.client.gui.widget.WidgetList;
import raccoonman.reterraforged.data.worldgen.preset.PresetDiff;
import raccoonman.reterraforged.data.worldgen.preset.StructureOriginals;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;
import raccoonman.reterraforged.platform.ConfigUtil;

public class PresetListPage extends BisectedPage<PresetConfigScreen, PresetEntry, AbstractWidget> {
	private static final Path PRESET_PATH = ConfigUtil.rtf("presets");
	private static final Path EXPORT_PATH = ConfigUtil.rtf("exports");
	private static final Path LEGACY_PRESET_PATH = ConfigUtil.legacy("presets");
	// the strings of this page; the texts are in the language files
	public static final String GUI_BUTTON_COPY_WORLD_INFO = RTFCommon.MOD_ID + ".gui.button.copyWorldInfo";
	public static final String GUI_BUTTON_COPY_WORLD_INFO_SUCCESS = GUI_BUTTON_COPY_WORLD_INFO + ".success";
	public static final String GUI_BUTTON_RANDOM = RTFCommon.MOD_ID + ".gui.button.randomPreset";
	public static final String GUI_BUTTON_COPY_TEXT = RTFCommon.MOD_ID + ".gui.button.copyPresetText";
	public static final String GUI_BUTTON_PASTE_TEXT = RTFCommon.MOD_ID + ".gui.button.pastePresetText";
	public static final String GUI_PRESET_INFO_DIFFERS = RTFCommon.MOD_ID + ".gui.presetInfo.differs";
	public static final String GUI_PRESET_INFO_SAME = RTFCommon.MOD_ID + ".gui.presetInfo.same";

	private static final int MAP_STYLE_HEIGHT = 20;
	private static final int PANEL = 0x55000000;

	private EditBox input;
	// the widths of the list and of the map's column, from the names in the list
	@Nullable
	private PresetListLayout layout;
	private Button createPreset;
	private Button deletePreset;
	private Button exportAsDatapack;
	private Button copyPreset;
	private Button openPresetFolder;
	private Button openExportFolder;
	private Button copyWorldInfo;
	private Button copyText;
	// the look of the maps, over the preset's map
	private CycleButton<RenderMode> mapStyle;
	// selected when the list is shown: the preset whose settings pages "<<" came back from, by its working key (two
	// presets may be shown with the same name), or by name when only that is known
	@Nullable
	private final String selectName;
	@Nullable
	private final String selectKey;
	@Nullable
	private PresetEntry selected;

	public PresetListPage(PresetConfigScreen screen) {
		this(screen, null, null);
	}

	// by name: the preset of the settings pages left last, if it has that name (WorldSettingsPage's "<<")
	public PresetListPage(PresetConfigScreen screen, @Nullable String selectName) {
		this(screen, selectName, screen.lastEdited());
	}

	public PresetListPage(PresetConfigScreen screen, PresetEntry select) {
		this(screen, select.getName().getString(), select.workingKey());
	}

	private PresetListPage(PresetConfigScreen screen, @Nullable String selectName, @Nullable String selectKey) {
		super(screen);
		this.selectName = selectName;
		this.selectKey = selectKey;

		try {
			if(!Files.exists(PRESET_PATH)) Files.createDirectory(PRESET_PATH);
			if(!Files.exists(EXPORT_PATH)) Files.createDirectory(EXPORT_PATH);
		} catch(IOException e) {
			RTFCommon.LOGGER.error("Could not create the presets folder {} or the export folder {}", PRESET_PATH, EXPORT_PATH, e);
		}
	}

	@Override
	public Component title() {
		return Component.translatable(RTFTranslationKeys.GUI_SELECT_PRESET_TITLE);
	}

	@Override
	public void init() {
		super.init();

		this.input = PresetWidgets.createEditBox(this.screen.font, (text) -> {
			boolean isValid = this.isValidPresetName(text);
			final int white = 14737632;
			final int red = 0xFFFF3F30;
			this.createPreset.active = isValid;
			this.input.setTextColor(isValid ? white : red);
		}, Component.translatable(RTFTranslationKeys.GUI_INPUT_PROMPT).withStyle(ChatFormatting.DARK_GRAY));
		this.createPreset = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_CREATE, () -> {
			new PresetEntry(Component.literal(this.input.getValue()), Presets.makeDefault(), false, this).save();
			this.rebuildPresets();
			this.input.setValue(StringUtil.EMPTY_STRING);
		});
		this.createPreset.active = this.isValidPresetName(this.input.getValue());
		this.copyPreset = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_COPY, () -> {
			PresetEntry preset = this.screen.editable(this.left.getSelected().getWidget());
			this.add(this.numbered(fileName(preset.getName().getString())), preset.getPreset().copy());
		});
		Button random = PresetWidgets.createThrowingButton(GUI_BUTTON_RANDOM, () -> {
			this.add(this.numbered(Component.translatable(GUI_BUTTON_RANDOM + ".name").getString()), RandomPreset.make(ThreadLocalRandom.current()));
		});
		random.setTooltip(Tooltips.create(Tooltips.translationKey(GUI_BUTTON_RANDOM)));
		this.copyText = PresetWidgets.createThrowingButton(GUI_BUTTON_COPY_TEXT, () -> {
			PresetEntry entry = this.left.getSelected().getWidget();
			JsonElement json = Preset.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, this.screen.current(entry)).getOrThrow(IOException::new);
			String text = PresetText.write(entry.getName().getString(), json);
			this.screen.minecraft.keyboardHandler.setClipboard(text);
			Toasts.notify(GUI_BUTTON_COPY_TEXT + ".success", entry.getName(), SystemToastId.WORLD_BACKUP);
		});
		this.copyText.setTooltip(Tooltips.create(Tooltips.translationKey(GUI_BUTTON_COPY_TEXT)));
		Button pasteText = PresetWidgets.createThrowingButton(GUI_BUTTON_PASTE_TEXT, () -> {
			PresetText.Named pasted = PresetText.read(this.screen.minecraft.keyboardHandler.getClipboard());
			if(pasted == null) {
				throw new IOException(Component.translatable(GUI_BUTTON_PASTE_TEXT + ".none").getString());
			}
			Preset preset = Preset.DIRECT_CODEC.parse(JsonOps.INSTANCE, pasted.preset()).getOrThrow(IOException::new);
			// for a new world, as the files of the presets folder
			preset.world().properties.upgradeGeneration();
			String name = fileName(pasted.name());
			this.add(PresetNames.isValid(name) && this.isFree(name) ? name : this.numbered(name), preset);
		});
		pasteText.setTooltip(Tooltips.create(Tooltips.translationKey(GUI_BUTTON_PASTE_TEXT)));
		this.deletePreset = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_DELETE, () -> {
			PresetEntry preset = this.left.getSelected().getWidget();
			this.screen.minecraft.gui.setScreen(new ConfirmScreen((confirmed) -> {
				if(confirmed) {
					Toasts.tryOrToast(Tooltips.failTranslationKey(RTFTranslationKeys.GUI_BUTTON_DELETE), () -> {
						Files.delete(preset.getPath());
						this.screen.forget(preset);
					});
				}
				this.screen.minecraft.gui.setScreen(this.screen);
			}, Component.translatable(RTFTranslationKeys.GUI_BUTTON_DELETE_CONFIRM), preset.getName()));
		});
		this.openPresetFolder = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_OPEN_PRESET_FOLDER, () -> {
			Blaze3D.openPath(PRESET_PATH);
			this.rebuildPresets();
		});
		this.openExportFolder = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_OPEN_EXPORT_FOLDER, () -> {
			Blaze3D.openPath(EXPORT_PATH);
			this.rebuildPresets();
		});
		this.exportAsDatapack = PresetWidgets.createThrowingButton(RTFTranslationKeys.GUI_BUTTON_EXPORT_AS_DATAPACK, () -> {
			PresetEntry preset = this.screen.editable(this.left.getSelected().getWidget());
			Path path = inside(EXPORT_PATH, fileName(preset.getName().getString()) + ".zip");
			// in the background: the button waits for it, the rest of the screen does not
			this.exportAsDatapack.active = false;
			this.screen.exportAsDatapack(path, preset, (error) -> {
				Toasts.tryOrToast(Tooltips.failTranslationKey(RTFTranslationKeys.GUI_BUTTON_EXPORT_AS_DATAPACK), () -> {
					if(error != null) {
						throw error;
					}
					Toasts.notify(RTFTranslationKeys.GUI_BUTTON_EXPORT_SUCCESS, Component.literal(path.toString()), SystemToastId.WORLD_BACKUP);
				});
				// the list shown now (the tabs make a new one), if the screen is still open; the toast comes in any case
				if(this.screen.minecraft.gui.screen() == this.screen && this.screen.getCurrentPage() instanceof PresetListPage list) {
					list.exportAsDatapack.active = list.selected != null;
				}
			});
		});

		this.copyWorldInfo = PresetWidgets.createThrowingButton(GUI_BUTTON_COPY_WORLD_INFO, () -> {
			PresetEntry entry = this.left.getSelected().getWidget();
			this.screen.minecraft.keyboardHandler.setClipboard(this.worldInfo(entry));
			Toasts.notify(GUI_BUTTON_COPY_WORLD_INFO_SUCCESS, entry.getName(), SystemToastId.WORLD_BACKUP);
		});
		this.copyWorldInfo.setTooltip(Tooltips.create(Tooltips.translationKey(GUI_BUTTON_COPY_WORLD_INFO)));

		this.right.addWidget(this.input);
		this.right.addWidget(this.createPreset);
		this.right.addWidget(random);
		this.right.addWidget(this.copyPreset);
		this.right.addWidget(this.deletePreset);
		this.right.addWidget(this.copyText);
		this.right.addWidget(pasteText);
		this.right.addWidget(this.openPresetFolder);
		this.right.addWidget(this.openExportFolder);
		this.right.addWidget(this.exportAsDatapack);
		this.right.addWidget(this.copyWorldInfo);

		this.mapStyle = PresetWidgets.createCycle(MapStyles.ALL, MapStyles.current(), Optional.empty(), (button, style) -> {
			MapStyles.choose(style);
			this.screen.previewMode = style;
			this.selectPreset(this.selected);
		}, RenderMode::name);
		this.mapStyle.setHeight(MAP_STYLE_HEIGHT);
		((ScreenInvoker) this.screen).invokeAddRenderableWidget(this.mapStyle);

		this.left.setRenderSelected(true);
		this.left.onSelect(this::selectPreset);

		try {
			this.rebuildPresets();
		} catch (IOException e) {
			RTFCommon.LOGGER.error("Could not list the presets", e);
		}
	}

	@Override
	public Optional<Page> previous() {
		return Optional.empty();
	}

	@Override
	public Optional<Page> next() {
		return Optional.ofNullable(this.left).map(WidgetList::getSelected).map((e) -> {
			return new WorldSettingsPage(this.screen, this.screen.editable(e.getWidget()));
		});
	}

	@Override
	public void onDone() {
		super.onDone();

		Entry<PresetEntry> selected = this.left.getSelected();
		if(selected != null) {
			Toasts.tryOrToast(RTFTranslationKeys.GUI_CREATE_WORLD_APPLY_FAILED, () -> this.screen.applyPreset(this.screen.editable(selected.getWidget())));
		}
	}

	private void selectPreset(@Nullable PresetEntry entry) {
		// the selected preset is drawn yellow with a marker (and framed by the list): nothing showed which one it was
		if(this.selected != null) {
			this.selected.setMessage(this.selected.getName());
		}
		this.selected = entry;
		if(entry != null) {
			entry.setMessage(Component.literal("» ").append(entry.getName().copy().withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.YELLOW));
		}
		boolean active = entry != null;
		this.screen.infoPanel.show(entry != null ? this.info(entry) : null);

		this.screen.doneButton.active = active;
		this.copyWorldInfo.active = active;
		this.copyText.active = active;
		this.copyPreset.active = active;
		this.deletePreset.active = active && !entry.isBuiltin();
		this.exportAsDatapack.active = active && !this.screen.isExporting();
		this.screen.nextButton.active = active;
	}

	private void rebuildPresets() throws IOException {
		this.selectPreset(null);

		List<PresetEntry> entries = new ArrayList<>();
		entries.addAll(this.listPresets(PRESET_PATH));
		// TerraForged's folder: the same name in the mod's own folder wins
		for(PresetEntry legacy : this.listPresets(LEGACY_PRESET_PATH)) {
			if(entries.stream().noneMatch((entry) -> PresetNames.sameFile(entry.getName().getString(), legacy.getName().getString()))) {
				entries.add(legacy);
			}
		}

		// as in ReTerraForged 0.0.6: "Default" is TerraForged's default
		for(BuiltinPresets.Builtin builtin : BuiltinPresets.ALL) {
			entries.add(PresetEntry.builtin(builtin.id(), Component.translatable(builtin.nameKey()).withStyle(ChatFormatting.GRAY), builtin.factory().get(), this));
		}
		this.left.replaceEntries(entries.stream().map(WidgetList.Entry::new).toList());
		this.layoutColumns();
		if(this.selectName != null) {
			Entry<PresetEntry> found = null;
			for(Entry<PresetEntry> entry : this.left.children()) {
				PresetEntry preset = entry.getWidget();
				if(!preset.getName().getString().equals(this.selectName)) {
					continue;
				}
				if(preset.workingKey().equals(this.selectKey)) {
					found = entry;
					break;
				}
				if(found == null) {
					found = entry;
				}
			}
			if(found != null) {
				this.left.setSelected(found);
				this.selectPreset(found.getWidget());
			}
		}
	}

	// the map and description of the preset, with the settings it has on this screen (edits not yet saved too)
	private PresetInfoPanel.Shown info(PresetEntry entry) {
		Preset preset = this.screen.current(entry);
		long seed = this.screen.getSettings().options().seed();
		// the settings as text: an edited preset gets a new map, the same settings under another name share one
		String json = Preset.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, preset).result().map(JsonElement::toString).orElse("unencodable:" + entry.workingKey());
		PresetMapDrawer.Input input = new PresetMapDrawer.Input(preset.copy(), this.screen.getSettings().worldgenLoadContext(), seed, MapStyles.current());
		return new PresetInfoPanel.Shown(input.style() + "|" + seed + "|" + json, input, this.description(entry, preset));
	}

	private Component description(PresetEntry entry, Preset preset) {
		if(entry.builtinId() != null) {
			for(BuiltinPresets.Builtin builtin : BuiltinPresets.ALL) {
				if(builtin.id().equals(entry.builtinId())) {
					return Component.translatable(builtin.descriptionKey());
				}
			}
		}
		int differences = this.differences(preset).size();
		return differences == 0 ? Component.translatable(GUI_PRESET_INFO_SAME) : Component.translatable(GUI_PRESET_INFO_DIFFERS, differences);
	}

	// the structure sets the structures page filled with their own values are no difference (StructureOriginals)
	private StructureOriginals originals() {
		try {
			return StructureOriginals.of(this.screen.getSettings().worldgenLoadContext());
		} catch(RuntimeException e) {
			RTFCommon.LOGGER.error("Could not read the structure sets of the world", e);
			return StructureOriginals.NONE;
		}
	}

	private List<String> differences(Preset preset) {
		try {
			return PresetDiff.lines(preset, this.originals());
		} catch(RuntimeException e) {
			RTFCommon.LOGGER.error("Could not compare the preset with Default", e);
			return List.of("(could not compare with Default: " + e + ")");
		}
	}

	private String worldInfo(PresetEntry entry) {
		Preset preset = this.screen.current(entry);
		String source = entry.builtinId() != null ? "built-in " + entry.builtinId() : entry.isBuiltin() ? "built-in" : entry.getPath().getFileName().toString();
		// a player's file with a built-in preset's settings
		if(entry.builtinId() == null) {
			try {
				source += PresetDiff.builtInName(preset, this.originals()).map((name) -> ", the settings of built-in " + name).orElse("");
			} catch(RuntimeException e) {
				RTFCommon.LOGGER.error("Could not compare the preset with the built-in ones", e);
			}
		}
		String game = "Minecraft " + SharedConstants.getCurrentVersion().name() + ", " + CopyWorldInfo.loader();
		return CopyWorldInfo.text(CopyWorldInfo.modVersion(), game, this.screen.getSettings().options().seed(), entry.getName().getString(), source, this.differences(preset));
	}

	// the list as wide as its names, the map and description between it and the buttons (PresetListLayout). Again after
	// every change of the list: a new preset may have a longer name
	private void layoutColumns() {
		int namesWidth = 0;
		int marker = this.screen.font.width("» ");
		for(Entry<PresetEntry> entry : this.left.children()) {
			namesWidth = Math.max(namesWidth, this.screen.font.width(entry.getWidget().getName()) + marker);
		}
		int total = this.right.getX() - this.left.getX() - 4;
		this.layout = PresetListLayout.split(total, namesWidth);
		this.left.setWidth(this.layout.listWidth());
		// the rows are placed when they are added and when the list scrolls, not when they are drawn (since 1.21.9)
		this.left.setScrollAmount(this.left.scrollAmount());
		this.mapStyle.visible = this.layout.infoWidth() > 0;
		this.mapStyle.setWidth(Math.max(0, this.layout.infoWidth() - 8));
		this.mapStyle.setPosition(this.infoX() + 4, this.left.getY() + 4);
	}

	private int infoX() {
		return this.left.getX() + this.left.getWidth() + PresetListLayout.GAP;
	}

	// PresetConfigScreen.extractRenderState: the column between the list and the buttons, the list's height
	void extractInfo(GuiGraphicsExtractor graphics) {
		if(this.layout == null || this.layout.infoWidth() <= 0) {
			this.screen.infoPanel.noRoom(this.layout != null ? this.layout.infoWidth() : 0);
			return;
		}
		int x = this.infoX(), right = x + this.layout.infoWidth();
		int button = this.left.getY() + 4, buttonEnd = button + MAP_STYLE_HEIGHT;
		int top = buttonEnd + 4;
		int bottom = this.left.getBottom() - 4;
		// the same dark panel as the lists either side, around the button: it is drawn already and would look disabled
		graphics.fill(x, this.left.getY(), right, button, PANEL);
		graphics.fill(x, button, x + 4, buttonEnd, PANEL);
		graphics.fill(right - 4, button, right, buttonEnd, PANEL);
		graphics.fill(x, buttonEnd, right, this.left.getBottom(), PANEL);
		this.screen.infoPanel.extractRenderState(graphics, x + 4, top, this.layout.infoWidth() - 8, bottom - top);
	}

	// for the GUI test: the settings in a text of "Copy as text", empty if there are none
	public static String presetOfText(String text) {
		try {
			PresetText.Named named = PresetText.read(text);
			return named != null ? named.preset().toString() : "";
		} catch(IOException e) {
			return "";
		}
	}

	// for the GUI test: the selected preset's map is drawn, or could not be, and why not
	public boolean infoMapShown() {
		return this.screen.infoPanel.mapShown();
	}

	public int infoEmptyFrames() {
		return this.screen.infoPanel.emptyFrames();
	}

	public boolean infoMapFailed() {
		return this.screen.infoPanel.mapFailed();
	}

	public String infoDiagnosis() {
		return "screen " + this.screen.width + "x" + this.screen.height + " (GUI scale " + this.screen.minecraft.getWindow().getGuiScale() + "), info column " + (this.layout != null ? this.layout.infoWidth() : -1) + " wide: " + this.screen.infoPanel.diagnosis();
	}

	// a file name from a preset's shown name (a built-in preset's is its translation, any text): what a typed name
	// may have (PresetNames) and the brackets of a copy's number, the rest '_'
	static String fileName(String name) {
		String safe = name.replaceAll("[^\\p{L}\\p{M}\\p{N}\\-_ ()]", "_").strip();
		return safe.isEmpty() ? "preset" : safe;
	}

	// the file of that name, and only in the folder
	private static Path inside(Path folder, String fileName) throws IOException {
		Path base = folder.toAbsolutePath().normalize();
		Path file = base.resolve(fileName).normalize();
		if(!base.equals(file.getParent())) {
			throw new IOException("Not a file name in " + base + ": " + fileName);
		}
		return file;
	}

	private boolean isFree(String name) throws IOException {
		// nor the name of another preset in the list (one in TerraForged's folder): two would be shown alike
		return !Files.exists(inside(PRESET_PATH, name + ".json")) && !this.hasPresetWithName(name);
	}

	private String numbered(String name) throws IOException {
		// a pasted name may be any length
		String base = name.length() > 48 ? name.substring(0, name.offsetByCodePoints(0, Math.min(40, name.codePointCount(0, name.length())))).strip() : name;
		int counter = 1;
		while(!this.isFree(base + " (" + counter + ")")) {
			counter++;
		}
		return base + " (" + counter + ")";
	}

	// a new preset in the presets folder, selected in the list
	private void add(String name, Preset preset) throws IOException {
		PresetEntry added = new PresetEntry(Component.literal(name), preset, false, this);
		added.save();
		this.rebuildPresets();
		for(Entry<PresetEntry> entry : this.left.children()) {
			if(entry.getWidget().workingKey().equals(added.workingKey())) {
				this.left.setSelected(entry);
				this.left.reveal(entry.getWidget());
				break;
			}
		}
	}

	private boolean isValidPresetName(String text) {
		// the file too: on macOS and Windows "Foo" would overwrite "foo"
		return PresetNames.isValid(text) && !this.hasPresetWithName(text) && !Files.exists(PRESET_PATH.resolve(text + ".json"));
	}

	private boolean hasPresetWithName(String name) {
		return this.left.children().stream().filter((entry) -> {
			return PresetNames.sameFile(entry.getWidget().getName().getString(), name);
		}).findAny().isPresent();
	}

	private List<PresetEntry> listPresets(Path path) throws IOException	{
		List<PresetEntry> presets = new ArrayList<>();
		if(Files.exists(path)) {
			// the presets' JSON files (not a temporary file a failed save left); the listing is closed (Files.list keeps
			// the directory open until it is)
			List<Path> files;
			try (java.util.stream.Stream<Path> listing = Files.list(path)) {
				files = listing.filter(Files::isRegularFile).filter(p -> p.getFileName().toString().endsWith(".json")).toList();
			}
			for(Path presetPath : files) {
				// a broken or foreign file in the presets folder (not JSON, another encoding, not a preset) is skipped:
				// the JSON parser throws for it, which used to crash the game when the preset screen opened
				try(Reader reader = Files.newBufferedReader(presetPath)) {
					String fileName = presetPath.getFileName().toString();
					String base = fileName.substring(0, fileName.length() - ".json".length());
					DataResult<Preset> result = Preset.DIRECT_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader));
					Optional<Error<Preset>> error = result.error();
					if(error.isPresent()) {
						RTFCommon.LOGGER.error("Skipping preset {}: {}", presetPath.getFileName(), error.get().message());
						continue;
					}
					Preset preset = result.result().get();
					// a preset of the library makes a new world: the current fixes (an existing world's datapack keeps its version)
					preset.world().properties.upgradeGeneration();
					PresetEntry entry = new PresetEntry(Component.literal(base), preset, false, this);
					entry.path = presetPath;
					presets.add(entry);
				} catch(IOException | RuntimeException e) {
					RTFCommon.LOGGER.error("Skipping preset {}: {}", presetPath.getFileName(), e.toString());
				}
			}
		}
		return presets;
	}

	public static class PresetEntry extends Label {
		private final Component name;
		private final Preset preset;
		private final boolean builtin;
		// a built-in preset's own id (BuiltinPresets), whatever its name is in the game's language
		@Nullable
		private String builtinId;
		// the file it was read from (the presets folder or TerraForged's); null: a new one in the presets folder
		@Nullable
		private Path path;
		// the tooltip with the whole name is set (AbstractWidget has no getTooltip in this Minecraft version)
		private boolean nameTooltip;

		public PresetEntry(Component name, Preset preset, boolean builtin, OnPress onPress) {
			super(-1, -1, -1, -1, onPress, name);

			this.name = name;
			this.preset = preset;
			this.builtin = builtin;
		}

		public PresetEntry(Component name, Preset preset, boolean builtin, PresetListPage page) {
			this(name, preset, builtin, (b) -> {
				if(b instanceof PresetEntry entry) {
					page.selectPreset(entry);
				}
			});
		}

		// a name wider than the row (the list gives way to the map on large GUI scales) is cut with "...", the whole name
		// in a tooltip; it ran on under the map
		@Override
		protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
			Font font = Minecraft.getInstance().font;
			Component message = this.getMessage();
			int y = this.getY() + (this.height - 8) / 2;
			if(this.width <= 0 || font.width(message) <= this.width) {
				graphics.text(font, message, this.getX(), y, 0xFFFFFFFF);
				return;
			}
			FormattedText ellipsis = FormattedText.of("...", message.getStyle());
			FormattedText cut = font.substrByWidth(message, Math.max(0, this.width - font.width(ellipsis)));
			graphics.text(font, Language.getInstance().getVisualOrder(FormattedText.composite(cut, ellipsis)), this.getX(), y, 0xFFFFFFFF);
			if(!this.nameTooltip) {
				this.nameTooltip = true;
				this.setTooltip(Tooltip.create(this.name));
			}
		}

		static PresetEntry builtin(String id, Component name, Preset preset, PresetListPage page) {
			PresetEntry entry = new PresetEntry(name, preset, true, page);
			entry.builtinId = id;
			return entry;
		}

		@Nullable
		public String builtinId() {
			return this.builtinId;
		}

		// what the preset screen keeps its edits under: not the shown name, which two presets can share
		public String workingKey() {
			if(this.builtin && this.builtinId == null) {
				// a built-in preset made outside the list: its name is all there is
				return "builtin-name:" + this.name.getString();
			}
			return PresetNames.workingKey(this.builtinId, this.getPath());
		}

		public Component getName() {
			return this.name;
		}

		public Preset getPreset() {
			return this.preset;
		}

		public boolean isBuiltin() {
			return this.builtin;
		}

		public Path getPath() {
			return this.path != null ? this.path : PRESET_PATH.resolve(this.name.getString() + ".json");
		}

		// the same preset file with these settings
		public PresetEntry withPreset(Preset preset) {
			PresetEntry entry = new PresetEntry(this.name, preset, this.builtin, (b) -> {});
			entry.path = this.path;
			entry.builtinId = this.builtinId;
			return entry;
		}

		// encoded first, written to a temporary file and moved over the old one: the file was opened (emptied) before the
		// preset was encoded, so a failure left the player's preset an empty file
		public void save() throws IOException {
			if(!this.builtin) {
				JsonElement element = Preset.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, this.preset).result().orElseThrow(() -> new IOException("could not encode preset " + this.name.getString()));
				Path path = this.getPath();
				Path temp = path.resolveSibling(path.getFileName() + ".tmp");
				try(
					Writer writer = Files.newBufferedWriter(temp);
					JsonWriter jsonWriter = new JsonWriter(writer);
				) {
					jsonWriter.setSerializeNulls(false);
					jsonWriter.setIndent("  ");
					GsonHelper.writeValue(jsonWriter, element, null);
				}
				try {
					Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
				} catch (java.nio.file.AtomicMoveNotSupportedException e) {
					Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				}
			}
		}
	}
}
