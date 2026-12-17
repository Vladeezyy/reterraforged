package raccoonman.reterraforged.data.worldgen.preset.settings;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

// Latitude Climate (ClimateSettings.latitude): where the warm and the cold regions are. OFF: the temperature noise alone,
// as before 0.0.40
public enum LatitudeMode implements StringRepresentable {
	OFF,
	// the warmest at Z 0, colder to the north and to the south, the coldest at Latitude Size from it; past a pole it
	// warms again towards the next equator, as on a globe
	POLES,
	// temperate at Z 0, colder to the north (-Z), warmer to the south (+Z): the pole at Latitude Size north, the equator
	// at Latitude Size south, then back the other way
	NORTH_SOUTH;

	public static final Codec<LatitudeMode> CODEC = StringRepresentable.fromEnum(LatitudeMode::values);

	@Override
	public String getSerializedName() {
		return this.name();
	}
}
