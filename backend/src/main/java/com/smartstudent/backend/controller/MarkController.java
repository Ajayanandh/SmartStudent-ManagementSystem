package com.smartstudent.backend.controller;

import com.smartstudent.backend.dto.ApiResponse;
import com.smartstudent.backend.dto.assessment.MarkDto;
import com.smartstudent.backend.dto.assessment.MarkRequest;
import com.smartstudent.backend.dto.assessment.StudentPerformanceDto;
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
@RequestMapping("/api/marks")
@RequiredArgsConstructor
public class MarkController {

    private final AssessmentMarksService assessmentMarksService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    public ResponseEntity<ApiResponse<List<MarkDto>>> list(
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long assessmentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Marks retrieved",
                assessmentMarksService.listMarks(studentId, assessmentId, principal)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<MarkDto>> enterMark(
            @Valid @RequestBody MarkRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Mark recorded", assessmentMarksService.enterMark(request, principal)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<MarkDto>> updateMark(
            @PathVariable Long id,
            @Valid @RequestBody MarkRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Mark updated",
                assessmentMarksService.updateMark(id, request, principal)));
    }

    @GetMapping("/student/{studentId}/performance")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    public ResponseEntity<ApiResponse<StudentPerformanceDto>> performance(
            @PathVariable Long studentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Academic performance retrieved",
                assessmentMarksService.getStudentPerformance(studentId, principal)));
    }
}
