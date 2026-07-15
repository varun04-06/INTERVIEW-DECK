package com.interviewdeck.service;

import com.interviewdeck.dto.*;
import com.interviewdeck.model.InterviewSession;
import com.interviewdeck.model.QAPair;
import com.interviewdeck.model.User;
import com.interviewdeck.repository.InterviewSessionRepository;
import com.interviewdeck.repository.QAPairRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class InterviewService {

    private final InterviewSessionRepository sessionRepository;
    private final QAPairRepository qaPairRepository;
    private final GroqService groqService;
    private final ResumeParsingService resumeParsingService;

    public InterviewService(
            InterviewSessionRepository sessionRepository,
            QAPairRepository qaPairRepository,
            GroqService groqService,
            ResumeParsingService resumeParsingService
    ) {
        this.sessionRepository = sessionRepository;
        this.qaPairRepository = qaPairRepository;
        this.groqService = groqService;
        this.resumeParsingService = resumeParsingService;
    }

    @Transactional
    public SessionResponse createSession(
            User user, SessionCreateRequest request, MultipartFile resume, String jobDescription
    ) {
        InterviewSession session = new InterviewSession();
        session.setUser(user);
        session.setRole(request.role());
        session.setExperience(request.experience());
        session.setCategory(request.category() != null ? request.category() : "Technical");
        session.setDifficulty(request.difficulty() != null ? request.difficulty() : "Intermediate");

        if (resume != null && !resume.isEmpty()) {
            session.setResumeText(resumeParsingService.extractText(resume));
        }
        if (jobDescription != null && !jobDescription.isBlank()) {
            session.setJobDescription(jobDescription);
        }

        sessionRepository.save(session);
        return toSessionResponse(session);
    }

    @Transactional
    public QuestionResponse generateQuestion(User user, Long sessionId) {
        InterviewSession session = getOwnedSession(user, sessionId);

        String question = groqService.generateQuestion(
                session.getRole(), session.getExperience(), session.getCategory(), session.getDifficulty(),
                session.getResumeText(), session.getJobDescription()
        );

        QAPair qa = new QAPair();
        qa.setSession(session);
        qa.setQuestion(question);
        qaPairRepository.save(qa);

        return new QuestionResponse(qa.getId(), qa.getQuestion());
    }

    @Transactional
    public FeedbackResponse evaluateAnswer(User user, Long qaId, AnswerRequest request) {
        QAPair qa = qaPairRepository.findById(qaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question not found"));

        if (!qa.getSession().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your session");
        }

        Map<String, Object> result = groqService.evaluateAnswer(qa.getQuestion(), request.answer());

        qa.setAnswer(request.answer());
        qa.setScore((Integer) result.get("score"));
        qa.setStrengths((String) result.get("strengths"));
        qa.setWeaknesses((String) result.get("weaknesses"));
        qa.setImprovements((String) result.get("improvements"));
        qa.setIdealAnswer((String) result.get("idealAnswer"));
        qaPairRepository.save(qa);

        return new FeedbackResponse(
                qa.getId(), qa.getScore(), qa.getStrengths(), qa.getWeaknesses(),
                qa.getImprovements(), qa.getIdealAnswer()
        );
    }

    @Transactional(readOnly = true)
    public List<SessionSummaryResponse> listSessions(User user) {
        return sessionRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public SessionDetailResponse getSessionDetail(User user, Long sessionId) {
        InterviewSession session = getOwnedSession(user, sessionId);

        List<QAPairResponse> qaPairs = session.getQaPairs().stream()
                .map(qa -> new QAPairResponse(
                        qa.getId(), qa.getQuestion(), qa.getAnswer(), qa.getScore(),
                        qa.getStrengths(), qa.getWeaknesses(), qa.getImprovements(),
                        qa.getIdealAnswer(), qa.getCreatedAt()
                ))
                .toList();

        return new SessionDetailResponse(
                session.getId(), session.getRole(), session.getExperience(),
                session.getCategory(), session.getDifficulty(), session.getCreatedAt(), qaPairs
        );
    }

    @Transactional
    public void deleteSession(User user, Long sessionId) {
        InterviewSession session = getOwnedSession(user, sessionId);
        sessionRepository.delete(session);
    }

    private InterviewSession getOwnedSession(User user, Long sessionId) {
        return sessionRepository.findByIdAndUser(sessionId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
    }

    private SessionResponse toSessionResponse(InterviewSession session) {
        return new SessionResponse(
                session.getId(), session.getRole(), session.getExperience(),
                session.getCategory(), session.getDifficulty(),
                session.getResumeText() != null, session.getJobDescription() != null,
                session.getCreatedAt()
        );
    }

    private SessionSummaryResponse toSummary(InterviewSession session) {
        List<Integer> scores = session.getQaPairs().stream()
                .map(QAPair::getScore)
                .filter(s -> s != null)
                .toList();

        Double average = scores.isEmpty() ? null :
                Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0) * 10) / 10.0;

        return new SessionSummaryResponse(
                session.getId(), session.getRole(), session.getExperience(),
                session.getCategory(), session.getDifficulty(), session.getCreatedAt(),
                session.getQaPairs().size(), average
        );
    }
}