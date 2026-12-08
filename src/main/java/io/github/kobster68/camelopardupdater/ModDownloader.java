package io.github.kobster68.camelopardupdater;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.JsonObject;

public class ModDownloader {
	
	private static final short CONNECTION_TIMEOUT = 5000;
	private static final short READ_TIMEOUT = 10000;
	
	public static Path download(JsonObject asset) throws IOException {
		
		URL url = new URL(asset.get("browser_download_url").getAsString());
		long expectedSize = asset.get("size").getAsLong();
		
		HttpURLConnection connection = (HttpURLConnection) url.openConnection();
		
		connection.setConnectTimeout(CONNECTION_TIMEOUT);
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
	
}
