package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.util.Map;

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
		} catch (IOException | RuntimeException e) {
			System.err.println("Update check failed: " + e.getMessage());
		}
		
	}
 
	@Override
	public String getAccessTransformerClass() {
		return null;
	}
	

}
