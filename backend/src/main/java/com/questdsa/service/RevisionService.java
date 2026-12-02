package com.questdsa.service;

import com.questdsa.dto.CreateRevisionRequest;
import com.questdsa.dto.RevisionResponse;
import com.questdsa.dto.UpdateRevisionRequest;
import com.questdsa.entity.RevisionStatus;

import java.time.LocalDate;
import java.util.List;

public interface RevisionService {
    List<RevisionResponse> getRevisions(Long userId, RevisionStatus status, LocalDate scheduledDate);
    List<RevisionResponse> getTodayRevisions(Long userId);
    List<RevisionResponse> getUpcomingRevisions(Long userId);
    RevisionResponse getRevisionById(Long userId, String id);
    RevisionResponse createRevision(Long userId, CreateRevisionRequest request);
    RevisionResponse updateRevision(Long userId, String id, UpdateRevisionRequest request);
    RevisionResponse completeRevision(Long userId, String id);
    void deleteRevision(Long userId, String id);
}
