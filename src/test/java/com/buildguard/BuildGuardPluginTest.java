package com.buildguard;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/** Not a unit test: starts RuneLite with the plugin loaded. Run with ./gradlew run */
public class BuildGuardPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(BuildGuardPlugin.class);
		RuneLite.main(args);
	}
}
