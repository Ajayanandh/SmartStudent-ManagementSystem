package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.student.StudentDto;
import com.smartstudent.backend.dto.student.StudentRequest;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.Department;
import com.smartstudent.backend.entity.Role;
import com.smartstudent.backend.entity.Student;
import com.smartstudent.backend.exception.BadRequestException;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.mapper.AcademicMapper;
import com.smartstudent.backend.repository.AppUserRepository;
import com.smartstudent.backend.repository.DepartmentRepository;
import com.smartstudent.backend.repository.RoleRepository;
import com.smartstudent.backend.repository.StudentRepository;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final AppUserRepository appUserRepository;
    private final DepartmentRepository departmentRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AcademicMapper academicMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public StudentDto create(StudentRequest request, Long actorUserId) {
        String studentCode = request.getStudentCode().trim().toUpperCase();
        if (studentRepository.existsByStudentCodeIgnoreCase(studentCode)) {
            throw new DuplicateResourceException("Student code already exists");
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        AppUser user = resolveOrCreateStudentUser(request);
        if (studentRepository.existsByUserId(user.getId())) {
            throw new DuplicateResourceException("User is already linked to a student profile");
        }

        Student student = Student.builder()
                .user(user)
                .department(department)
                .studentCode(studentCode)
                .academicYear(request.getAcademicYear())
                .semester(request.getSemester() == null ? 1 : request.getSemester())
                .enrollmentDate(request.getEnrollmentDate())
                .guardianName(request.getGuardianName())
                .guardianPhone(request.getGuardianPhone())
                .address(request.getAddress())
                .active(request.getActive() == null || request.getActive())
                .build();

        Student saved = studentRepository.save(student);
        auditLogService.record(actorUserId, "STUDENT_CREATED", "STUDENT",
                String.valueOf(saved.getId()), "Created student " + saved.getStudentCode(), null);
        return academicMapper.toStudentDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<StudentDto> list(Long departmentId, Integer academicYear, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Student> page = studentRepository.search(departmentId, academicYear, cleanSearch, pageable);
        return PagedResponse.from(page, academicMapper::toStudentDto);
    }

    @Transactional(readOnly = true)
    public StudentDto getById(Long id, UserPrincipal principal) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        boolean isPrivileged = principal.getRoleNames().contains("ADMIN") || principal.getRoleNames().contains("FACULTY");
        if (!isPrivileged && !student.getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Students may only view their own profile");
        }
        return academicMapper.toStudentDto(student);
    }

    @Transactional(readOnly = true)
    public StudentDto getMyProfile(UserPrincipal principal) {
        Student student = studentRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for current user"));
        return academicMapper.toStudentDto(student);
    }

    @Transactional
    public StudentDto update(Long id, StudentRequest request, Long actorUserId) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        String studentCode = request.getStudentCode().trim().toUpperCase();
        if (!student.getStudentCode().equalsIgnoreCase(studentCode)
                && studentRepository.existsByStudentCodeIgnoreCase(studentCode)) {
            throw new DuplicateResourceException("Student code already exists");
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        student.setDepartment(department);
        student.setStudentCode(studentCode);
        student.setAcademicYear(request.getAcademicYear());
        if (request.getSemester() != null) {
            student.setSemester(request.getSemester());
        }
        student.setEnrollmentDate(request.getEnrollmentDate());
        student.setGuardianName(request.getGuardianName());
        student.setGuardianPhone(request.getGuardianPhone());
        student.setAddress(request.getAddress());
        if (request.getActive() != null) {
            student.setActive(request.getActive());
        }

        AppUser user = student.getUser();
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim().toLowerCase();
            if (!user.getEmail().equalsIgnoreCase(newEmail) && appUserRepository.existsByEmailIgnoreCase(newEmail)) {
                throw new DuplicateResourceException("Email already exists");
            }
            user.setEmail(newEmail);
        }

        Student saved = studentRepository.save(student);
        auditLogService.record(actorUserId, "STUDENT_UPDATED", "STUDENT",
                String.valueOf(saved.getId()), "Updated student " + saved.getStudentCode(), null);
        return academicMapper.toStudentDto(saved);
    }

    @Transactional
    public void deactivate(Long id, Long actorUserId) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        student.setActive(false);
        student.getUser().setActive(false);
        studentRepository.save(student);
        auditLogService.record(actorUserId, "STUDENT_DEACTIVATED", "STUDENT",
                String.valueOf(id), "Deactivated student " + student.getStudentCode(), null);
    }

    private AppUser resolveOrCreateStudentUser(StudentRequest request) {
        if (request.getUserId() != null) {
            return appUserRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        }
        if (isBlank(request.getUsername()) || isBlank(request.getEmail())
                || isBlank(request.getPassword()) || isBlank(request.getFullName())) {
            throw new BadRequestException("Provide either userId or complete user account fields (username, email, password, fullName)");
        }
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();
        if (appUserRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Username already exists");
        }
        if (appUserRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already exists");
        }

        Role studentRole = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> new ResourceNotFoundException("STUDENT role not found"));

        return appUserRepository.save(AppUser.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(request.getPhone())
                .active(true)
                .roles(Set.of(studentRole))
                .build());
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
