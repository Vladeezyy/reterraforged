package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.RegistryAccess;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.gui.screen.createworld.RTFCreateWorld;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.screen.page.LinkedPageScreen;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.client.gui.Toasts;
import raccoonman.reterraforged.concurrent.LatestTask;
import raccoonman.reterraforged.data.worldgen.PresetExport;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;

public class PresetConfigScreen extends LinkedPageScreen {
	public static final String GUI_BUTTON_UNDO = RTFCommon.MOD_ID + ".gui.button.undo";
	public static final String GUI_BUTTON_REDO = RTFCommon.MOD_ID + ".gui.button.redo";
	// built-in presets as Done left them (they are not saved to files) for each create world screen, by working key
	private static final Map<CreateWorldScreen, Map<String, Preset>> EDITED_BUILTINS = new WeakHashMap<>();
	private final CreateWorldScreen parent;
	// what this screen edits, by working key (PresetNames.workingKey): copies, until Done keeps them and Cancel throws them
	// away. The pages wrote straight into the presets and saved the files when they closed, so Cancel changed the
	// player's preset all the same
	private final Map<String, PresetEntry> working = new LinkedHashMap<>();
	// the changes of each preset, for undo and redo, by working key
	private final Map<String, PresetHistory<Preset, PresetEditorPage.Place>> histories = new HashMap<>();
	@Nullable
	private Button undoButton, redoButton;
	// the preset whose settings pages were open last: "<<" back to the list selects it, not another of the same name
	@Nullable
	private String lastEdited;
	// the preset list's maps, kept while the screen is open (the list page is made again on every resize and tab)
	final PresetMaps<PresetMapDrawer.Input> maps = new PresetMaps<>(Util.backgroundExecutor(), PresetMapDrawer::draw);
	final PresetInfoPanel infoPanel = new PresetInfoPanel(this.maps);
	private final String seedBefore;
	private boolean seedChanged;
	private boolean done;
	// Export As Datapack, off the render thread; one at a time (the button waits for it), and one left running when the
	// screen closes still writes its file
	private final LatestTask<Path> exports = new LatestTask<>(Minecraft.getInstance());
	// where the preview map is looking: the same on every page, and after the window changes size
	public int previewOffsetX, previewOffsetZ;
	public int previewZoom = 68;
	// what the preview shows, the same on every page
	RenderMode previewMode = MapStyles.current();
	
	public PresetConfigScreen(CreateWorldScreen parent) {
		this.parent = parent;
		this.seedBefore = parent.getUiState().getSeed();
		this.currentPage = new PresetListPage(this);
	}
	
	// the preset list's map and description over its right column (the list's rows are one widget high each)
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
		if(this.currentPage instanceof PresetListPage list) {
			list.extractInfo(graphics);
		}
	}

	// every time another screen takes over (a question, the waiting screen, the create world screen): the map being made
	// stops and the texture is freed here, on the render thread; both come back when the list is drawn again
	@Override
	public void removed() {
		super.removed();
		this.maps.cancel();
		this.infoPanel.release();
	}

	@Override
	public void onClose() {
		super.onClose();

		if(!this.done && this.seedChanged) {
			this.parent.getUiState().setSeed(this.seedBefore);
		}
		// Done started a reload of the datapacks, and the game brings the create world screen back when it is over. Back at
		// once, that screen still had the old preset, and a quick Create New World made the world with it
		if(this.minecraft.gui.screen() == this) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}
	
	@Override
	public void onDone() {
		this.done = true;
		for(PresetEntry entry : this.working.values()) {
			if(entry.isBuiltin()) {
				EDITED_BUILTINS.computeIfAbsent(this.parent, (screen) -> new HashMap<>()).put(entry.workingKey(), entry.getPreset());
			} else {
				Toasts.tryOrToast(RTFTranslationKeys.GUI_CREATE_WORLD_APPLY_FAILED, entry::save);
			}
		}
		super.onDone();
	}
	
	// the copy this screen edits: a built-in preset's has the changes of the last Done on this create world screen
	public PresetEntry editable(PresetEntry entry) {
		this.lastEdited = entry.workingKey();
		return this.working.computeIfAbsent(entry.workingKey(), (key) -> {
			Preset preset = this.editedBuiltin(entry);
			return entry.withPreset((preset != null ? preset : entry.getPreset()).copy());
		});
	}

	// the settings the preset has on this screen, without making a copy to edit (the list shows them): the working copy,
	// a built-in preset's last Done, or the preset as it was read. Not to be changed
	public Preset current(PresetEntry entry) {
		PresetEntry copy = this.working.get(entry.workingKey());
		if(copy != null) {
			return copy.getPreset();
		}
		Preset preset = this.editedBuiltin(entry);
		return preset != null ? preset : entry.getPreset();
	}

	@Nullable
	private Preset editedBuiltin(PresetEntry entry) {
		Map<String, Preset> edited = entry.isBuiltin() ? EDITED_BUILTINS.get(this.parent) : null;
		return edited != null ? edited.get(entry.workingKey()) : null;
	}

	@Nullable
	String lastEdited() {
		return this.lastEdited;
	}
	
	// the preset was deleted: nothing of it to keep on Done
	public void forget(PresetEntry entry) {
		this.working.remove(entry.workingKey());
		this.histories.remove(entry.workingKey());
		if(entry.workingKey().equals(this.lastEdited)) {
			this.lastEdited = null;
		}
	}

	// through the seed field's own state: the field on the World tab shows it when the screen comes back
	public void setSeed(long seed) {
		this.seedChanged = true;
		this.parent.getUiState().setSeed(Long.toString(seed));
	}
	
	public WorldCreationContext getSettings() {
		return this.parent.getUiState().getSettings();
	}

	// the create world screen waits until the export is applied (RTFCreateWorld.apply), this screen is left at once
	public void applyPreset(PresetEntry preset) throws IOException {
		RTFCreateWorld.apply(this.parent, preset.getName(), preset.getPreset());
	}
	
	// off the render thread (it froze the screen): what it reads is taken here, a copy of the preset that stays as it was
	// while the player edits on. done gets the error, or null, on the render thread
	public void exportAsDatapack(Path outputPath, PresetEntry presetEntry, Consumer<Exception> done) {
		Preset preset = presetEntry.getPreset().copy();
		String name = presetEntry.getName().getString();
		RegistryAccess registries = this.getSettings().worldgenLoadContext();
		this.exports.submit(() -> {
			PresetExport.toZip(preset, name, registries, outputPath);
			return outputPath;
		}, (path) -> {
			// not superseded: the button waits for the export before it
		}, (path, error) -> done.accept(error));
	}

	public boolean isExporting() {
		return this.exports.isBusy();
	}

	private PresetHistory<Preset, PresetEditorPage.Place> history(PresetEntry entry) {
		return this.histories.computeIfAbsent(entry.workingKey(), (key) -> new PresetHistory<>(Preset::copy));
	}

	void remember(PresetEntry entry, Preset before, PresetEditorPage.Place place) {
		this.history(entry).changed(before, place, Util.getMillis());
		this.updateHistoryButtons();
	}

	private void updateHistoryButtons() {
		if(this.undoButton != null && this.currentPage instanceof PresetEditorPage editor) {
			PresetHistory<Preset, PresetEditorPage.Place> history = this.history(editor.getPreset());
			this.undoButton.active = history.canUndo();
			this.redoButton.active = history.canRedo();
		}
	}

	/** Takes back the last change of the preset (or makes it again) and shows the setting; false if there is none */
	public boolean undo(boolean redo) {
		if(!(this.currentPage instanceof PresetEditorPage editor)) {
			return false;
		}
		PresetEntry entry = editor.getPreset();
		PresetHistory<Preset, PresetEditorPage.Place> history = this.history(entry);
		PresetHistory.Step<Preset, PresetEditorPage.Place> step = redo ? history.redo(entry.getPreset()) : history.undo(entry.getPreset());
		if(step == null) {
			return false;
		}
		PresetEntry changed = entry.withPreset(step.settings());
		this.working.put(entry.workingKey(), changed);
		PresetEditorPage page = PresetEditorPage.pageOf(this, changed, step.place());
		if(page != null) {
			this.setPage(page);
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// not while a name or a search is typed
		if(event.hasControlDownWithQuirk() && !event.hasAltDown() && !(this.getFocused() instanceof EditBox)) {
			if(event.key() == InputConstants.KEY_Z) {
				return this.undo(event.hasShiftDown());
			}
			if(event.key() == InputConstants.KEY_Y) {
				return this.undo(true);
			}
		}
		return super.keyPressed(event);
	}

	// the settings pages as tabs on the left (before, only "<<" and ">>" went from page to page, one at a time)
	private record Tab(String key, Class<?> type, BiFunction<PresetConfigScreen, PresetEntry, Page> page) {
	}

	private static final List<Tab> TABS = List.of(
		new Tab(RTFTranslationKeys.GUI_TAB_PRESETS, PresetListPage.class, PresetListPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_WORLD, WorldSettingsPage.class, WorldSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_SURFACE, SurfaceSettingsPage.class, SurfaceSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_CAVES, CaveSettingsPage.class, CaveSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_CLIMATE, ClimateSettingsPage.class, ClimateSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_TERRAIN, TerrainSettingsPage.class, TerrainSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_WATER_BIOMES, FakeWaterBiomeSettingsPage.class, FakeWaterBiomeSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_ISLANDS, IslandSettingsPage.class, IslandSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_RIVERS, RiverSettingsPage.class, RiverSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_FILTERS, FilterSettingsPage.class, FilterSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_STRUCTURES, StructureSettingsPage.class, StructureSettingsPage::new),
		new Tab(RTFTranslationKeys.GUI_TAB_MISC, MiscellaneousPage.class, MiscellaneousPage::new)
	);
	private static final int TAB_TOP = 30;

	private int tabWidth() {
		if (!(this.currentPage instanceof PresetEditorPage)) {
			return 0;
		}
		int widest = 0;
		for (Tab tab : TABS) {
			widest = Math.max(widest, this.font.width(Component.translatable(tab.key())));
		}
		return Math.min(Math.max(widest + 16, 70), Math.max(70, this.width / 6));
	}

	@Override
	public int leftInset() {
		int width = this.tabWidth();
		return width > 0 ? width + 4 : 0;
	}

	@Override
	public void init() {
		super.init();
		this.undoButton = this.redoButton = null;
		if (!(this.currentPage instanceof PresetEditorPage editor)) {
			return;
		}
		// in the corner of the bottom row
		Component undo = Component.translatable(GUI_BUTTON_UNDO + ".short"), redo = Component.translatable(GUI_BUTTON_REDO + ".short");
		int historyWidth = Math.max(this.font.width(undo), this.font.width(redo)) + 10;
		if(this.width - 2 * historyWidth - 10 < this.nextButton.getX() + this.nextButton.getWidth()) {
			// no room for the words beside Cancel and Done
			undo = Component.literal("\u21B6");
			redo = Component.literal("\u21B7");
			historyWidth = 20;
		}
		this.undoButton = this.addRenderableWidget(Button.builder(undo, (b) -> this.undo(false)).bounds(this.width - 2 * historyWidth - 8, this.height - 25, historyWidth, 20).tooltip(Tooltip.create(Component.translatable(GUI_BUTTON_UNDO))).build());
		this.redoButton = this.addRenderableWidget(Button.builder(redo, (b) -> this.undo(true)).bounds(this.width - historyWidth - 6, this.height - 25, historyWidth, 20).tooltip(Tooltip.create(Component.translatable(GUI_BUTTON_REDO))).build());
		this.updateHistoryButtons();
		int width = this.tabWidth();
		// all tabs between the title and the bottom buttons, smaller on short windows
		int height = Math.max(12, Math.min(20, (this.height - TAB_TOP - 35) / TABS.size() - 2));
		int y = TAB_TOP;
		for (Tab tab : TABS) {
			boolean current = tab.type() == this.currentPage.getClass();
			Component text = Component.translatable(tab.key());
			Button button = Button.builder(current ? Component.literal("> ").append(text).withStyle(ChatFormatting.YELLOW) : text, (b) -> {
				this.setPage(tab.page().apply(this, editor.getPreset()));
			}).bounds(10, y, width, height).build();
			button.active = !current;
			this.addRenderableWidget(button);
			// the marker of a page with settings that differ from Default
			editor.addTab(button, tab.type());
			y += height + 2;
		}
	}
}
