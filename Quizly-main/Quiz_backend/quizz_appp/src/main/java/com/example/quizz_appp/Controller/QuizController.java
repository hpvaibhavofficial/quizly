package com.example.quizz_appp.Controller;

import com.example.quizz_appp.dto.Question.QuizRequest;
import com.example.quizz_appp.dto.Question.QuizResponse;
import com.example.quizz_appp.dto.Score.QuizScoreRequest;
import com.example.quizz_appp.dto.Score.QuizScoreResponse;
import com.example.quizz_appp.dto.QuestionAnswerDTO;
import com.example.quizz_appp.service.MockQuizService;
import com.example.quizz_appp.service.PythonQuizClient;
import com.example.quizz_appp.service.QuizzService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/qizzsection")
public class QuizController {

    private static final Logger logger = LoggerFactory.getLogger(QuizController.class);

    private final MockQuizService mockQuizService;
    private final PythonQuizClient pythonQuizClient;

    public QuizController(PythonQuizClient pythonQuizClient, MockQuizService mockQuizService) {
        this.pythonQuizClient = pythonQuizClient;
        this.mockQuizService = mockQuizService;
    }

    /**
     * Start a quiz - works for both static quizzes and multiplayer.
     * Uses AI-generated questions when Python service is enabled and available.
     * Falls back to mock questions otherwise.
     */
    @GetMapping("/start")
    public ResponseEntity<?> startQuiz(
            @RequestParam String category,
            @RequestParam(defaultValue = "10") int questionCount,
            @RequestParam(defaultValue = "medium") String difficulty,
            @RequestParam(defaultValue = "false") boolean useAI,
            @RequestParam(defaultValue = "false") boolean examMode,
            @RequestParam(defaultValue = "false") boolean negativeMarkingRequested,
            @RequestParam(defaultValue = "false") boolean reasoningOnly,
            @RequestParam(defaultValue = "exam") String tone
    ) {
        logger.info("Starting quiz - category: {}, questions: {}, difficulty: {}, useAI: {}, examMode: {}, negativeMarkingRequested: {}, reasoningOnly: {}, tone: {}",
                category, questionCount, difficulty, useAI, examMode, negativeMarkingRequested, reasoningOnly, tone);

        QuizResponse response;

        if (useAI && pythonQuizClient.isPythonEnabled()) {
            try {
                response = pythonQuizClient.fetchQuiz(category, questionCount, difficulty, examMode, negativeMarkingRequested, reasoningOnly, tone);
                logger.info("Quiz generated using AI service");
            } catch (Exception e) {
                logger.warn("AI service failed, falling back to mock questions: {}", e.getMessage());
                response = mockQuizService.getQuiz(category, questionCount);
            }
        } else {
            response = mockQuizService.getQuiz(category, questionCount);
            logger.info("Quiz generated using mock service");
        }

        // Backward-compatible exam metadata:
        // - default marks = 1
        // - default negative marks only when explicitly requested
        if (response != null && response.getQuestions() != null) {
            response.setExamMode(examMode);
            response.setNegativeMarkingRequested(negativeMarkingRequested);
            for (var q : response.getQuestions()) {
                if (q == null) continue;
                if (q.getMarks() <= 0.0) q.setMarks(1.0);
                if (q.getNegativeMarks() < 0.0) q.setNegativeMarks(0.0);
                if (negativeMarkingRequested) {
                    // Common default in many MCQ exams (but varies). Keep as metadata only.
                    if (q.getNegativeMarks() == 0.0) q.setNegativeMarks(0.25);
                } else {
                    q.setNegativeMarks(0.0);
                }
            }
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Generate a custom quiz from an uploaded PDF.
     * Extracts text from the PDF and uses the Python AI service to generate questions.
     */
    @PostMapping("/from-pdf")
    public ResponseEntity<?> quizFromPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "10") int questionCount,
            @RequestParam(defaultValue = "medium") String difficulty
    ) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No file uploaded"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().contains("pdf")) {
            return ResponseEntity.badRequest().body(Map.of("error", "File must be a PDF"));
        }
        logger.info("Processing PDF for quiz, questionCount={}, difficulty={}", questionCount, difficulty);

        if (!pythonQuizClient.isPythonEnabled()) {
            return ResponseEntity.status(503).body(Map.of(
                    "error", "AI quiz service is not enabled. Enable quiz.python.enabled and run the Python service."
            ));
        }

        try {
            String text;
            try (PDDocument document = Loader.loadPDF(file.getBytes())) {
                PDFTextStripper stripper = new PDFTextStripper();
                text = stripper.getText(document);
            }
            if (text == null || text.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "PDF contains no extractable text"));
            }
            QuizResponse response = pythonQuizClient.fetchQuizFromText(text, questionCount, difficulty);
            if (response.getQuestions() == null || response.getQuestions().isEmpty()) {
                return ResponseEntity.status(500).body(Map.of("error", "No questions could be generated from the PDF"));
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.warn("PDF quiz generation failed: {}", e.getMessage());
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Health check for AI quiz service
     */
    @GetMapping("/ai-status")
    public ResponseEntity<?> getAIStatus() {
        boolean enabled = pythonQuizClient.isPythonEnabled();
        boolean healthy = enabled && pythonQuizClient.isServiceHealthy();

        return ResponseEntity.ok(Map.of(
                "aiEnabled", enabled,
                "serviceHealthy", healthy,
                "status", healthy ? "AI quiz generation available" : "Using mock questions"
        ));
    }

    /**
     * Optional: server-side scoring for exam-style marking.
     *
     * Note: This is not tamper-proof unless attempts reference server-issued question IDs.
     * For now, it provides a consistent scoring function for clients.
     */
    @PostMapping("/score")
    public ResponseEntity<?> scoreQuiz(@RequestBody QuizScoreRequest request) {
        List<com.example.quizz_appp.dto.Score.QuestionAttemptDTO> attempts =
                request != null ? request.getAttempts() : null;
        if (attempts == null || attempts.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No attempts provided"));
        }

        boolean applyNegative = request.isExamMode() && request.isNegativeMarkingRequested();
        int correct = 0;
        int wrong = 0;
        int unanswered = 0;
        double marksTotal = 0.0;

        for (com.example.quizz_appp.dto.Score.QuestionAttemptDTO a : attempts) {
            if (a == null) continue;
            boolean multi = a.getCorrectAnswers() != null && a.getCorrectAnswers().size() > 1;
            boolean isUnanswered = multi
                    ? (a.getSelectedAnswers() == null)
                    : (a.getSelectedAnswer() == null || a.getSelectedAnswer() < 0);
            if (isUnanswered) {
                unanswered++;
                continue;
            }

            QuestionAnswerDTO qdto = new QuestionAnswerDTO();
            qdto.setCorrectOption(a.getCorrectAnswer());
            qdto.setCorrectOptions(a.getCorrectAnswers());
            qdto.setSelectedOption(a.getSelectedAnswer() != null ? a.getSelectedAnswer() : -1);
            qdto.setSelectedOptions(a.getSelectedAnswers());

            boolean isCorrect = QuizzService.isAnswerCorrect(qdto);
            if (isCorrect) {
                correct++;
                marksTotal += (a.getMarks() > 0.0 ? a.getMarks() : 1.0);
            } else {
                wrong++;
                if (applyNegative) {
                    double neg = a.getNegativeMarks();
                    if (neg < 0.0) neg = 0.0;
                    marksTotal -= neg;
                }
            }
        }

        QuizScoreResponse resp = new QuizScoreResponse();
        resp.setTotalQuestions(request.getAttempts().size());
        resp.setCorrectCount(correct);
        resp.setWrongCount(wrong);
        resp.setUnansweredCount(unanswered);
        resp.setTotalMarks(marksTotal);
        resp.setNegativeMarkingApplied(applyNegative);

        return ResponseEntity.ok(resp);
    }
}
