package com.sreeman.portfolio.modules.media;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Development and single-server storage: files in a directory, served by {@link MediaFileController}. */
public class LocalFileStorage implements FileStorage {

	private final Path dir;

	public LocalFileStorage(Path dir) {
		this.dir = dir.toAbsolutePath().normalize();
	}

	@Override
	public String provider() {
		return "LOCAL";
	}

	@Override
	public String store(String publicId, byte[] data, String mimeType, boolean image) {
		try {
			Files.createDirectories(dir);
			Files.write(resolve(publicId), data);
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return "/api/public/media/files/" + publicId;
	}

	@Override
	public void delete(String publicId, boolean image) {
		try {
			Files.deleteIfExists(resolve(publicId));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	public Path resolve(String name) {
		Path p = dir.resolve(name).normalize();
		if (!p.startsWith(dir)) {
			throw new IllegalArgumentException("invalid file name");
		}
		return p;
	}
}