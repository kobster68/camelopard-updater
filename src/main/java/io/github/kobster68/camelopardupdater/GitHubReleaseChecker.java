package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class GitHubReleaseChecker {

	private static final String LATEST_RELEASE_URL =
	        "https://api.github.com/repos/quentin452/Mo-Creatures-Continuation/releases/latest";
	private static final short CONNECTION_TIMEOUT = 3000;
	
	public static JsonObject fetchLatestRelease() throws IOException {
		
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

}
