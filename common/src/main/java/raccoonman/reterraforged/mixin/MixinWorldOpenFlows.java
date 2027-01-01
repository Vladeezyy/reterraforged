package raccoonman.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Lifecycle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.storage.WorldData;
import raccoonman.reterraforged.client.gui.screen.createworld.RTFCreateWorld;

// no "experimental settings" question for a world with a ReTerraForged preset, neither when it is made nor each time it is
// opened: the game asks it for every datapack with its own noise settings. Other worlds are asked as before
@Mixin(WorldOpenFlows.class)
class MixinWorldOpenFlows {

	@ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
	private static boolean createWithoutQuestion(boolean skip, Minecraft minecraft, CreateWorldScreen screen, Lifecycle lifecycle, Runnable create, boolean original) {
		return skip || lifecycle == Lifecycle.experimental() && RTFCreateWorld.isOnlyPresetExperimental(screen);
	}

	@WrapOperation(method = "openWorldCheckWorldStemCompatibility", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
	private Lifecycle openWithoutQuestion(WorldData data, Operation<Lifecycle> original, @Local(argsOnly = true) WorldStem stem) {
		Lifecycle lifecycle = original.call(data);
		return lifecycle == Lifecycle.experimental() && RTFCreateWorld.hasPreset(stem.registries().compositeAccess()) ? Lifecycle.stable() : lifecycle;
	}
}
