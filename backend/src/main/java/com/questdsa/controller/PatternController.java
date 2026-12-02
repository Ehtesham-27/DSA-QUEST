package com.questdsa.controller;

import com.questdsa.dto.ApiResponse;
import com.questdsa.dto.PatternResponse;
import com.questdsa.service.PatternService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patterns")
public class PatternController {

    private final PatternService patternService;

    public PatternController(PatternService patternService) {
        this.patternService = patternService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PatternResponse>>> getAllPatterns(
            @RequestParam(required = false) String topic) {
        List<PatternResponse> patterns = (topic != null && !topic.isBlank())
                ? patternService.getPatternsByTopic(topic)
                : patternService.getAllPatterns();
        return ResponseEntity.ok(ApiResponse.success("Patterns fetched successfully", patterns));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PatternResponse>> getPatternById(@PathVariable Integer id) {
        PatternResponse pattern = patternService.getPatternById(id);
        return ResponseEntity.ok(ApiResponse.success("Pattern fetched successfully", pattern));
    }
}
