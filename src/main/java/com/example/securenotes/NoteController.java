package com.example.securenotes;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private static final int MAX_TEXT_LENGTH = 200;
    private static final int MAX_NOTES = 1000;

    private final Map<Long, Note> notes = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @GetMapping
    public List<Note> list() {
        return notes.values().stream()
                .sorted(Comparator.comparingLong(Note::id))
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Note> get(@PathVariable long id) {
        Note note = notes.get(id);
        if (note == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(note);
    }

    @PostMapping
    public ResponseEntity<Note> create(@RequestBody NoteRequest request) {
        if (request == null || request.text() == null
                || request.text().isBlank()
                || request.text().length() > MAX_TEXT_LENGTH) {
            return ResponseEntity.badRequest().build();
        }
        if (notes.size() >= MAX_NOTES) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }
        long id = sequence.incrementAndGet();
        Note note = new Note(id, request.text().strip());
        notes.put(id, note);
        return ResponseEntity.status(HttpStatus.CREATED).body(note);
    }
}