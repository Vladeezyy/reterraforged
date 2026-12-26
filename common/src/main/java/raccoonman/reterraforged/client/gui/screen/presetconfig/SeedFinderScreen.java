package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.SpawnType;

/**
 * Looks for seeds with a chosen kind of land around the spawn (SeedSearch) and shows their maps; a click on one takes
 * its seed. Opened from the settings pages, which stay behind it with their edits.
 */
public final class SeedFinderScreen extends Screen {
	private static final String KEY = RTFCommon.MOD_ID + ".gui.seedFinder";
	public static final String TITLE = KEY;
	public static final String FIND = KEY + ".find";
	private static final String STOP = KEY + ".stop";
	private static final String STATUS = KEY + ".status";
	private static final String NOTHING = KEY + ".nothing";
	private static final String FAILED = KEY + ".failed";
	private static final String NEEDS_ISLANDS = KEY + ".needsIslands";
	private static final String USE = KEY + ".use";
	private static final String SPAWN_ISLANDS = RTFCommon.MOD_ID + ".gui.enum.spawntype.islands";
	private static final int COLUMNS = 3, ROWS = 2, GAP = 6, TOP = 62, LINE = 10;
	// the choice of the last time, while the game runs
	private static SeedGoal lastGoal = SeedGoal.BIG_CONTINENT;

	private final PresetConfigScreen parent;
	private final PresetEditorPage page;
	private SeedGoal goal = lastGoal;
	@Nullable
	private SeedSearch search;
	private Button findButton;
	private CycleButton<SeedGoal> goalButton;
	private final List<Identifier> textures = new ArrayList<>();
	private int mapSize;

	SeedFinderScreen(PresetConfigScreen parent, PresetEditorPage page) {
		super(Component.translatable(TITLE));
		this.parent = parent;
		this.page = page;
	}

	@Override
	protected void init() {
		int center = this.width / 2;
		this.goalButton = this.addRenderableWidget(CycleButton.<SeedGoal>builder((goal) -> Component.translatable(goal.key()), this.goal)
			.withValues(SeedGoal.values())
			.withTooltip((goal) -> Tooltip.create(Component.translatable(goal.key() + ".tooltip")))
			.displayOnlyValue()
			.create(center - 156, 24, 200, 20, this.title, (button, value) -> this.goal = lastGoal = value));
		this.findButton = this.addRenderableWidget(Button.builder(Component.translatable(FIND), (b) -> this.findOrStop()).bounds(center + 48, 24, 108, 20).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, (b) -> this.onClose()).bounds(center - 50, this.height - 25, 100, 20).build());
		int bottom = this.height - 30;
		this.mapSize = Math.max(16, Math.min(2 * SeedSearch.SIZE, Math.min((this.width - 20) / COLUMNS - GAP, (bottom - TOP) / ROWS - GAP - LINE)));
		this.updateButtons();
	}

	public boolean searching() {
		return this.search != null && !this.search.finished();
	}

	private void findOrStop() {
		if(this.searching()) {
			this.search.stop();
		} else {
			this.start();
		}
		this.updateButtons();
	}

	private void start() {
		this.freeTextures();
		this.search = new SeedSearch(this.preset().copy(), this.parent.getSettings().worldgenLoadContext(), this.goal, new SplittableRandom(), MapStyles.current());
		Util.backgroundExecutor().execute(this.search);
	}

	// this preset has no islands at its spawn, so no seed has them
	private boolean missesIslands() {
		Preset preset = this.preset();
		return this.goal.needsIslands() && !(preset.island().enableArchipelago && preset.world().properties.spawnType == SpawnType.ISLANDS);
	}

	private void updateButtons() {
		boolean searching = this.searching();
		this.findButton.setMessage(Component.translatable(searching ? STOP : FIND));
		this.findButton.active = searching || !this.missesIslands();
		this.goalButton.active = !searching;
	}

	@Override
	public void tick() {
		this.updateButtons();
	}

	private int left(int i) {
		return this.width / 2 - (COLUMNS * (this.mapSize + GAP) - GAP) / 2 + i % COLUMNS * (this.mapSize + GAP);
	}

	private int top(int i) {
		return TOP + i / COLUMNS * (this.mapSize + GAP + LINE);
	}

	private int mapAt(double mouseX, double mouseY) {
		int count = this.search != null ? this.search.found().size() : 0;
		for(int i = 0; i < count; i++) {
			if(mouseX >= this.left(i) && mouseX < this.left(i) + this.mapSize && mouseY >= this.top(i) && mouseY < this.top(i) + this.mapSize) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
		graphics.centeredText(this.font, this.title, this.width / 2, 9, 0xFFFFFFFF);
		SeedSearch search = this.search;
		if(!this.searching() && this.missesIslands()) {
			Component needed = Component.translatable(NEEDS_ISLANDS, Component.translatable(RTFTranslationKeys.GUI_BUTTON_ENABLE_ARCHIPELAGO),
				Component.translatable(RTFTranslationKeys.GUI_BUTTON_SPAWN_TYPE), Component.translatable(SPAWN_ISLANDS));
			graphics.centeredText(this.font, needed, this.width / 2, 49, 0xFFFFAA55);
			return;
		}
		if(search == null) {
			return;
		}
		List<SeedSearch.Found> found = List.copyOf(search.found());
		Component status = search.failed() ? Component.translatable(FAILED)
			: search.finished() && found.isEmpty() ? Component.translatable(NOTHING, search.tried())
			: Component.translatable(STATUS, search.tried(), found.size());
		graphics.centeredText(this.font, status, this.width / 2, 49, 0xFFA0A0A0);
		int hovered = this.mapAt(mouseX, mouseY);
		for(int i = 0; i < found.size(); i++) {
			if(i >= this.textures.size()) {
				this.textures.add(this.upload(i, found.get(i).colors()));
			}
			int x = this.left(i), y = this.top(i), size = this.mapSize;
			graphics.blit(RenderPipelines.GUI_TEXTURED, this.textures.get(i), x, y, 0, 0, size, size, size, size);
			graphics.outline(x - 1, y - 1, size + 2, size + 2, i == hovered ? 0xFFFFFF55 : 0xFF505050);
			// the spawn
			int spawnX = x + found.get(i).spawnX() * size / SeedSearch.SIZE, spawnZ = y + found.get(i).spawnZ() * size / SeedSearch.SIZE;
			graphics.fill(spawnX - 3, spawnZ, spawnX + 4, spawnZ + 1, 0xFFFF3030);
			graphics.fill(spawnX, spawnZ - 3, spawnX + 1, spawnZ + 4, 0xFFFF3030);
			graphics.centeredText(this.font, String.valueOf(found.get(i).seed()), x + size / 2, y + size + 2, i == hovered ? 0xFFFFFF55 : 0xFFA0A0A0);
		}
		if(hovered >= 0) {
			graphics.setTooltipForNextFrame(this.font, Component.translatable(USE), mouseX, mouseY);
		}
	}

	private Identifier upload(int i, int[] colors) {
		DynamicTexture texture = new DynamicTexture(() -> "ReTerraForged seed map", SeedSearch.SIZE, SeedSearch.SIZE, false);
		for(int z = 0; z < SeedSearch.SIZE; z++) {
			for(int x = 0; x < SeedSearch.SIZE; x++) {
				texture.getPixels().setPixel(x, z, ARGB.fromABGR(colors[z * SeedSearch.SIZE + x]));
			}
		}
		texture.upload();
		Identifier id = RTFCommon.location("seed_map_" + i);
		this.minecraft.getTextureManager().register(id, texture);
		return id;
	}

	private void freeTextures() {
		for(Identifier texture : this.textures) {
			this.minecraft.getTextureManager().release(texture);
		}
		this.textures.clear();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if(super.mouseClicked(event, doubleClick)) {
			return true;
		}
		return event.button() == InputConstants.MOUSE_BUTTON_LEFT && this.use(this.mapAt(event.x(), event.y()));
	}

	/** Takes the seed of a map that was found, with the preview looking at its spawn */
	public boolean use(int i) {
		if(i < 0 || this.search == null || i >= this.search.found().size()) {
			return false;
		}
		SeedSearch.Found found = this.search.found().get(i);
		this.parent.setSeed(found.seed());
		this.parent.previewOffsetX = found.centerX();
		this.parent.previewOffsetZ = found.centerZ();
		this.onClose();
		return true;
	}

	/** For the GUI test: how many seeds were found, -1 while none is and the search goes on */
	public int results() {
		int count = this.search == null ? 0 : this.search.found().size();
		return count == 0 && this.searching() ? -1 : count;
	}

	/** The preset the seeds are looked for on */
	public Preset preset() {
		return this.page.getPreset().getPreset();
	}

	/** For the GUI test: this preset has no islands to look for */
	public boolean needsIslands() {
		return this.missesIslands();
	}

	public String goalName() {
		return this.goal.name();
	}

	public String progress() {
		return this.search == null ? "not started" : this.search.found().size() + " of " + this.search.tried() + " seeds" + (this.search.failed() ? ", failed" : "");
	}

	/** For the GUI test: the next kind of land, false after the last one */
	public boolean nextGoal() {
		int next = this.goal.ordinal() + 1;
		if(next < SeedGoal.values().length) {
			this.search.stop();
			this.search = null;
			this.freeTextures();
			this.goal = SeedGoal.values()[next];
			this.goalButton.setValue(this.goal);
			return true;
		}
		return false;
	}

	@Override
	public void removed() {
		if(this.search != null) {
			this.search.stop();
		}
		this.freeTextures();
	}

	// the settings pages are built again: with the new seed and place
	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
