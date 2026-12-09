package io.github.kobster68.camelopardupdater;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class CamelopardUpdater
{
	
	private static final String LATEST_RELEASE_URL =
	        "https://api.github.com/repos/quentin452/Mo-Creatures-Continuation/releases/latest";
	
	private static final short CONNECTION_TIMEOUT = 3000;
	private static final short DOWNLOAD_CONNECTION_TIMEOUT = 5000;
	private static final short READ_TIMEOUT = 10000;

	public static void runUpdate(Path gameDir) {
		try {
			// fetches the whole json object from the release url
			JsonObject release = fetchLatestRelease();
			System.out.println("Latest release version: " + release.get("tag_name").getAsString());

			JsonObject asset = findModAsset(release);
			if (asset == null) {
				return;
			}

			String name = asset.get("name").getAsString();
			if (isAlreadyInstalled(gameDir, name)) {
			    System.out.println("Already installed: " + name);
			    return;
			}

			Path stagedJar = downloadJar(asset);

			try {
				Path installedJar = installJar(stagedJar, gameDir, name);
				System.out.println("Installed " + name + " to " + installedJar);
			} finally {
				Files.deleteIfExists(stagedJar);
			}

		} catch (IOException | RuntimeException e) {
			System.err.println("Update check failed: " + e.getMessage());
		}
	}

	private static JsonObject fetchLatestRelease() throws IOException {

		URL url = new URL(LATEST_RELEASE_URL);
		HttpURLConnection connection = (HttpURLConnection) url.openConnection();

		connection.setRequestProperty("Accept", "application/vnd.github+json");
		connection.setRequestProperty("User-Agent", "CamelopardUpdater");

		connection.setConnectTimeout(CONNECTION_TIMEOUT);
		connection.setReadTimeout(CONNECTION_TIMEOUT);

		try {
			int status = connection.getResponseCode();
			if (status != HttpURLConnection.HTTP_OK) {
				throw new IOException("GitHub API returned HTTP " + status);
			}

			try (Reader reader = new InputStreamReader(
					connection.getInputStream(), StandardCharsets.UTF_8)) {
				return new JsonParser().parse(reader).getAsJsonObject();
			}

		} finally {
			connection.disconnect();
		}
	}

	private static JsonObject findModAsset(JsonObject release) {
		for (JsonElement entry : release.getAsJsonArray("assets")) {
			JsonObject asset = entry.getAsJsonObject();
			String name = asset.get("name").getAsString().toLowerCase(Locale.ROOT);

			if (name.endsWith(".jar") && !name.contains("-dev") && !name.contains("-sources")) {
				return asset;
			}
		}

		return null;
	}
	
	private static boolean isAlreadyInstalled(Path gameDir, String jarName) {
	    return Files.isRegularFile(gameDir.resolve("mods").resolve(jarName));
	}

	private static Path downloadJar(JsonObject asset) throws IOException {

		URL url = new URL(asset.get("browser_download_url").getAsString());
		long expectedSize = asset.get("size").getAsLong();

		HttpURLConnection connection = (HttpURLConnection) url.openConnection();

		connection.setConnectTimeout(DOWNLOAD_CONNECTION_TIMEOUT);
		connection.setReadTimeout(READ_TIMEOUT);

		connection.setRequestProperty("User-Agent", "CamelopardUpdater");

		Path stagedJar = null;
		boolean complete = false;

		try {
			int status = connection.getResponseCode();
			if (status != HttpURLConnection.HTTP_OK) {
				throw new IOException("GitHub download returned HTTP " + status);
			}

			stagedJar = Files.createTempFile("camelopard-", ".jar");
			try (InputStream input = connection.getInputStream()) {
				long bytesCopied = Files.copy(input, stagedJar, StandardCopyOption.REPLACE_EXISTING);
				if (bytesCopied != expectedSize) {
					throw new IOException("Downloaded JAR size does not match release JAR");
				}
			}

			complete = true;
			return stagedJar;
		} finally {
			connection.disconnect();
			if (!complete && stagedJar != null) {
				Files.deleteIfExists(stagedJar);
			}
		}

	}

	private static Path installJar(Path stagedJar, Path gameDir, String jarName) throws IOException {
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
