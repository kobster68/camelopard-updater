package io.github.kobster68.camelopardupdater;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.MCVersion("1.7.10")
public class CamelopardLoadingPlugin implements IFMLLoadingPlugin {
	
	public static CamelopardUpdaterConfig config;

	/**
	 * Starts the updater with the Minecraft instance directory supplied by Forge.
	 *
	 * @param data Forge startup data containing {@code mcLocation}
	 */
	@Override
	public void injectData(Map<String, Object> data) {
		System.out.println("Camelopard Updater coremod hook successfully ran.");
		
		// fetch game directory
		Path gameDir = ((File) data.get("mcLocation")).toPath();
		
		config = CamelopardUpdaterConfig.load(gameDir);
		
		// if config is not enabled, return.
		if(!config.isEnabled()) {
			System.out.println("Camelopard Updater is not enabled. Check configuration file.");
			return;
		}
		
		CamelopardUpdater.runUpdate(gameDir, config.getGitHubRepository());
	}
	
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
	public String getAccessTransformerClass() {
		return null;
	}

}
