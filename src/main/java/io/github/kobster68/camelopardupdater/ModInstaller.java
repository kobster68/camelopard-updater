package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public class ModInstaller {

	public static Path install(Path stagedJar, Path gameDir, String jarName) throws IOException {
		if (!jarName.matches("[a-zA-Z0-9._-]+")
				|| !jarName.toLowerCase(Locale.ROOT).endsWith(".jar")) {
			throw new IOException("Invalid mod JAR filename: " + jarName);
		}

		Path modsDir = Files.createDirectories(gameDir.resolve("mods"));
		Path destination = modsDir.resolve(jarName);
		Path pendingJar = Files.createTempFile(modsDir, "camelopard-", ".tmp");
		try {
			Files.copy(stagedJar, pendingJar, StandardCopyOption.REPLACE_EXISTING);
			return Files.move(pendingJar, destination);
		} finally {
			Files.deleteIfExists(pendingJar);
		}
	}
}
