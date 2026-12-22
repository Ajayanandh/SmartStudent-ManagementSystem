package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.faculty.FacultyDto;
import com.smartstudent.backend.dto.faculty.FacultyRequest;
import com.smartstudent.backend.entity.AppUser;
import com.smartstudent.backend.entity.Department;
import com.smartstudent.backend.entity.Faculty;
import com.smartstudent.backend.entity.Role;
import com.smartstudent.backend.exception.BadRequestException;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.mapper.AcademicMapper;
import com.smartstudent.backend.repository.AppUserRepository;
import com.smartstudent.backend.repository.DepartmentRepository;
import com.smartstudent.backend.repository.FacultyRepository;
import com.smartstudent.backend.repository.RoleRepository;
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
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final AppUserRepository appUserRepository;
    private final DepartmentRepository departmentRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AcademicMapper academicMapper;
    private final AuditLogService auditLogService;

    @Transactional
    public FacultyDto create(FacultyRequest request, Long actorUserId) {
        String facultyCode = request.getFacultyCode().trim().toUpperCase();
        if (facultyRepository.existsByFacultyCodeIgnoreCase(facultyCode)) {
            throw new DuplicateResourceException("Faculty code already exists");
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        AppUser user = resolveOrCreateFacultyUser(request);
        if (facultyRepository.existsByUserId(user.getId())) {
            throw new DuplicateResourceException("User is already linked to a faculty profile");
        }

        Faculty faculty = Faculty.builder()
                .user(user)
                .department(department)
                .facultyCode(facultyCode)
                .designation(request.getDesignation().trim())
                .specialization(request.getSpecialization())
                .hireDate(request.getHireDate())
                .active(request.getActive() == null || request.getActive())
                .build();

        Faculty saved = facultyRepository.save(faculty);
        auditLogService.record(actorUserId, "FACULTY_CREATED", "FACULTY",
                String.valueOf(saved.getId()), "Created faculty " + saved.getFacultyCode(), null);
        return academicMapper.toFacultyDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<FacultyDto> list(Long departmentId, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Faculty> page = facultyRepository.search(departmentId, cleanSearch, pageable);
        return PagedResponse.from(page, academicMapper::toFacultyDto);
    }

    @Transactional(readOnly = true)
    public FacultyDto getById(Long id) {
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));
        return academicMapper.toFacultyDto(faculty);
    }

    @Transactional(readOnly = true)
    public FacultyDto getMyProfile(UserPrincipal principal) {
        Faculty faculty = facultyRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found for current user"));
        return academicMapper.toFacultyDto(faculty);
    }

    @Transactional
    public FacultyDto update(Long id, FacultyRequest request, UserPrincipal principal) {
        Faculty faculty = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));

        boolean isAdmin = principal.getRoleNames().contains("ADMIN");
        if (!isAdmin && !faculty.getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Only admins or the faculty member may update this profile");
        }

        if (isAdmin) {
            String facultyCode = request.getFacultyCode().trim().toUpperCase();
            if (!faculty.getFacultyCode().equalsIgnoreCase(facultyCode)
                    && facultyRepository.existsByFacultyCodeIgnoreCase(facultyCode)) {
                throw new DuplicateResourceException("Faculty code already exists");
            }
            Department department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
            faculty.setDepartment(department);
            faculty.setFacultyCode(facultyCode);
            faculty.setDesignation(request.getDesignation().trim());
            faculty.setHireDate(request.getHireDate());
            if (request.getActive() != null) {
                faculty.setActive(request.getActive());
            }
        }

        faculty.setSpecialization(request.getSpecialization());
        AppUser user = faculty.getUser();
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }

        Faculty saved = facultyRepository.save(faculty);
        auditLogService.record(principal.getId(), "FACULTY_UPDATED", "FACULTY",
                String.valueOf(saved.getId()), "Updated faculty " + saved.getFacultyCode(), null);
        return academicMapper.toFacultyDto(saved);
    }

    private AppUser resolveOrCreateFacultyUser(FacultyRequest request) {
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

        Role facultyRole = roleRepository.findByName("FACULTY")
                .orElseThrow(() -> new ResourceNotFoundException("FACULTY role not found"));

        return appUserRepository.save(AppUser.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(request.getPhone())
                .active(true)
                .roles(Set.of(facultyRole))
                .build());
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
