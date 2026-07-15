package com.interviewdeck.controller;

import com.interviewdeck.dto.SessionDetailResponse;
import com.interviewdeck.dto.SessionSummaryResponse;
import com.interviewdeck.model.User;
import com.interviewdeck.service.InterviewService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
public class HistoryController {

    private final InterviewService interviewService;

    public HistoryController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @GetMapping
    public List<SessionSummaryResponse> listSessions(@AuthenticationPrincipal User user) {
        return interviewService.listSessions(user);
    }

    @GetMapping("/{sessionId}")
    public SessionDetailResponse getSession(@AuthenticationPrincipal User user, @PathVariable Long sessionId) {
        return interviewService.getSessionDetail(user, sessionId);
    }

    @DeleteMapping("/{sessionId}")
    public Map<String, Boolean> deleteSession(@AuthenticationPrincipal User user, @PathVariable Long sessionId) {
        interviewService.deleteSession(user, sessionId);
        return Map.of("deleted", true);
    }
}
