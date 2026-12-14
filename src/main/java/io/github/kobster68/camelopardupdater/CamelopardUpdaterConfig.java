package io.github.kobster68.camelopardupdater;

import java.nio.file.Path;

import net.minecraftforge.common.config.Configuration;

/** Settings loaded from the Minecraft instance's Forge config. */
public final class CamelopardUpdaterConfig {

	// default values to populate configuration.
	public static final boolean DEFAULT_ENABLED = true;
	public static final String DEFAULT_GITHUB_REPOSITORY = "quentin452/Mo-Creatures-Continuation";

	// configuration values for runtime.
	private final boolean enabled;
	private final String githubRepository;

	private CamelopardUpdaterConfig(boolean enabled, String githubRepository) {
		this.enabled = enabled;
		this.githubRepository = githubRepository;
	}

	/**
	 * Loads the settings and saves any missing defaults.
	 *
	 * @param gameDir Minecraft instance directory
	 * @return the settings for this launch
	 */
	public static CamelopardUpdaterConfig load(Path gameDir) {
		Configuration config = new Configuration(gameDir.resolve("config/camelopardupdater.cfg").toFile());
		boolean enabled = config.getBoolean("enabled", "settings", DEFAULT_ENABLED,
				"Check for mod updates at startup.");
		String githubRepository = config.getString("githubRepository", "settings", DEFAULT_GITHUB_REPOSITORY,
				"GitHub repository in owner/repo form. Its releases supply the mod JAR.").trim();

		if (config.hasChanged()) {
			config.save();
		}
		return new CamelopardUpdaterConfig(enabled, githubRepository);
	}

	/** @return whether the updater should run at startup */
	public boolean isEnabled() {
		return enabled;
	}

	/** @return the configured GitHub repository */
	public String getGitHubRepository() {
		return githubRepository;
	}
}
