package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class CamelopardUpdater
{

	public static void runUpdate(Path gameDir) {
		try {
			// fetches the whole json object from the release url
			JsonObject release = GitHubReleaseChecker.fetchLatestRelease();
			System.out.println("Latest release: " + release.get("tag_name").getAsString());

			// sort through release assets looking for mod file
			for (JsonElement entry : release.getAsJsonArray("assets")) {
			    JsonObject asset = entry.getAsJsonObject();
			    String name = asset.get("name").getAsString();
			    String lowerName = name.toLowerCase(Locale.ROOT);

			    if (!lowerName.endsWith(".jar")
			            || lowerName.contains("-dev")
			            || lowerName.contains("-sources")) {
			        continue;
			    }
			    // download mod asset
			    Path stagedJar = ModDownloader.download(asset);
			    try {
			        Path installedJar = ModInstaller.install(stagedJar, gameDir, name);
			        System.out.println("Installed " + name + " to " + installedJar);
			    } finally {
			        Files.deleteIfExists(stagedJar);
			    }
			    break;
			}

		} catch (IOException | RuntimeException e) {
			System.err.println("Update check failed: " + e.getMessage());
		}
	}
}
