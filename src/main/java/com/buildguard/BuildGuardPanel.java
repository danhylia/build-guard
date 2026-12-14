package com.buildguard;

import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;

class BuildGuardPanel extends PluginPanel
{
	private final JTextArea text = new JTextArea();

	BuildGuardPanel()
	{
		setLayout(new BorderLayout());
		text.setEditable(false);
		text.setLineWrap(true);
		text.setWrapStyleWord(true);
		text.setBackground(ColorScheme.DARK_GRAY_COLOR);
		text.setForeground(Color.WHITE);
		add(text, BorderLayout.NORTH);
		text.setText("Log in to see your quests.");
	}

	void show(String content)
	{
		SwingUtilities.invokeLater(() -> text.setText(content));
	}
}
