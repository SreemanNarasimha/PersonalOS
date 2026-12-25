package com.sreeman.portfolio.modules.media;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Signed uploads to Cloudinary (the API secret never leaves the backend). */
public class CloudinaryFileStorage implements FileStorage {

	private final String cloudName;
	private final String apiKey;
	private final String apiSecret;
	private final RestClient client = RestClient.create();

	public CloudinaryFileStorage(String cloudName, String apiKey, String apiSecret) {
		this.cloudName = cloudName;
		this.apiKey = apiKey;
		this.apiSecret = apiSecret;
	}

	@Override
	public String provider() {
		return "CLOUDINARY";
	}

	@Override
	@SuppressWarnings("unchecked")
	public String store(String publicId, byte[] data, String mimeType, boolean image) {
		String id = stripExtension(publicId);
		long timestamp = System.currentTimeMillis() / 1000;
		String signature = sign(Map.of("public_id", id, "timestamp", Long.toString(timestamp)));
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("file", new ByteArrayResource(data) {
			@Override
			public String getFilename() {
				return publicId;
			}
		});
		form.add("public_id", id);
		form.add("timestamp", timestamp);
		form.add("api_key", apiKey);
		form.add("signature", signature);
		Map<String, Object> body = client.post()
			.uri("https://api.cloudinary.com/v1_1/{cloud}/{type}/upload", cloudName, image ? "image" : "raw")
			.contentType(MediaType.MULTIPART_FORM_DATA)
			.body(form)
			.retrieve()
			.body(Map.class);
		return (String) body.get("secure_url");
	}

	@Override
	public void delete(String publicId, boolean image) {
		String id = image ? stripExtension(publicId) : publicId;
		long timestamp = System.currentTimeMillis() / 1000;
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("public_id", id);
		form.add("timestamp", Long.toString(timestamp));
		form.add("api_key", apiKey);
		form.add("signature", sign(Map.of("public_id", id, "timestamp", Long.toString(timestamp))));
		client.post()
			.uri("https://api.cloudinary.com/v1_1/{cloud}/{type}/destroy", cloudName, image ? "image" : "raw")
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.toBodilessEntity();
	}

	/** SHA-1 of the sorted "k=v&k=v" parameters followed by the secret (Cloudinary's signing rule). */
	String sign(Map<String, String> params) {
		String joined = new java.util.TreeMap<>(params).entrySet()
			.stream()
			.map(e -> e.getKey() + "=" + e.getValue())
			.collect(java.util.stream.Collectors.joining("&"));
		try {
			byte[] digest = MessageDigest.getInstance("SHA-1").digest((joined + apiSecret).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (java.security.NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static String stripExtension(String name) {
		int dot = name.lastIndexOf('.');
		return dot > 0 ? name.substring(0, dot) : name;
	}
}