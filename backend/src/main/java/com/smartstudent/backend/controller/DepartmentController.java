package com.smartstudent.backend.controller;

import com.smartstudent.backend.dto.ApiResponse;
import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.department.DepartmentDto;
import com.smartstudent.backend.dto.department.DepartmentRequest;
import com.smartstudent.backend.dto.faculty.FacultyDto;
import com.smartstudent.backend.dto.student.StudentDto;
import com.smartstudent.backend.security.UserPrincipal;
import com.smartstudent.backend.service.DepartmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> create(
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Department created", departmentService.create(request, principal.getId())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    public ResponseEntity<ApiResponse<PagedResponse<DepartmentDto>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Departments retrieved",
                departmentService.list(search, PageRequest.of(page, size, Sort.by(sortBy).ascending()))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY', 'STUDENT')")
    public ResponseEntity<ApiResponse<DepartmentDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Department retrieved", departmentService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DepartmentDto>> update(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Department updated",
                departmentService.update(id, request, principal.getId())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        departmentService.delete(id, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<List<StudentDto>>> listStudents(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Department students retrieved", departmentService.listStudents(id)));
    }

    @GetMapping("/{id}/faculty")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<ApiResponse<List<FacultyDto>>> listFaculty(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Department faculty retrieved", departmentService.listFaculty(id)));
    }
}
