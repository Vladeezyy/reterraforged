package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import org.jetbrains.annotations.Nullable;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import raccoonman.reterraforged.RTFCommon;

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
	private static final String USE = KEY + ".use";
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
	private final List<ResourceLocation> textures = new ArrayList<>();
	private int mapSize;

	SeedFinderScreen(PresetConfigScreen parent, PresetEditorPage page) {
		super(Component.translatable(TITLE));
		this.parent = parent;
		this.page = page;
	}

	@Override
	protected void init() {
		int center = this.width / 2;
		this.goalButton = this.addRenderableWidget(CycleButton.<SeedGoal>builder((goal) -> Component.translatable(goal.key()))
			.withValues(SeedGoal.values())
			.withInitialValue(this.goal)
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
		this.search = new SeedSearch(this.page.getPreset().getPreset().copy(), this.parent.getSettings().worldgenLoadContext(), this.goal, new SplittableRandom());
		Util.backgroundExecutor().execute(this.search);
	}

	private void updateButtons() {
		boolean searching = this.searching();
		this.findButton.setMessage(Component.translatable(searching ? STOP : FIND));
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
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		super.render(graphics, mouseX, mouseY, partialTicks);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 9, 0xFFFFFFFF);
		SeedSearch search = this.search;
		if(search == null) {
			return;
		}
		List<SeedSearch.Found> found = List.copyOf(search.found());
		Component status = search.failed() ? Component.translatable(FAILED)
			: search.finished() && found.isEmpty() ? Component.translatable(NOTHING, search.tried())
			: Component.translatable(STATUS, search.tried(), found.size());
		graphics.drawCenteredString(this.font, status, this.width / 2, 49, 0xFFA0A0A0);
		int hovered = this.mapAt(mouseX, mouseY);
		for(int i = 0; i < found.size(); i++) {
			if(i >= this.textures.size()) {
				this.textures.add(this.upload(i, found.get(i).colors()));
			}
			int x = this.left(i), y = this.top(i), size = this.mapSize;
			graphics.blit(this.textures.get(i), x, y, 0, 0, size, size, size, size);
			graphics.renderOutline(x - 1, y - 1, size + 2, size + 2, i == hovered ? 0xFFFFFF55 : 0xFF505050);
			// the spawn
			int middle = size / 2;
			graphics.fill(x + middle - 3, y + middle, x + middle + 4, y + middle + 1, 0xFFFF3030);
			graphics.fill(x + middle, y + middle - 3, x + middle + 1, y + middle + 4, 0xFFFF3030);
			graphics.drawCenteredString(this.font, String.valueOf(found.get(i).seed()), x + middle, y + size + 2, i == hovered ? 0xFFFFFF55 : 0xFFA0A0A0);
		}
		if(hovered >= 0) {
			graphics.renderTooltip(this.font, Component.translatable(USE), mouseX, mouseY);
		}
	}

	private ResourceLocation upload(int i, int[] colors) {
		DynamicTexture texture = new DynamicTexture(SeedSearch.SIZE, SeedSearch.SIZE, false);
		for(int z = 0; z < SeedSearch.SIZE; z++) {
			for(int x = 0; x < SeedSearch.SIZE; x++) {
				texture.getPixels().setPixelRGBA(x, z, colors[z * SeedSearch.SIZE + x]);
			}
		}
		texture.upload();
		return this.minecraft.getTextureManager().register(RTFCommon.MOD_ID + "-seed-map-" + i, texture);
	}

	private void freeTextures() {
		for(ResourceLocation texture : this.textures) {
			this.minecraft.getTextureManager().release(texture);
		}
		this.textures.clear();
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if(super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		return button == 0 && this.use(this.mapAt(mouseX, mouseY));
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
		this.minecraft.setScreen(this.parent);
	}
}
