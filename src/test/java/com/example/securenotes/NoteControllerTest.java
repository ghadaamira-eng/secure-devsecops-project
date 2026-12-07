package com.example.securenotes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class NoteControllerTest {

    private final NoteController controller = new NoteController();

    @Test
    void createThenGetReturnsTheNote() {
        ResponseEntity<Note> created = controller.create(new NoteRequest("hello"));
        assertEquals(201, created.getStatusCode().value());
        assertNotNull(created.getBody());

        ResponseEntity<Note> found = controller.get(created.getBody().id());
        assertEquals(200, found.getStatusCode().value());
        assertEquals("hello", found.getBody().text());
    }

    @Test
    void blankTextIsRejected() {
        assertEquals(400, controller.create(new NoteRequest("   ")).getStatusCode().value());
    }

    @Test
    void nullTextIsRejected() {
        assertEquals(400, controller.create(new NoteRequest(null)).getStatusCode().value());
    }

    @Test
    void textLongerThan200CharactersIsRejected() {
        String tooLong = "a".repeat(201);
        assertEquals(400, controller.create(new NoteRequest(tooLong)).getStatusCode().value());
    }

    @Test
    void textOf200CharactersIsAccepted() {
        String maxLength = "a".repeat(200);
        assertEquals(201, controller.create(new NoteRequest(maxLength)).getStatusCode().value());
    }

    @Test
    void unknownNoteReturnsNotFound() {
        assertEquals(404, controller.get(999L).getStatusCode().value());
    }

    @Test
    void creationIsLimitedTo1000Notes() {
        for (int i = 0; i < 1000; i++) {
            controller.create(new NoteRequest("note " + i));
        }
        assertEquals(429, controller.create(new NoteRequest("one more")).getStatusCode().value());
    }
}