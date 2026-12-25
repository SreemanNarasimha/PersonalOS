package com.sreeman.portfolio.modules.media;

/** Where uploaded bytes live. Local disk by default; Cloudinary when its credentials are configured. */
public interface FileStorage {

	String provider();

	/** Stores the bytes and returns the URL they will be served from. */
	String store(String publicId, byte[] data, String mimeType, boolean image);

	void delete(String publicId, boolean image);
}