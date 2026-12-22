package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.PagedResponse;
import com.smartstudent.backend.dto.course.*;
import com.smartstudent.backend.entity.*;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.repository.*;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final CourseOfferingRepository offeringRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final DepartmentRepository departmentRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public CourseDto createCourse(CourseRequest request, Long actorUserId) {
        String code = request.getCourseCode().trim().toUpperCase();
        if (courseRepository.existsByCourseCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Course code already exists");
        }
        Department dept = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        Course course = Course.builder()
                .department(dept)
                .courseCode(code)
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .credits(request.getCredits())
                .semester(request.getSemester() == null ? 1 : request.getSemester())
                .active(request.getActive() == null || request.getActive())
                .build();

        Course saved = courseRepository.save(course);
        auditLogService.record(actorUserId, "COURSE_CREATED", "COURSE", String.valueOf(saved.getId()),
                "Created course " + saved.getCourseCode(), null);
        return toCourseDto(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CourseDto> listCourses(Long departmentId, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<Course> page = courseRepository.search(departmentId, cleanSearch, pageable);
        return PagedResponse.from(page, this::toCourseDto);
    }

    @Transactional(readOnly = true)
    public CourseDto getCourse(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        return toCourseDto(course);
    }

    @Transactional
    public CourseDto updateCourse(Long id, CourseRequest request, Long actorUserId) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));

        String code = request.getCourseCode().trim().toUpperCase();
        if (!course.getCourseCode().equalsIgnoreCase(code) && courseRepository.existsByCourseCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Course code already exists");
        }
        Department dept = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        course.setDepartment(dept);
        course.setCourseCode(code);
        course.setTitle(request.getTitle().trim());
        course.setDescription(request.getDescription());
        course.setCredits(request.getCredits());
        if (request.getSemester() != null) {
            course.setSemester(request.getSemester());
        }
        if (request.getActive() != null) {
            course.setActive(request.getActive());
        }

        Course saved = courseRepository.save(course);
        auditLogService.record(actorUserId, "COURSE_UPDATED", "COURSE", String.valueOf(saved.getId()),
                "Updated course " + saved.getCourseCode(), null);
        return toCourseDto(saved);
    }

    @Transactional
    public CourseOfferingDto createOffering(CourseOfferingRequest request, Long actorUserId) {
        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        Faculty faculty = facultyRepository.findById(request.getFacultyId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));

        String term = request.getAcademicTerm().trim();
        String section = (request.getSection() == null || request.getSection().isBlank())
                ? "A"
                : request.getSection().trim().toUpperCase();

        if (offeringRepository.existsByCourseIdAndAcademicTermIgnoreCaseAndSectionIgnoreCase(course.getId(), term, section)) {
            throw new DuplicateResourceException("Course offering already exists for this term and section");
        }

        CourseOffering offering = CourseOffering.builder()
                .course(course)
                .faculty(faculty)
                .academicTerm(term)
                .section(section)
                .maxCapacity(request.getMaxCapacity() == null ? 60 : request.getMaxCapacity())
                .active(true)
                .build();

        CourseOffering saved = offeringRepository.save(offering);
        auditLogService.record(actorUserId, "OFFERING_CREATED", "COURSE_OFFERING", String.valueOf(saved.getId()),
                "Assigned faculty " + faculty.getFacultyCode() + " to " + course.getCourseCode(), null);
        return toOfferingDto(saved);
    }

    @Transactional(readOnly = true)
    public List<CourseOfferingDto> listOfferings(UserPrincipal principal) {
        if (principal.getRoleNames().contains("FACULTY") && !principal.getRoleNames().contains("ADMIN")) {
            Faculty faculty = facultyRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found"));
            return offeringRepository.findByFacultyId(faculty.getId()).stream().map(this::toOfferingDto).toList();
        }
        return offeringRepository.findAll().stream().map(this::toOfferingDto).toList();
    }

    @Transactional
    public EnrollmentDto enrollStudent(EnrollmentRequest request, Long actorUserId) {
        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        CourseOffering offering = offeringRepository.findById(request.getCourseOfferingId())
                .orElseThrow(() -> new ResourceNotFoundException("Course offering not found"));

        if (enrollmentRepository.existsByStudentIdAndCourseOfferingId(student.getId(), offering.getId())) {
            throw new DuplicateResourceException("Student is already enrolled in this course offering");
        }

        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .courseOffering(offering)
                .status(EnrollmentStatus.ACTIVE)
                .build();

        Enrollment saved = enrollmentRepository.save(enrollment);
        auditLogService.record(actorUserId, "STUDENT_ENROLLED", "ENROLLMENT", String.valueOf(saved.getId()),
                "Enrolled " + student.getStudentCode() + " in " + offering.getCourse().getCourseCode(), null);
        return toEnrollmentDto(saved);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDto> listEnrollmentsForStudent(Long studentId, UserPrincipal principal) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        boolean isPrivileged = principal.getRoleNames().contains("ADMIN") || principal.getRoleNames().contains("FACULTY");
        if (!isPrivileged && !student.getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Students may only view their own enrollments");
        }
        return enrollmentRepository.findByStudentId(studentId).stream().map(this::toEnrollmentDto).toList();
    }

    private CourseDto toCourseDto(Course c) {
        return CourseDto.builder()
                .id(c.getId())
                .departmentId(c.getDepartment().getId())
                .departmentCode(c.getDepartment().getCode())
                .departmentName(c.getDepartment().getName())
                .courseCode(c.getCourseCode())
                .title(c.getTitle())
                .description(c.getDescription())
                .credits(c.getCredits())
                .semester(c.getSemester())
                .active(c.isActive())
                .build();
    }

    private CourseOfferingDto toOfferingDto(CourseOffering o) {
        return CourseOfferingDto.builder()
                .id(o.getId())
                .courseId(o.getCourse().getId())
                .courseCode(o.getCourse().getCourseCode())
                .courseTitle(o.getCourse().getTitle())
                .facultyId(o.getFaculty().getId())
                .facultyCode(o.getFaculty().getFacultyCode())
                .facultyName(o.getFaculty().getUser().getFullName())
                .academicTerm(o.getAcademicTerm())
                .section(o.getSection())
                .maxCapacity(o.getMaxCapacity())
                .active(o.isActive())
                .build();
    }

    private EnrollmentDto toEnrollmentDto(Enrollment e) {
        return EnrollmentDto.builder()
                .id(e.getId())
                .studentId(e.getStudent().getId())
                .studentCode(e.getStudent().getStudentCode())
                .studentName(e.getStudent().getUser().getFullName())
                .courseOfferingId(e.getCourseOffering().getId())
                .courseCode(e.getCourseOffering().getCourse().getCourseCode())
                .courseTitle(e.getCourseOffering().getCourse().getTitle())
                .academicTerm(e.getCourseOffering().getAcademicTerm())
                .section(e.getCourseOffering().getSection())
                .status(e.getStatus())
                .enrolledAt(e.getEnrolledAt())
                .build();
    }
}
