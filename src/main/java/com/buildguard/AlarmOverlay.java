package com.buildguard;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Flashes the whole game screen red and shows what is wrong in large text, and outlines the
 * buttons that fix it for as long as the problem lasts.
 */
@Singleton
class AlarmOverlay extends Overlay
{
	/** Pulses a second. Kept well under 3, the usual limit for flashing that can trigger seizures. */
	private static final double PULSES_PER_SECOND = 1.5;
	private static final int BORDER = 10;
	private static final int PADDING = 16;
	private static final int MAX_TEXT_WIDTH = 560;

	private final Client client;
	private String message;
	private long until;
	private boolean flash = true;
	/** Interface components to outline, and the colour of each. */
	private Map<Integer, Color> highlights = Collections.emptyMap();

	@Inject
	AlarmOverlay(Client client)
	{
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
	}

	/** Shows the alarm for this many seconds. With flash off the red stays steady instead of pulsing. */
	void show(String text, int seconds, boolean flash)
	{
		message = text;
		this.flash = flash;
		until = System.currentTimeMillis() + seconds * 1000L;
	}

	void clear()
	{
		until = 0;
		highlights = Collections.emptyMap();
	}

	/** Outlines these components, red for what is wrong and green for what would fix it. */
	void highlight(Map<Integer, Color> components)
	{
		highlights = new LinkedHashMap<>(components);
	}

	Map<Integer, Color> highlighted()
	{
		return Collections.unmodifiableMap(highlights);
	}

	boolean showing()
	{
		return message != null && System.currentTimeMillis() < until;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		double pulse = flash
			? (Math.sin(System.currentTimeMillis() / 1000.0 * 2 * Math.PI * PULSES_PER_SECOND) + 1) / 2
			: 0.5;
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		if (showing())
		{
			drawFlash(graphics, pulse);
		}
		drawHighlights(graphics, pulse);
		return null;
	}

	private void drawHighlights(Graphics2D graphics, double pulse)
	{
		for (Map.Entry<Integer, Color> entry : highlights.entrySet())
		{
			Widget widget = client.getWidget(entry.getKey());
			if (widget == null || widget.isHidden())
			{
				continue;
			}
			Rectangle bounds = widget.getBounds();
			if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
			{
				continue;
			}
			Color color = entry.getValue();
			graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) (40 + 50 * pulse)));
			graphics.fill(bounds);
			graphics.setColor(color);
			graphics.setStroke(new BasicStroke(3));
			int grow = 2 + (int) Math.round(2 * pulse);
			graphics.drawRect(bounds.x - grow, bounds.y - grow, bounds.width + 2 * grow, bounds.height + 2 * grow);
		}
	}

	private void drawFlash(Graphics2D graphics, double pulse)
	{
		int width = client.getCanvasWidth();
		int height = client.getCanvasHeight();
		graphics.setColor(new Color(255, 0, 0, (int) (25 + 75 * pulse)));
		graphics.fillRect(0, 0, width, height);
		graphics.setColor(new Color(255, 0, 0, (int) (140 + 115 * pulse)));
		graphics.setStroke(new BasicStroke(BORDER));
		graphics.drawRect(BORDER / 2, BORDER / 2, width - BORDER, height - BORDER);

		Font titleFont = FontManager.getRunescapeBoldFont().deriveFont(28f);
		Font textFont = FontManager.getRunescapeBoldFont().deriveFont(20f);
		FontMetrics titleMetrics = graphics.getFontMetrics(titleFont);
		FontMetrics textMetrics = graphics.getFontMetrics(textFont);
		// centre the text over the game view, so the combat tab beside it stays visible
		int viewX = client.getViewportXOffset();
		int viewWidth = client.getViewportWidth() > 0 ? client.getViewportWidth() : width;
		int textWidth = Math.min(MAX_TEXT_WIDTH, viewWidth - 2 * (BORDER + PADDING) - 20);
		List<String> lines = wrap(message, textMetrics, textWidth);

		int boxWidth = textWidth + 2 * PADDING;
		int boxHeight = PADDING * 2 + titleMetrics.getHeight() + 6 + lines.size() * textMetrics.getHeight();
		int centre = viewX + viewWidth / 2;
		int boxX = centre - boxWidth / 2;
		int boxY = Math.max(BORDER + 10, height / 3 - boxHeight / 2);
		graphics.setColor(new Color(20, 0, 0, 220));
		graphics.fillRect(boxX, boxY, boxWidth, boxHeight);
		graphics.setColor(Color.RED);
		graphics.setStroke(new BasicStroke(3));
		graphics.drawRect(boxX, boxY, boxWidth, boxHeight);

		int y = boxY + PADDING + titleMetrics.getAscent();
		String title = "BUILD GUARD";
		shadowed(graphics, title, titleFont, new Color(255, 60, 60), centre - titleMetrics.stringWidth(title) / 2, y);
		y += titleMetrics.getDescent() + 6;
		for (String line : lines)
		{
			y += textMetrics.getAscent();
			shadowed(graphics, line, textFont, Color.WHITE, centre - textMetrics.stringWidth(line) / 2, y);
			y += textMetrics.getDescent() + textMetrics.getLeading();
		}
	}

	private static void shadowed(Graphics2D graphics, String text, Font font, Color color, int x, int y)
	{
		graphics.setFont(font);
		graphics.setColor(Color.BLACK);
		graphics.drawString(text, x + 2, y + 2);
		graphics.setColor(color);
		graphics.drawString(text, x, y);
	}

	static List<String> wrap(String text, FontMetrics metrics, int maxWidth)
	{
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" "))
		{
			String next = line.length() == 0 ? word : line + " " + word;
			if (line.length() > 0 && metrics.stringWidth(next) > maxWidth)
			{
				lines.add(line.toString());
				line = new StringBuilder(word);
			}
			else
			{
				line = new StringBuilder(next);
			}
		}
		if (line.length() > 0)
		{
			lines.add(line.toString());
		}
		return lines;
	}
}
