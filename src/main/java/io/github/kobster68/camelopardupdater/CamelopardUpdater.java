package io.github.kobster68.camelopardupdater;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class CamelopardUpdater
{
	
	
	private static final short CONNECTION_TIMEOUT = 3000;
	private static final short DOWNLOAD_CONNECTION_TIMEOUT = 5000;
	private static final short READ_TIMEOUT = 10000;

	/**
	 * Checks the latest release and installs its JAR when the local copy is missing or has a different size.
	 *
	 * @param gameDir Minecraft instance directory
	 * @param githubRepository the GitHub repository in owner/repo form
	 */
	public static void runUpdate(Path gameDir, String githubRepository) {
		try {
			// fetches the json object from the release url, containing release tag and assets
			JsonObject release = fetchLatestRelease(githubRepository);
			System.out.println("Latest release version: " + release.get("tag_name").getAsString());

			// picks the first release jar, skipping unrelated dev jars
			JsonObject asset = findModAsset(release);
			
			// if no release jar was found, exit
			if (asset == null) {
				System.out.println("No valid release jar found.");
				return;
			}

			// get the release jar file name
			String name = asset.get("name").getAsString();
			// get the file size of  the release jar 
			long expectedSize = asset.get("size").getAsLong();
			
			// checks if the jar is already installed by comparing name and size
			if (isAlreadyInstalled(gameDir, name, expectedSize)) {
			    System.out.println("Already installed: " + name);
			    return;
			}

			// downloads the targeted asset: the release jar. places it in a staged location
			Path stagedJar = downloadJar(asset);

			try {
				// installs the staged jar. 
				// checks for and deletes old mod copies in the mods folder.
				Path installedJar = installJar(stagedJar, gameDir, name);
				System.out.println("Installed " + name + " to " + installedJar);
			} finally {
				// finally, deletes the staged jar
				Files.deleteIfExists(stagedJar);
			}

		} catch (IOException | RuntimeException e) {
			System.err.println("Update check failed: " + e.getMessage());
		}
	}

	/**
	 * Fetches and parses the latest release JSON from the configured GitHub endpoint.
	 *
	 * @param githubRepository the GitHub repository in owner/repo form
	 * @return the release JSON
	 * @throws IOException if the request fails or GitHub returns an unsuccessful status
	 */
	private static JsonObject fetchLatestRelease(String githubRepository) throws IOException {

		// checks if repository is valid
		if (!githubRepository.matches("[a-zA-Z0-9-]+/(?!\\.{1,2}$)[a-zA-Z0-9_.-]+")) {
			throw new IOException("Invalid GitHub repository. Expected owner/repo.");
		}
		// opens a connection to the latest release url for the config github url
		URL url = new URL("https://api.github.com/repos/" + githubRepository + "/releases/latest");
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

			// reads in the release json from the github api endpoint
			try (Reader reader = new InputStreamReader(
					connection.getInputStream(), StandardCharsets.UTF_8)) {
				return new JsonParser().parse(reader).getAsJsonObject();
			}

		} finally {
			// ends the connection.
			connection.disconnect();
		}
	}

	/**
	 * Selects the first JAR in release order whose name excludes {@code -dev} and {@code -sources}.
	 *
	 * @param release the GitHub release JSON
	 * @return the matching asset, or {@code null} if none matches
	 */
	private static JsonObject findModAsset(JsonObject release) {
		// searchings through assets
		for (JsonElement entry : release.getAsJsonArray("assets")) {
			JsonObject asset = entry.getAsJsonObject();
			String name = asset.get("name").getAsString().toLowerCase(Locale.ROOT);
			
			// returns the first jar that doesnt contain -dev or -sources
			// TODO in the future should contain a more robust ruleset
			if (name.endsWith(".jar") && !name.contains("-dev") && !name.contains("-sources")) {
				return asset;
			}
		}

		return null;
	}
	
	/**
	 * Checks whether the expected JAR is present with the release asset's byte count.
	 *
	 * @param gameDir Minecraft instance directory
	 * @param jarName release asset filename
	 * @param expectedSize release asset size in bytes
	 * @return whether the installed file has the expected name and size
	 * @throws IOException if the local file size cannot be read
	 */
	private static boolean isAlreadyInstalled(Path gameDir, String jarName, long expectedSize)
			throws IOException {
		// checks for the jar file based on name...
		Path installedJar = gameDir.resolve("mods").resolve(jarName);
		// and then checks that it is the correct size.
		return Files.isRegularFile(installedJar) && Files.size(installedJar) == expectedSize;
	}

	/**
	 * Downloads an asset to a temporary file and checks its byte count.
	 *
	 * @param asset the GitHub asset metadata
	 * @return the temporary JAR path, which the caller must clean up
	 * @throws IOException if the download fails or its size differs from the expected size
	 */
	private static Path downloadJar(JsonObject asset) throws IOException {
		// find the download url
		URL url = new URL(asset.get("browser_download_url").getAsString());
		// determine expected size for validation
		long expectedSize = asset.get("size").getAsLong();

		// opens a http connection
		HttpURLConnection connection = (HttpURLConnection) url.openConnection();

		// set connection and read timeout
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

			// create the temp jar file in the temporary, staged location
			stagedJar = Files.createTempFile("camelopard-", ".jar");
			try (InputStream input = connection.getInputStream()) {
				// download the jar file into the staged location,
				// removing the old staged jar if it exists.
				long bytesCopied = Files.copy(input, stagedJar, StandardCopyOption.REPLACE_EXISTING);
				if (bytesCopied != expectedSize) {
					throw new IOException("Downloaded JAR size does not match release JAR");
				}
			}

			complete = true;
			return stagedJar;
		} finally {
			// disconnect the connection.
			connection.disconnect();
			// if download didnt complete, delete the staged jar.
			if (!complete && stagedJar != null) {
				Files.deleteIfExists(stagedJar);
			}
		}

	}

	/**
	 * Installs a staged JAR after deleting matching JARs in both mod folders.
	 *
	 * @param stagedJar temporary file containing the downloaded JAR
	 * @param gameDir Minecraft instance directory
	 * @param jarName destination JAR filename
	 * @return the installed JAR path
	 * @throws IOException if validation, installation, or cleanup fails
	 */
	private static Path installJar(Path stagedJar, Path gameDir, String jarName) throws IOException {
		// checks if the jar name is valid. valid characters, ends with jar.
		if (!jarName.matches("[a-zA-Z0-9._-]+")
				|| !jarName.toLowerCase(Locale.ROOT).endsWith(".jar")) {
			throw new IOException("Invalid mod JAR filename: " + jarName);
		}

		// reads the mod id from the staged jar
		String modId = readModId(stagedJar);
		if (modId == null) {
			throw new IOException("Downloaded JAR has no mod ID in mcmod.info");
		}
		System.out.println("Downloaded mod ID: " + modId);

		// determines the mod directory
		Path modsDir = Files.createDirectories(gameDir.resolve("mods"));
		Path destination = modsDir.resolve(jarName);
		
		// makes a list of paths which will contain jar
		// files in which the mod id matches the staged jar.
		List<Path> matches = new ArrayList<>();
		// checks the mod directory and mods/1.7.10.
		findMatchingJars(modsDir, modId, matches);
		findMatchingJars(modsDir.resolve("1.7.10"), modId, matches);
		if (Files.exists(destination) && !matches.contains(destination)) {
			throw new IOException("Destination is occupied by a different file: " + destination);
		}

		// stages the jar file into the mods directory as a temp file.
		// this keeps forge from possibly picking up a partially copied jar
		// TODO determine viability as an actual issue of above.
		Path pendingJar = Files.createTempFile(modsDir, "camelopard-", ".tmp");
		try {
			// copy in staged jar under temp name
			Files.copy(stagedJar, pendingJar, StandardCopyOption.REPLACE_EXISTING);
			for (Path match : matches) {
				// delete mod id matches
				Files.delete(match);
			}
			// renames pending jar to final name
			return Files.move(pendingJar, destination);
		} finally {
			// finally, deletes the pending jar just incase something fails.
			Files.deleteIfExists(pendingJar);
		}
	}

	/**
	 * Adds JARs whose first mod ID matches the target ID.
	 *
	 * @param directory the directory to scan
	 * @param modId the mod ID to match
	 * @param matches the list to append matching paths to
	 * @throws IOException if the directory cannot be scanned
	 */
	private static void findMatchingJars(Path directory, String modId, List<Path> matches) throws IOException {
		// makes sure the directory is actually a directory,
		// not a file
		if (!Files.isDirectory(directory)) {
			return;
		}
		try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory)) {
			// find every file in the directory
			for (Path entry : entries) {
				// if the file is not a jar file, go to next
				if (!Files.isRegularFile(entry) || !entry.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
					continue;
				}
				try {
					// check modid of jar compared to passed in mod id, 
					// add to list of matches
					if (modId.equals(readModId(entry))) {
						matches.add(entry);
					}
				} catch (IOException e) {
					System.err.println("Could not inspect " + entry + ": " + e.getMessage());
				}
			}
		}
	}

	/**
	 * Reads the first non-empty mod ID from a JAR's {@code mcmod.info}.
	 *
	 * @param path the JAR to inspect
	 * @return the first mod ID, or {@code null} if none is declared
	 * @throws IOException if the JAR cannot be opened or its metadata is malformed
	 */
	private static String readModId(Path path) throws IOException {
		try (JarFile jar = new JarFile(path.toFile())) {
			// look for the mod metadata at the root of the jar
			JarEntry metadata = jar.getJarEntry("mcmod.info");
			if (metadata == null) {
				return null;
			}
			// reads mcmod.info for the mod id.
			try (Reader reader = new InputStreamReader(jar.getInputStream(metadata), StandardCharsets.UTF_8)) {
				JsonElement entries = new JsonParser().parse(reader);
				// for when modid is wrapped in modList
				// TODO check validity
				if (entries.isJsonObject()) {
					entries = entries.getAsJsonObject().get("modList");
				}
				if (entries == null || !entries.isJsonArray()) {
					throw new IOException("Invalid mcmod.info in " + path);
				}
				for (JsonElement entry : entries.getAsJsonArray()) {
					// checks every jsonelement for the modid
					JsonElement id = entry.getAsJsonObject().get("modid");
					// if it has a non-empty modid, return it.
					if (id != null && id.isJsonPrimitive() && id.getAsJsonPrimitive().isString()
							&& !id.getAsString().isEmpty()) {
						return id.getAsString();
					}
				}
			} catch (RuntimeException e) {
				throw new IOException("Invalid mcmod.info in " + path, e);
			}
		}
		return null;
	}
}
