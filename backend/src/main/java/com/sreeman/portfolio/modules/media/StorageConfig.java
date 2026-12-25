package com.sreeman.portfolio.modules.media;

import com.sreeman.portfolio.config.AppProperties;
import java.nio.file.Path;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class StorageConfig {

	@Bean
	FileStorage fileStorage(AppProperties props) {
		AppProperties.Storage s = props.storage();
		if (notBlank(s.cloudinaryCloudName()) && notBlank(s.cloudinaryApiKey()) && notBlank(s.cloudinaryApiSecret())) {
			return new CloudinaryFileStorage(s.cloudinaryCloudName(), s.cloudinaryApiKey(), s.cloudinaryApiSecret());
		}
		return new LocalFileStorage(Path.of(s.localDir()));
	}

	private static boolean notBlank(String v) {
		return v != null && !v.isBlank();
	}
}