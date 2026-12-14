package com.buildguard;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.time.Duration;
import java.time.Instant;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/** A short banner, drawn above game windows so it is seen over the quest journal. */
@Singleton
class BuildGuardOverlay extends OverlayPanel
{
	private static final Duration SHOW_FOR = Duration.ofSeconds(10);

	private String message;
	private Instant until = Instant.EPOCH;

	@Inject
	BuildGuardOverlay()
	{
		setPosition(OverlayPosition.TOP_CENTER);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
	}

	void show(String text)
	{
		message = text;
		until = Instant.now().plus(SHOW_FOR);
	}

	void clear()
	{
		until = Instant.EPOCH;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (message == null || Instant.now().isAfter(until))
		{
			return null;
		}
		panelComponent.setPreferredSize(new Dimension(260, 0));
		panelComponent.getChildren().add(TitleComponent.builder().text("Build Guard").color(Color.RED).build());
		panelComponent.getChildren().add(LineComponent.builder().left(message).build());
		return super.render(graphics);
	}
}
