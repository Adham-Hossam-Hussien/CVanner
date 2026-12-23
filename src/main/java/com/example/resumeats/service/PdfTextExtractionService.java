package com.example.resumeats.service;

import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PdfTextExtractionService {

	public String extractText(MultipartFile file)throws IOException  {
		if(file == null|| file.isEmpty()) {
			throw new IllegalArgumentException("PDF file is empty");
		}
		try(PDDocument document = Loader.loadPDF(file.getBytes())){
			
			PDFTextStripper textStripper = new PDFTextStripper();
			
			String extractedText = textStripper.getText(document);
			
			return extractedText.trim();
			
		}
	}
}
