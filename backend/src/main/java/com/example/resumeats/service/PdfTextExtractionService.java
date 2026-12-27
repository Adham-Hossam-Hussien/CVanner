package com.example.resumeats.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDStream;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Reads the text of a PDF. A small file can be built to unpack to gigabytes or to take hours to
 * read, so the size, the pages, the text and the time are all limited.
 */
@Service
public class PdfTextExtractionService {

	static final int MAX_PAGES = 50;
	/** Everything in the file, pictures and fonts included. */
	static final int MAX_UNPACKED_BYTES = 100 * 1024 * 1024;
	/** What draws the pages, without pictures and fonts. */
	static final int MAX_PAGE_BYTES = 20 * 1024 * 1024;
	private static final int MAX_STREAMS_PER_PAGE = 200;
	/** Streams packed in an unusual way can't be measured first, so only small ones are read. */
	private static final int MAX_UNMEASURED_BYTES = 100 * 1024;
	private static final long MAX_NANOS = 10_000_000_000L;

	public String extractText(MultipartFile file) throws IOException {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("PDF file is empty");
		}
		return extractText(file.getBytes());
	}

	String extractText(byte[] pdf) {
		// Some programs write a few bytes before the mark
		String start = new String(pdf, 0, Math.min(pdf.length, 1024), StandardCharsets.ISO_8859_1);
		if (!start.contains("%PDF-")) {
			throw new IllegalArgumentException("File is not a PDF");
		}
		checkUnpackedSize(pdf);
		try (PDDocument document = Loader.loadPDF(pdf)) {
			if (document.getNumberOfPages() > MAX_PAGES) {
				throw new Refused("PDF has too many pages");
			}
			checkPages(document);
			Writer text = new LimitedWriter();
			new TimedStripper().writeText(document, text);
			return text.toString().trim();
		} catch (Refused e) {
			throw e;
		} catch (IOException | RuntimeException e) {
			// Broken files and files with a password
			throw new IllegalArgumentException("PDF could not be read", e);
		}
	}

	private static void checkUnpackedSize(byte[] pdf) {
		byte[] mark = "stream".getBytes(StandardCharsets.US_ASCII);
		long total = 0;
		for (int i = 0; i + mark.length < pdf.length; i++) {
			int data = i;
			while (data - i < mark.length && pdf[data] == mark[data - i]) {
				data++;
			}
			if (data - i < mark.length) {
				continue;
			}
			while (data < pdf.length && (pdf[data] == '\r' || pdf[data] == '\n')) {
				data++;
			}
			total += unpackedSize(pdf, data, MAX_UNPACKED_BYTES - total);
		}
	}

	private static void checkPages(PDDocument document) throws IOException {
		long total = 0;
		for (PDPage page : document.getPages()) {
			Iterator<PDStream> streams = page.getContentStreams();
			for (int count = 0; streams.hasNext(); count++) {
				if (count == MAX_STREAMS_PER_PAGE) {
					throw new Refused("PDF is too complex");
				}
				PDStream stream = streams.next();
				byte[] packed;
				try (InputStream raw = stream.getCOSObject().createRawInputStream()) {
					packed = raw.readAllBytes();
				}
				List<COSName> filters = stream.getFilters();
				if (filters.isEmpty()) {
					total += packed.length;
				} else if (filters.equals(List.of(COSName.FLATE_DECODE))) {
					total += unpackedSize(packed, 0, MAX_PAGE_BYTES - total);
				} else if (packed.length > MAX_UNMEASURED_BYTES) {
					throw new Refused("PDF is too complex");
				}
				if (total > MAX_PAGE_BYTES) {
					throw new Refused("PDF is too complex");
				}
			}
		}
	}

	/** Unpacks without keeping the result. Data that isn't packed counts as 0. */
	private static long unpackedSize(byte[] data, int start, long limit) {
		Inflater inflater = new Inflater();
		try {
			inflater.setInput(data, start, data.length - start);
			byte[] buffer = new byte[64 * 1024];
			long total = 0;
			int read;
			while ((read = inflater.inflate(buffer)) > 0) {
				// Packed data inside packed data hides its real size
				boolean packedTwice = total == 0 && read > 1 && buffer[0] == 0x78
						&& (buffer[1] == 0x01 || buffer[1] == 0x5E || buffer[1] == (byte) 0x9C || buffer[1] == (byte) 0xDA);
				total += read;
				if (packedTwice || total > limit) {
					throw new Refused("PDF is too complex");
				}
			}
			return total;
		} catch (DataFormatException e) {
			return 0;
		} finally {
			inflater.end();
		}
	}

	private static class Refused extends IllegalArgumentException {
		Refused(String message) {
			super(message);
		}
	}

	private static class LimitedWriter extends StringWriter {
		@Override
		public void write(String text) {
			super.write(text);
			if (getBuffer().length() > ResumeSkillsExtractionService.MAX_TEXT_LENGTH) {
				throw new Refused("Text is too long");
			}
		}
	}

	private static class TimedStripper extends PDFTextStripper {
		private final long start = System.nanoTime();

		@Override
		protected void processOperator(Operator operator, List<COSBase> operands) throws IOException {
			if (System.nanoTime() - start > MAX_NANOS) {
				throw new Refused("PDF is too complex");
			}
			super.processOperator(operator, operands);
		}
	}
}
