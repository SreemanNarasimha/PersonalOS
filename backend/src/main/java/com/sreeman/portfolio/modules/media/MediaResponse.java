package com.sreeman.portfolio.modules.media;

/** The {@code Media} object embedded wherever a file is referenced (API_CONTRACT.md §1.2). */
public record MediaResponse(long id, String url, String resourceType, String mimeType, Integer width, Integer height,
		String altText) {

	public static MediaResponse of(MediaAsset asset) {
		return asset == null ? null
				: new MediaResponse(asset.getId(), asset.getUrl(), asset.getResourceType(), asset.getMimeType(),
						asset.getWidth(), asset.getHeight(), asset.getAltText());
	}
}
