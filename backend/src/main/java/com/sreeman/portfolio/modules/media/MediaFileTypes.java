package com.sreeman.portfolio.modules.media;

import org.springframework.http.MediaType;

final class MediaFileTypes {

	private MediaFileTypes() {
	}

	static MediaType of(String name) {
		if (name.endsWith(".png")) {
			return MediaType.IMAGE_PNG;
		}
		if (name.endsWith(".webp")) {
			return MediaType.parseMediaType("image/webp");
		}
		if (name.endsWith(".pdf")) {
			return MediaType.APPLICATION_PDF;
		}
		return MediaType.IMAGE_JPEG;
	}

	/** Detects the real type from the first bytes; the client-supplied content type is never trusted. */
	static String sniff(byte[] d) {
		if (d.length > 12 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		if (d.length > 12 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
			return "image/png";
		}
		if (d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F' && d[8] == 'W' && d[9] == 'E'
				&& d[10] == 'B' && d[11] == 'P') {
			return "image/webp";
		}
		if (d.length > 8 && d[0] == '%' && d[1] == 'P' && d[2] == 'D' && d[3] == 'F') {
			return "application/pdf";
		}
		return null;
	}

	static String extension(String mime) {
		return switch (mime) {
			case "image/png" -> "png";
			case "image/webp" -> "webp";
			case "application/pdf" -> "pdf";
			default -> "jpg";
		};
	}
}