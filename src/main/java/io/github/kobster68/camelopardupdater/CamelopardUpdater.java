package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class CamelopardUpdater
{

	public static void runUpdate() {
		try {
			JsonObject release = GitHubReleaseChecker.fetchLatestRelease();
			System.out.println("Latest release: " + release.get("tag_name").getAsString());
			System.out.println("Asset names: " + release.getAsJsonArray("assets"));

			for (JsonElement entry : release.getAsJsonArray("assets")) {
			    JsonObject asset = entry.getAsJsonObject();
			    String name = asset.get("name").getAsString();
			    String lowerName = name.toLowerCase(Locale.ROOT);

			    if (!lowerName.endsWith(".jar")
			            || lowerName.contains("-dev")
			            || lowerName.contains("-sources")) {
			        continue;
			    }

			    Path stagedJar = ModDownloader.download(asset);
			    System.out.println("Downloaded " + name + " to " + stagedJar);
			    break;
			}

		} catch (IOException | RuntimeException e) {
			System.err.println("Update check failed: " + e.getMessage());
		}
	}
}
