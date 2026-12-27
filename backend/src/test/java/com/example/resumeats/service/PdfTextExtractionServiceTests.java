package com.example.resumeats.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PdfTextExtractionServiceTests {

	private final PdfTextExtractionService service = new PdfTextExtractionService();

	/** All pages share one stream, so the file stays small. */
	private static byte[] pdf(int pages, int spaces, String text, COSName filter, String password) throws IOException {
		try (PDDocument document = new PDDocument(); ByteArrayOutputStream file = new ByteArrayOutputStream()) {
			PDStream content = new PDStream(document);
			try (OutputStream out = content.createOutputStream(filter)) {
				out.write(("BT /F1 12 Tf 60 700 Td (" + text + ") Tj ET").getBytes());
				byte[] blank = " ".repeat(1024 * 1024).getBytes();
				for (int left = spaces; left > 0; left -= blank.length) {
					out.write(blank, 0, Math.min(left, blank.length));
				}
			}
			PDResources resources = new PDResources();
			resources.put(COSName.getPDFName("F1"), new PDType1Font(FontName.HELVETICA));
			for (int i = 0; i < pages; i++) {
				PDPage page = new PDPage();
				page.setResources(resources);
				page.setContents(content);
				document.addPage(page);
			}
			if (password != null) {
				document.protect(new StandardProtectionPolicy("owner", password, new AccessPermission()));
			}
			document.save(file);
			return file.toByteArray();
		}
	}

	private void refuses(byte[] file, String message) {
		assertThatThrownBy(() -> service.extractText(file)).isInstanceOf(IllegalArgumentException.class)
				.hasMessage(message);
	}

	@Test
	void readsNormalPdfs() throws IOException {
		assertThat(service.extractText(pdf(1, 0, "Forklift", COSName.FLATE_DECODE, null))).isEqualTo("Forklift");
		assertThat(service.extractText(pdf(50, 0, "Forklift", COSName.FLATE_DECODE, null))).startsWith("Forklift");
		assertThat(service.extractText(pdf(1, 0, "Forklift", COSName.LZW_DECODE, null))).isEqualTo("Forklift");
		// No password is needed to open it, only to change it
		assertThat(service.extractText(pdf(1, 0, "Forklift", COSName.FLATE_DECODE, ""))).isEqualTo("Forklift");
	}

	@Test
	void refusesFilesItCannotOpen() throws IOException {
		refuses("<html><script>alert(1)</script>".getBytes(), "File is not a PDF");
		refuses("%PDF-1.4\n garbage".getBytes(), "PDF could not be read");
		refuses(pdf(1, 0, "Forklift", COSName.FLATE_DECODE, "secret"), "PDF could not be read");
	}

	@Test
	void refusesSmallFilesThatAreHugeInside() throws IOException {
		int mega = 1024 * 1024;
		refuses(pdf(51, 0, "a", COSName.FLATE_DECODE, null), "PDF has too many pages");
		refuses(pdf(1, 101 * mega, "a", COSName.FLATE_DECODE, null), "PDF is too complex");
		refuses(pdf(1, 21 * mega, "a", COSName.FLATE_DECODE, null), "PDF is too complex");
		// Small once, but read again for every page
		refuses(pdf(50, mega, "a", COSName.FLATE_DECODE, null), "PDF is too complex");
		refuses(pdf(50, 0, "abcdefghi ".repeat(300), COSName.FLATE_DECODE, null), "Text is too long");
	}

	@ParameterizedTest
	@ValueSource(strings = { "a.", "a-a@", "github.com/", "phone 1 ", "linkedin.com/in/" })
	void findsContactDetailsQuicklyInAnyText(String part) {
		String text = part.repeat(100_000 / part.length());
		org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(2),
				() -> new ResumeParserService().extractContactInfo(text));
	}
}
