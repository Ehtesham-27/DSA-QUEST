package com.questdsa.service;

import com.questdsa.dto.FocusSessionResponse;
import com.questdsa.dto.FocusSummaryResponse;
import com.questdsa.dto.StartFocusSessionRequest;

import java.util.List;

public interface FocusService {
    FocusSessionResponse startFocusSession(Long userId, StartFocusSessionRequest request);
    FocusSessionResponse finishFocusSession(Long userId, String id);
    List<FocusSessionResponse> getFocusSessions(Long userId);
    FocusSessionResponse getActiveSession(Long userId);
    FocusSummaryResponse getFocusSummary(Long userId);
}
