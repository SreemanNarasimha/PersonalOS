package com.sreeman.portfolio.modules.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sreeman.portfolio.support.IntegrationTest;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class MediaResumeApiTest extends IntegrationTest {

	private static byte[] png() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(new BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB), "png", out);
		return out.toByteArray();
	}

	private static byte[] pdf() {
		return ("%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF").getBytes(StandardCharsets.US_ASCII);
	}

	private ResultActions upload(Browser b, String name, byte[] bytes, String purpose, String alt) throws Exception {
		var req = multipart("/api/admin/media").file(new MockMultipartFile("file", name, "application/octet-stream", bytes))
			.param("purpose", purpose);
		if (alt != null) {
			req.param("altText", alt);
		}
		return b.perform(req);
	}

	@Test
	void uploadRequiresLogin() throws Exception {
		mvc.perform(multipart("/api/admin/media").file(new MockMultipartFile("file", "a.png", "image/png", png()))
			.param("purpose", "PROJECT").param("altText", "x")).andExpect(status().is4xxClientError());
	}

	@Test
	void imageUploadStoresServesAndReadsDimensions() throws Exception {
		Browser b = admin();
		ResultActions res = upload(b, "shot.png", png(), "PROJECT", "A screenshot").andExpect(status().isCreated())
			.andExpect(jsonPath("$.resourceType").value("IMAGE"))
			.andExpect(jsonPath("$.width").value(40))
			.andExpect(jsonPath("$.height").value(30))
			.andExpect(jsonPath("$.altText").value("A screenshot"));
		String url = body(res).get("url").asString();
		assertThat(url).startsWith("/api/public/media/files/").endsWith(".png");
		mvc.perform(get(url)).andExpect(status().isOk()).andExpect(header().string("Content-Type", "image/png"))
			.andExpect(header().string("X-Content-Type-Options", "nosniff"));
	}

	@Test
	void uploadValidatesContentSizePurposeAndAlt() throws Exception {
		Browser b = admin();
		upload(b, "evil.png", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8), "PROJECT", "x")
			.andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("file"));
		upload(b, "a.png", png(), "PROJECT", null).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("altText"));
		upload(b, "a.png", png(), "NOPE", "x").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("purpose"));
		upload(b, "a.pdf", pdf(), "PROJECT", null).andExpect(status().isBadRequest());
		upload(b, "a.png", png(), "RESUME", "x").andExpect(status().isBadRequest());
		byte[] big = new byte[5 * 1024 * 1024 + 10];
		System.arraycopy(png(), 0, big, 0, 8);
		upload(b, "big.png", big, "PROJECT", "x").andExpect(status().isBadRequest());
	}

	@Test
	void unsafeFileNamesAreNotFound() throws Exception {
		mvc.perform(get("/api/public/media/files/..%2F..%2Fapplication.yml")).andExpect(status().is4xxClientError());
		mvc.perform(get("/api/public/media/files/notahash.png")).andExpect(status().isNotFound());
	}

	@Test
	void altTextCanBeEditedAndMediaDeleted() throws Exception {
		Browser b = admin();
		long id = body(upload(b, "a.png", png(), "PROJECT", "old")).get("id").asLong();
		b.perform(patch("/api/admin/media/" + id).contentType("application/json").content("{\"altText\":\"new\"}"))
			.andExpect(status().isOk()).andExpect(jsonPath("$.altText").value("new"));
		b.perform(patch("/api/admin/media/" + id).contentType("application/json").content("{\"altText\":\"\"}"))
			.andExpect(status().isBadRequest());
		b.perform(delete("/api/admin/media/" + id)).andExpect(status().isNoContent());
		b.get("/api/admin/media").andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void resumeLifecycle() throws Exception {
		Browser b = admin();
		mvc.perform(get("/api/public/resume")).andExpect(status().isNotFound());

		var first = b.perform(multipart("/api/admin/resumes").file(new MockMultipartFile("file", "cv.pdf", "application/pdf", pdf()))
			.param("label", "Java Full Stack")).andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true));
		long firstId = body(first).get("id").asLong();
		var second = b.perform(multipart("/api/admin/resumes").file(new MockMultipartFile("file", "cv2.pdf", "application/pdf", pdf()))
			.param("label", "QA").param("activate", "false")).andExpect(status().isCreated())
			.andExpect(jsonPath("$.active").value(false));
		long secondId = body(second).get("id").asLong();

		mvc.perform(get("/api/public/resume")).andExpect(status().isOk()).andExpect(jsonPath("$.label").value("Java Full Stack"))
			.andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.startsWith("/api/public/media/files/")));

		b.perform(delete("/api/admin/resumes/" + firstId)).andExpect(status().isConflict());
		b.perform(patch("/api/admin/resumes/" + secondId + "/activate")).andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(true));
		assertThat(jdbc.sql("SELECT count(*) FROM resumes WHERE active").query(Long.class).single()).isEqualTo(1);
		b.perform(delete("/api/admin/resumes/" + firstId)).andExpect(status().isNoContent());
		b.get("/api/admin/resumes").andExpect(jsonPath("$.length()").value(1));
		long mediaId = jdbc.sql("SELECT media_id FROM resumes").query(Long.class).single();
		b.perform(delete("/api/admin/media/" + mediaId)).andExpect(status().isConflict());
	}
}