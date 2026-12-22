package com.smartstudent.backend.controller;

import com.smartstudent.backend.dto.ApiResponse;
import com.smartstudent.backend.dto.assessment.AssessmentDto;
import com.smartstudent.backend.dto.assessment.AssessmentRequest;
import com.smartstudent.backend.security.UserPrincipal;
import com.smartstudent.backend.service.AssessmentMarksService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessments")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentMarksService assessmentMarksService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    public ResponseEntity<ApiResponse<List<AssessmentDto>>> list(
            @RequestParam(required = false) Long courseOfferingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Assessments retrieved",
                assessmentMarksService.listAssessments(courseOfferingId)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<AssessmentDto>> create(
            @Valid @RequestBody AssessmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assessment created",
                        assessmentMarksService.createAssessment(request, principal)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<AssessmentDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody AssessmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Assessment updated",
                assessmentMarksService.updateAssessment(id, request, principal)));
    }
}
