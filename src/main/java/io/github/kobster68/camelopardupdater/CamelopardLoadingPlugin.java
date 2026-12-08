package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.MCVersion("1.7.10")
public class CamelopardLoadingPlugin implements IFMLLoadingPlugin {

	@Override
	public String[] getASMTransformerClass() {
		return new String[0];
	}

	@Override
	public String getModContainerClass() {
		return null;
	}

	@Override
	public String getSetupClass() {
		return null;
	}

	@Override
	public void injectData(Map<String, Object> data) {
		System.out.println("Camelopard Updater coremod hook successfully ran.");
		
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
 
	@Override
	public String getAccessTransformerClass() {
		return null;
	}
	

}
