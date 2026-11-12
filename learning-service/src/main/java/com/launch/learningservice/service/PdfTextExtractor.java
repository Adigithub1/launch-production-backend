package com.launch.learningservice.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/** Extracts text page by page with Apache PDFBox 3.x. Scanned (image-only) PDFs return no pages. */
@Component
public class PdfTextExtractor {

    public record Page(int number, String text) {
    }

    private static final int MAX_PAGES = 2000;

    public List<Page> extract(byte[] pdf) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            int total = doc.getNumberOfPages();
            if (total > MAX_PAGES) {
                throw new IllegalArgumentException("PDF has " + total + " pages; the limit is " + MAX_PAGES);
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            List<Page> pages = new ArrayList<>();
            for (int p = 1; p <= total; p++) {
                stripper.setStartPage(p);
                stripper.setEndPage(p);
                String text = stripper.getText(doc);
                if (text != null && !text.isBlank()) {
                    pages.add(new Page(p, text));
                }
            }
            return pages;
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the PDF (it may be corrupted or password protected)", e);
        }
    }
}
