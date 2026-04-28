package com.example.quizz_appp.Controller;

import com.example.quizz_appp.dto.SocketMessage;
import com.example.quizz_appp.dto.vs.DocumentUploadResponse;
import com.example.quizz_appp.dto.vs.RoomCreateRequest;
import com.example.quizz_appp.dto.vs.RoomJoinRequest;
import com.example.quizz_appp.dto.vs.RoomResponse;
import com.example.quizz_appp.entity.Room;
import com.example.quizz_appp.entity.User;
import com.example.quizz_appp.enums.SocketEventType;
import com.example.quizz_appp.service.DocumentStore;
import com.example.quizz_appp.service.DocumentTextExtractor;
import com.example.quizz_appp.service.RoomService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/1v1/room")
public class RoomController {

        private static final Logger log = LoggerFactory.getLogger(RoomController.class);

        private final RoomService roomService;
        private final SimpMessagingTemplate messagingTemplate;
        private final DocumentStore documentStore;
        private final DocumentTextExtractor documentTextExtractor;

        public RoomController(RoomService roomService,
                             SimpMessagingTemplate messagingTemplate,
                             DocumentStore documentStore,
                             DocumentTextExtractor documentTextExtractor) {
                this.roomService = roomService;
                this.messagingTemplate = messagingTemplate;
                this.documentStore = documentStore;
                this.documentTextExtractor = documentTextExtractor;
        }

        private static String getAuthenticatedUserId(Authentication authentication) {
                if (authentication == null || !(authentication.getPrincipal() instanceof User)) {
                        throw new SecurityException("Not authenticated");
                }
                return ((User) authentication.getPrincipal()).getFirebaseUid();
        }

        // -----------------------------
        // CREATE ROOM (uses authenticated user)
        // -----------------------------
        @PostMapping("/create")
        public ResponseEntity<RoomResponse> createRoom(
                        Authentication authentication,
                        @RequestBody RoomCreateRequest request) {
                String userId = getAuthenticatedUserId(authentication);

                Room room = roomService.createRoom(request, userId);

                return ResponseEntity.ok(
                                new RoomResponse(room.getId(), room.getRoomCode(), room.getStatus(), userId));
        }

        // -----------------------------
        // JOIN ROOM (uses authenticated user)
        // -----------------------------
        @PostMapping("/join")
        public ResponseEntity<RoomResponse> joinRoom(
                        Authentication authentication,
                        @RequestBody RoomJoinRequest request) {
                String userId = getAuthenticatedUserId(authentication);

                RoomService.JoinRoomResult result = roomService.joinRoom(
                                request.getRoomCode(),
                                userId);

                Room room = result.getRoom();

                // Notify the room (host) that a player has joined
                if (room.getStatus() == com.example.quizz_appp.enums.RoomStatus.READY) {
                        SocketMessage playerJoinedMsg = new SocketMessage(
                                SocketEventType.PLAYER_JOINED,
                                Map.of(
                                        "userId", result.getAssignedUserId(),
                                        "roomStatus", room.getStatus().name(),
                                        "playerCount", 2
                                )
                        );
                        messagingTemplate.convertAndSend(
                                "/topic/room/" + room.getRoomCode(),
                                playerJoinedMsg
                        );
                }

                return ResponseEntity.ok(
                                new RoomResponse(
                                        room.getId(),
                                        room.getRoomCode(),
                                        room.getStatus(),
                                        result.getAssignedUserId()));
        }

        // -----------------------------
        // UPLOAD DOCUMENT (PDF/Word) FOR ROOM QUIZ
        // -----------------------------
        @PostMapping(value = "/upload-document", consumes = "multipart/form-data")
        public ResponseEntity<?> uploadDocument(
                        Authentication authentication,
                        @RequestParam("file") MultipartFile file) {
                getAuthenticatedUserId(authentication);

                if (file == null || file.isEmpty()) {
                        return ResponseEntity.badRequest().body(Map.of("error", "No file uploaded"));
                }
                String contentType = file.getContentType();
                if (!DocumentTextExtractor.isSupportedContentType(contentType)) {
                        return ResponseEntity.badRequest().body(Map.of("error",
                                "Unsupported file type. Use PDF or Word (.docx)."));
                }

                try {
                        byte[] bytes = file.getBytes();
                        String text = documentTextExtractor.extractText(bytes, contentType);
                        if (text == null || text.isBlank()) {
                                return ResponseEntity.badRequest().body(Map.of("error",
                                        "Document contains no extractable text."));
                        }
                        String documentId = UUID.randomUUID().toString();
                        documentStore.put(documentId, text);
                        log.info("Stored document for room quiz, documentId={}, size={}", documentId, text.length());
                        return ResponseEntity.ok(new DocumentUploadResponse(documentId));
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
                } catch (Exception e) {
                        log.warn("Document upload failed: {}", e.getMessage());
                        return ResponseEntity.status(500).body(Map.of("error", "Failed to process document: " + e.getMessage()));
                }
        }
}
