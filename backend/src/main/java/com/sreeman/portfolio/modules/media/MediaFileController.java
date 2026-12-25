package com.sreeman.portfolio.modules.media;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;

/** Serves files stored on local disk. Not registered with Cloudinary, which serves its own URLs. */
@RestController
class MediaFileController {

	private static final Pattern NAME = Pattern.compile("[a-f0-9]{32}\\.(jpg|png|webp|pdf)");
	private final FileStorage storage;

	MediaFileController(FileStorage storage) {
		this.storage = storage;
	}

	@GetMapping("/api/public/media/files/{name}")
	ResponseEntity<Resource> file(@PathVariable String name) throws IOException {
		if (!(storage instanceof LocalFileStorage local) || !NAME.matcher(name).matches()) {
			return ResponseEntity.notFound().build();
		}
		Path path = local.resolve(name);
		if (!Files.isRegularFile(path)) {
			return ResponseEntity.notFound().build();
		}
		MediaType type = MediaFileTypes.of(name);
		return ResponseEntity.ok()
			.contentType(type)
			.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(name).build().toString())
			.header("X-Content-Type-Options", "nosniff")
			.header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'")
			.cacheControl(CacheControl.maxAge(Duration.ofDays(30)).immutable().cachePublic())
			.body(new FileSystemResource(path));
	}
}