package io.github.kobster68.camelopardupdater;

import java.util.Map;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.MCVersion("1.7.10")
public class CamelopardLoadingPlugin implements IFMLLoadingPlugin {

	@Override
	public void injectData(Map<String, Object> data) {
		System.out.println("Camelopard Updater coremod hook successfully ran.");
		CamelopardUpdater.runUpdate();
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
