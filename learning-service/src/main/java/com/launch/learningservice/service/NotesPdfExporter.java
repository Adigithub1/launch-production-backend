package com.launch.learningservice.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

/**
 * Renders markdown-ish study notes to a simple A4 PDF with PDFBox.
 * Uses the built-in Helvetica/Courier fonts, so only Latin characters are supported;
 * other scripts are printed as '?'. Use the Markdown download for those.
 */
@Component
public class NotesPdfExporter {

    public record Section(String heading, String markdown) {
    }

    private static final float MARGIN = 50f;

    public byte[] render(String title, List<Section> sections) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font mono = new PDType1Font(Standard14Fonts.FontName.COURIER);

            try (Writer w = new Writer(doc)) {
                w.paragraph(title, bold, 20f, 0f, 10f);
                for (Section s : sections) {
                    if (s.markdown() == null || s.markdown().isBlank()) {
                        continue;
                    }
                    w.paragraph(s.heading(), bold, 15f, 0f, 6f);
                    boolean inCode = false;
                    for (String raw : s.markdown().replace("\r\n", "\n").split("\n", -1)) {
                        String line = raw.stripTrailing();
                        if (line.strip().startsWith("```")) {
                            inCode = !inCode;
                            continue;
                        }
                        if (line.isBlank()) {
                            w.gap(6f);
                        } else if (inCode) {
                            w.paragraph(line, mono, 9f, 10f, 0f);
                        } else if (line.startsWith("#")) {
                            int level = 0;
                            while (level < line.length() && line.charAt(level) == '#') {
                                level++;
                            }
                            float size = level <= 1 ? 15f : level == 2 ? 13f : 12f;
                            w.paragraph(strip(line.substring(level)), bold, size, 0f, 3f);
                        } else if (line.stripLeading().startsWith("- ") || line.stripLeading().startsWith("* ")) {
                            w.paragraph("- " + strip(line.stripLeading().substring(2)), regular, 11f, 12f, 1f);
                        } else {
                            w.paragraph(strip(line), regular, 11f, 0f, 2f);
                        }
                    }
                    w.gap(10f);
                }
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not create the PDF", e);
        }
    }

    private static String strip(String s) {
        return s.replace("**", "").replace("__", "").replace("`", "").trim();
    }

    /** Keeps characters that WinAnsi Helvetica/Courier can encode; everything else becomes '?'. */
    static String sanitize(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c == '\t') {
                sb.append("    ");
            } else if (c == '\u2018' || c == '\u2019') {
                sb.append('\'');
            } else if (c == '\u201C' || c == '\u201D') {
                sb.append('"');
            } else if (c == '\u2013' || c == '\u2014') {
                sb.append('-');
            } else if (c == '\u2022') {
                sb.append('-');
            } else if ((c >= 32 && c <= 126) || (c >= 0xC0 && c <= 0xFF)) {
                sb.append(c);
            } else if (c >= 32) {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    private static final class Writer implements AutoCloseable {
        private final PDDocument doc;
        private final float width;
        private PDPageContentStream cs;
        private float y;

        Writer(PDDocument doc) throws IOException {
            this.doc = doc;
            this.width = PDRectangle.A4.getWidth() - 2 * MARGIN;
            newPage();
        }

        private void newPage() throws IOException {
            if (cs != null) {
                cs.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = PDRectangle.A4.getHeight() - MARGIN;
        }

        void gap(float h) throws IOException {
            y -= h;
            if (y < MARGIN) {
                newPage();
            }
        }

        void paragraph(String text, PDType1Font font, float size, float indent, float gapAfter) throws IOException {
            float leading = size * 1.35f;
            for (String line : wrap(sanitize(text), font, size, width - indent)) {
                if (y - leading < MARGIN) {
                    newPage();
                }
                y -= leading;
                cs.beginText();
                cs.setFont(font, size);
                cs.newLineAtOffset(MARGIN + indent, y);
                cs.showText(line);
                cs.endText();
            }
            y -= gapAfter;
        }

        private List<String> wrap(String text, PDType1Font font, float size, float max) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.split(" ")) {
                String candidate = line.length() == 0 ? word : line + " " + word;
                if (width(candidate, font, size) <= max) {
                    line.setLength(0);
                    line.append(candidate);
                    continue;
                }
                if (line.length() > 0) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                // a single word longer than the line: break it by characters
                String rest = word;
                while (width(rest, font, size) > max && rest.length() > 1) {
                    int cut = rest.length() - 1;
                    while (cut > 1 && width(rest.substring(0, cut), font, size) > max) {
                        cut--;
                    }
                    lines.add(rest.substring(0, cut));
                    rest = rest.substring(cut);
                }
                line.append(rest);
            }
            lines.add(line.toString());
            return lines;
        }

        private float width(String s, PDType1Font font, float size) throws IOException {
            return font.getStringWidth(s) / 1000f * size;
        }

        @Override
        public void close() throws IOException {
            if (cs != null) {
                cs.close();
                cs = null;
            }
        }
    }
}
