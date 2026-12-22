package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.department.DepartmentDto;
import com.smartstudent.backend.dto.department.DepartmentRequest;
import com.smartstudent.backend.dto.faculty.FacultyDto;
import com.smartstudent.backend.dto.student.StudentDto;
import com.smartstudent.backend.entity.Department;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.mapper.AcademicMapper;
import com.smartstudent.backend.repository.CourseRepository;
import com.smartstudent.backend.repository.DepartmentRepository;
import com.smartstudent.backend.repository.FacultyRepository;
import com.smartstudent.backend.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final CourseRepository courseRepository;
    private final AcademicMapper academicMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public DepartmentDto create(DepartmentRequest request, Long actorUserId) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department code already exists");
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department name already exists");
        }

        Department department = Department.builder()
                .code(code)
                .name(name)
                .description(request.getDescription())
                .headName(request.getHeadName())
                .active(request.getActive() == null || request.getActive())
                .build();

        Department saved = departmentRepository.save(department);
        auditLogService.record(actorUserId, "DEPARTMENT_CREATED", "DEPARTMENT",
                String.valueOf(saved.getId()), "Created department " + saved.getCode(), null);
        return academicMapper.toDepartmentDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DepartmentDto> list(String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Department> page = departmentRepository.search(cleanSearch, pageable);
        return PagedResponse.from(page, academicMapper::toDepartmentDto);
    }

    @Transactional(readOnly = true)
    public DepartmentDto getById(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        return academicMapper.toDepartmentDto(department);
    }

    @Transactional
    public DepartmentDto update(Long id, DepartmentRequest request, Long actorUserId) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (!department.getCode().equalsIgnoreCase(code) && departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department code already exists");
        }
        if (!department.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department name already exists");
        }

        department.setCode(code);
        department.setName(name);
        department.setDescription(request.getDescription());
        department.setHeadName(request.getHeadName());
        if (request.getActive() != null) {
            department.setActive(request.getActive());
        }

        Department saved = departmentRepository.save(department);
        auditLogService.record(actorUserId, "DEPARTMENT_UPDATED", "DEPARTMENT",
                String.valueOf(saved.getId()), "Updated department " + saved.getCode(), null);
        return academicMapper.toDepartmentDto(saved);
    }

    @Transactional
    public void delete(Long id, Long actorUserId) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        if (studentRepository.existsByDepartmentId(id)
                || facultyRepository.existsByDepartmentId(id)
                || courseRepository.existsByDepartmentId(id)) {
            throw new DuplicateResourceException("Cannot delete department with assigned students, faculty, or courses");
        }

        departmentRepository.delete(department);
        auditLogService.record(actorUserId, "DEPARTMENT_DELETED", "DEPARTMENT",
                String.valueOf(id), "Deleted department " + department.getCode(), null);
    }

    @Transactional(readOnly = true)
    public List<StudentDto> listStudents(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException("Department not found");
        }
        return studentRepository.findByDepartmentId(departmentId).stream()
                .map(academicMapper::toStudentDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FacultyDto> listFaculty(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException("Department not found");
        }
        return facultyRepository.findByDepartmentId(departmentId).stream()
                .map(academicMapper::toFacultyDto)
                .toList();
    }
}
