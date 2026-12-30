package com.tungsten.client;

import com.tungsten.config.TungstenConfig;
import com.tungsten.config.TungstenPreset;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public class TungstenConfigScreen extends Screen {
	private final @Nullable Screen parent;

	public TungstenConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("tungsten.screen.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		TungstenConfig cfg = TungstenConfig.get();
		int centerX = this.width / 2;

		// Top preset row
		int presetWidth = 100;
		int presetGap = 8;
		int presetTotalWidth = presetWidth * 3 + presetGap * 2;
		int presetStartX = centerX - presetTotalWidth / 2;
		int presetY = 48;

		addPresetButton(presetStartX, presetY, presetWidth, TungstenPreset.VANILLA_SAFE, cfg);
		addPresetButton(presetStartX + presetWidth + presetGap, presetY, presetWidth, TungstenPreset.BALANCED, cfg);
		addPresetButton(presetStartX + (presetWidth + presetGap) * 2, presetY, presetWidth, TungstenPreset.AGGRESSIVE, cfg);

		// Two-column module toggles
		int colWidth = 152;
		int colGap = 12;
		int leftX = centerX - colWidth - colGap / 2;
		int rightX = centerX + colGap / 2;
		int startY = 80;
		int rowStep = 24;

		addToggle(leftX, startY, colWidth, "tungsten.option.brain_cache", cfg.optimizeBrainIteration,
			val -> cfg.optimizeBrainIteration = val);
		addToggle(rightX, startY, colWidth, "tungsten.option.brain_throttle", cfg.enableBrainThrottling,
			val -> cfg.enableBrainThrottling = val);

		addToggle(leftX, startY + rowStep, colWidth, "tungsten.option.goal_cache", cfg.optimizeGoalSelector,
			val -> cfg.optimizeGoalSelector = val);
		addToggle(rightX, startY + rowStep, colWidth, "tungsten.option.goal_throttle", cfg.enableGoalAiThrottling,
			val -> cfg.enableGoalAiThrottling = val);

		addToggle(leftX, startY + rowStep * 2, colWidth, "tungsten.option.hopper", cfg.enableHopperOptimization,
			val -> cfg.enableHopperOptimization = val);
		addToggle(rightX, startY + rowStep * 2, colWidth, "tungsten.option.minecart_hopper", cfg.enableMinecartHopperOptimization,
			val -> cfg.enableMinecartHopperOptimization = val);

		addToggle(leftX, startY + rowStep * 3, colWidth, "tungsten.option.entity_push", cfg.enableEntityPushOptimization,
			val -> cfg.enableEntityPushOptimization = val);
		addToggle(rightX, startY + rowStep * 3, colWidth, "tungsten.option.stationary_physics", cfg.enableStationaryPhysicsOptimization,
			val -> cfg.enableStationaryPhysicsOptimization = val);

		// Footer buttons
		int bottomY = Math.min(this.height - 28, startY + rowStep * 4 + 16);
		this.addRenderableWidget(Button.builder(Component.translatable("tungsten.screen.reset"), btn -> {
			cfg.applyPreset(TungstenPreset.BALANCED);
			cfg.save();
			this.rebuildWidgets();
		}).bounds(centerX - 154, bottomY, 148, 20).build());

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
			.bounds(centerX + 6, bottomY, 148, 20).build());
	}

	private void addPresetButton(int x, int y, int width, TungstenPreset preset, TungstenConfig cfg) {
		boolean active = cfg.preset == preset;
		Component label = Component.translatable("tungsten.preset." + preset.id());
		if (active) {
			label = Component.literal("[").append(label).append("]");
		}
		Button button = Button.builder(label, btn -> {
			cfg.applyPreset(preset);
			cfg.save();
			this.rebuildWidgets();
		}).bounds(x, y, width, 20).build();
		button.active = !active;
		this.addRenderableWidget(button);
	}

	private void addToggle(int x, int y, int width, String key, boolean currentValue, Consumer<Boolean> setter) {
		CycleButton<Boolean> widget = CycleButton.booleanBuilder(
			CommonComponents.OPTION_ON,
			CommonComponents.OPTION_OFF,
			currentValue
		)
			.withTooltip(val -> Tooltip.create(Component.translatable(key + ".tooltip")))
			.create(x, y, width, 20, Component.translatable(key), (btn, val) -> {
				setter.accept(val);
				TungstenConfig.get().save();
			});
		this.addRenderableWidget(widget);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor extractor) {
		super.extractRenderState(extractor);
		extractor.centeredText(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
		extractor.centeredText(this.font, Component.translatable("tungsten.screen.presets"), this.width / 2, 34, 0xFFAAAAAA);
	}

	@Override
	public void onClose() {
		TungstenConfig.get().save();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.parent);
		}
	}
}
