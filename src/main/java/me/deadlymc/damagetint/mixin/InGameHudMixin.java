package me.deadlymc.damagetint.mixin;

import me.deadlymc.damagetint.TintConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.world.GameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

	@Shadow @Final private MinecraftClient client;

	@Inject(method = "render", at = @At("TAIL"))
	private void renderTint(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.interactionManager == null) return;

		GameMode gameMode = client.interactionManager.getCurrentGameMode();
		if (!isGamemodeWithHearts(gameMode)) return;

		float health = player.getHealth();
		float threshold = TintConfig.instance().isDynamic()
				? player.getMaxHealth()
				: TintConfig.instance().getHealth();

		if (threshold <= 0.0F || health > threshold) return;

		float severity = (threshold - health) / threshold;
		severity = clamp01(severity);

		int width = context.getScaledWindowWidth();
		int height = context.getScaledWindowHeight();

		int maxAlpha = (int) (severity * 120.0F);

		drawSoftVignette(context, width, height, maxAlpha, 100);
	}

	private static void drawSoftVignette(DrawContext context, int width, int height, int maxAlpha, int steps) {
		if (maxAlpha <= 0) return;
		if (steps < 6) steps = 6;

		int band = Math.max(2, Math.min(width, height) / (steps * 4));

		int left = 0;
		int top = 0;
		int right = width;
		int bottom = height;

		for (int i = 0; i < steps; i++) {
			float t = (float) i / (float) steps;
			float curve = 1.0F - t;
			curve = curve * curve;

			int alpha = (int) (maxAlpha * curve);
			if (alpha <= 0) break;

			int color = (alpha << 24) | 0x00FF0000;

			context.fill(left, top, right, top + band, color);
			context.fill(left, bottom - band, right, bottom, color);
			context.fill(left, top + band, left + band, bottom - band, color);
			context.fill(right - band, top + band, right, bottom - band, color);

			left += band;
			top += band;
			right -= band;
			bottom -= band;

			if (left >= right || top >= bottom) break;
		}
	}

	private boolean isGamemodeWithHearts(GameMode mode) {
		return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
	}

	private static float clamp01(float value) {
		if (value < 0.0F) return 0.0F;
		if (value > 1.0F) return 1.0F;
		return value;
	}
}