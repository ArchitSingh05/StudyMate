package study.service;

import org.springframework.stereotype.Service;
import study.model.Passage;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

/** Reads the upload one page at a time and hands each page to the chunker. */
@Service
public class DocumentReader {
    private final TextChunker chunker;

    public DocumentReader(TextChunker chunker) {
        this.chunker = chunker;
    }

    public List<Passage> read(MultipartFile file) throws IOException {
        var passages = new ArrayList<Passage>();
        String name = Objects.toString(file.getOriginalFilename(), "").toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf")) {
            try (var pdf = Loader.loadPDF(file.getBytes())) {
                var stripper = new PDFTextStripper();
                for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                    stripper.setStartPage(page);
                    stripper.setEndPage(page);
                    passages.addAll(chunker.split(page, stripper.getText(pdf)));
                }
            }
        } else if (name.endsWith(".txt")) {
            passages.addAll(chunker.split(1, new String(file.getBytes(), StandardCharsets.UTF_8)));
        } else throw new ResponseStatusException(BAD_REQUEST, "Choose a PDF or TXT file.");
        if (passages.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "No readable text. Try a text-based PDF.");
        return passages;
    }
}
