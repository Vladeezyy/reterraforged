package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.StringRepresentable;

public class CaveSettings {
	public static final Codec<CaveSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		Codec.FLOAT.fieldOf("entranceCaveProbability").forGetter((o) -> o.entranceCaveProbability),
		Codec.FLOAT.fieldOf("cheeseCaveDepthOffset").forGetter((o) -> o.cheeseCaveDepthOffset),
		Codec.FLOAT.fieldOf("cheeseCaveProbability").forGetter((o) -> o.cheeseCaveProbability),
		Codec.FLOAT.fieldOf("spaghettiCaveProbability").forGetter((o) -> o.spaghettiCaveProbability),
		Codec.FLOAT.fieldOf("noodleCaveProbability").forGetter((o) -> o.noodleCaveProbability),
		Codec.FLOAT.fieldOf("caveCarverProbability").forGetter((o) -> o.caveCarverProbability),
		Codec.FLOAT.fieldOf("deepCaveCarverProbability").forGetter((o) -> o.deepCaveCarverProbability),
		Codec.FLOAT.fieldOf("ravineCarverProbability").forGetter((o) -> o.ravineCarverProbability),
		Codec.BOOL.fieldOf("largeOreVeins").forGetter((o) -> o.largeOreVeins),
		Codec.BOOL.fieldOf("legacyCarverDistribution").forGetter((o) -> o.legacyCarverDistribution),
		CompatibilityMode.CODEC.optionalFieldOf("compatibilityMode", CompatibilityMode.AUTO).forGetter((o) -> o.compatibilityMode),
		Codec.FLOAT.optionalFieldOf("undergroundRivers", 0.0F).forGetter((o) -> o.undergroundRivers),
		Codec.FLOAT.optionalFieldOf("greatCaverns", 0.0F).forGetter((o) -> o.greatCaverns),
		Codec.FLOAT.optionalFieldOf("lavaTunnels", 0.0F).forGetter((o) -> o.lavaTunnels),
		Codec.INT.optionalFieldOf("caveSurfaceGap", 0).forGetter((o) -> o.caveSurfaceGap),
		Codec.FLOAT.optionalFieldOf("caveThemes", 0.0F).forGetter((o) -> o.caveThemes)
	).apply(instance, CaveSettings::new));

	public float entranceCaveProbability;
	public float cheeseCaveDepthOffset;
	public float cheeseCaveProbability;
	public float spaghettiCaveProbability;
	public float noodleCaveProbability;
	public float caveCarverProbability;
	public float deepCaveCarverProbability;
	public float ravineCarverProbability;
	public boolean largeOreVeins;
	public boolean legacyCarverDistribution;
	public CompatibilityMode compatibilityMode;
	// tunnels with a river, halls and tunnels with lava (Underground), 0: none
	public float undergroundRivers;
	public float greatCaverns;
	public float lavaTunnels;
	// the blocks under the ground without caves, 0: they come out where they do
	public int caveSurfaceGap;
	// how much of the caves' rock is the climate's above them, 0: none
	public float caveThemes;

	public CaveSettings(float entranceCaveProbability, float cheeseCaveDepthOffset, float cheeseCaveProbability, float spaghettiCaveProbability, float noodleCaveProbability, float caveCarverProbability, float deepCaveCarverProbability, float ravineProbability, boolean largeOreVeins, boolean legacyCarverDistribution) {
		this(entranceCaveProbability, cheeseCaveDepthOffset, cheeseCaveProbability, spaghettiCaveProbability, noodleCaveProbability, caveCarverProbability, deepCaveCarverProbability, ravineProbability, largeOreVeins, legacyCarverDistribution, CompatibilityMode.AUTO);
	}

	public CaveSettings(float entranceCaveProbability, float cheeseCaveDepthOffset, float cheeseCaveProbability, float spaghettiCaveProbability, float noodleCaveProbability, float caveCarverProbability, float deepCaveCarverProbability, float ravineProbability, boolean largeOreVeins, boolean legacyCarverDistribution, CompatibilityMode compatibilityMode) {
		this(entranceCaveProbability, cheeseCaveDepthOffset, cheeseCaveProbability, spaghettiCaveProbability, noodleCaveProbability, caveCarverProbability, deepCaveCarverProbability, ravineProbability, largeOreVeins, legacyCarverDistribution, compatibilityMode, 0.0F, 0.0F, 0.0F, 0, 0.0F);
	}

	public CaveSettings(float entranceCaveProbability, float cheeseCaveDepthOffset, float cheeseCaveProbability, float spaghettiCaveProbability, float noodleCaveProbability, float caveCarverProbability, float deepCaveCarverProbability, float ravineProbability, boolean largeOreVeins, boolean legacyCarverDistribution, CompatibilityMode compatibilityMode, float undergroundRivers, float greatCaverns, float lavaTunnels, int caveSurfaceGap, float caveThemes) {
		this.entranceCaveProbability = entranceCaveProbability;
		this.cheeseCaveDepthOffset = cheeseCaveDepthOffset;
		this.cheeseCaveProbability = cheeseCaveProbability;
		this.spaghettiCaveProbability = spaghettiCaveProbability;
		this.noodleCaveProbability = noodleCaveProbability;
		this.caveCarverProbability = caveCarverProbability;
		this.deepCaveCarverProbability = deepCaveCarverProbability;
		this.ravineCarverProbability = ravineProbability;
		this.largeOreVeins = largeOreVeins;
		this.legacyCarverDistribution = legacyCarverDistribution;
		this.compatibilityMode = compatibilityMode != null ? compatibilityMode : CompatibilityMode.AUTO;
		this.undergroundRivers = undergroundRivers;
		this.greatCaverns = greatCaverns;
		this.lavaTunnels = lavaTunnels;
		this.caveSurfaceGap = caveSurfaceGap;
		this.caveThemes = caveThemes;
	}

	public boolean hasVoids() {
		return this.undergroundRivers > 0.0F || this.greatCaverns > 0.0F || this.lavaTunnels > 0.0F;
	}
	
	public CaveSettings copy() {
		return new CaveSettings(this.entranceCaveProbability, this.cheeseCaveDepthOffset, this.cheeseCaveProbability, this.spaghettiCaveProbability, this.noodleCaveProbability, this.caveCarverProbability, this.deepCaveCarverProbability, this.ravineCarverProbability, this.largeOreVeins, this.legacyCarverDistribution, this.compatibilityMode, this.undergroundRivers, this.greatCaverns, this.lavaTunnels, this.caveSurfaceGap, this.caveThemes);
	}

	public enum CompatibilityMode implements StringRepresentable {
		AUTO("AUTO"),
		RTF("RTF"),
		VANILLA("VANILLA");

		public static final Codec<CompatibilityMode> CODEC = StringRepresentable.fromEnum(CompatibilityMode::values);

		private final String name;

		private CompatibilityMode(String name) {
			this.name = name;
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}
}
