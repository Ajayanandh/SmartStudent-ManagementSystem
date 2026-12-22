package com.smartstudent.backend.service;

import com.smartstudent.backend.dto.assessment.*;
import com.smartstudent.backend.entity.*;
import com.smartstudent.backend.exception.BadRequestException;
import com.smartstudent.backend.exception.DuplicateResourceException;
import com.smartstudent.backend.exception.ForbiddenException;
import com.smartstudent.backend.exception.ResourceNotFoundException;
import com.smartstudent.backend.repository.*;
import com.smartstudent.backend.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssessmentMarksService {

    private final AssessmentRepository assessmentRepository;
    private final MarkRepository markRepository;
    private final CourseOfferingRepository offeringRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public AssessmentDto createAssessment(AssessmentRequest request, UserPrincipal principal) {
        CourseOffering offering = offeringRepository.findById(request.getCourseOfferingId())
                .orElseThrow(() -> new ResourceNotFoundException("Course offering not found"));
        enforceOfferingWriteAccess(offering, principal);

        Assessment assessment = Assessment.builder()
                .courseOffering(offering)
                .title(request.getTitle().trim())
                .assessmentType(request.getAssessmentType())
                .maxMarks(request.getMaxMarks())
                .weightage(request.getWeightage() == null ? new BigDecimal("100.00") : request.getWeightage())
                .assessmentDate(request.getAssessmentDate())
                .published(Boolean.TRUE.equals(request.getPublished()))
                .build();

        Assessment saved = assessmentRepository.save(assessment);
        auditLogService.record(principal.getId(), "ASSESSMENT_CREATED", "ASSESSMENT",
                String.valueOf(saved.getId()), "Created assessment " + saved.getTitle(), null);
        return toAssessmentDto(saved);
    }

    @Transactional
    public AssessmentDto updateAssessment(Long id, AssessmentRequest request, UserPrincipal principal) {
        Assessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
        enforceOfferingWriteAccess(assessment.getCourseOffering(), principal);

        assessment.setTitle(request.getTitle().trim());
        assessment.setAssessmentType(request.getAssessmentType());
        assessment.setMaxMarks(request.getMaxMarks());
        if (request.getWeightage() != null) {
            assessment.setWeightage(request.getWeightage());
        }
        assessment.setAssessmentDate(request.getAssessmentDate());
        if (request.getPublished() != null) {
            assessment.setPublished(request.getPublished());
        }

        return toAssessmentDto(assessmentRepository.save(assessment));
    }

    @Transactional(readOnly = true)
    public List<AssessmentDto> listAssessments(Long courseOfferingId) {
        List<Assessment> items = courseOfferingId == null
                ? assessmentRepository.findAll()
                : assessmentRepository.findByCourseOfferingId(courseOfferingId);
        return items.stream().map(this::toAssessmentDto).toList();
    }

    @Transactional
    public MarkDto enterMark(MarkRequest request, UserPrincipal principal) {
        Assessment assessment = assessmentRepository.findById(request.getAssessmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));
        enforceOfferingWriteAccess(assessment.getCourseOffering(), principal);

        if (assessment.isPublished() && !principal.getRoleNames().contains("ADMIN")) {
            throw new ForbiddenException("Published results cannot be modified by faculty");
        }

        if (request.getMarksObtained().compareTo(assessment.getMaxMarks()) > 0) {
            throw new BadRequestException("Marks obtained cannot exceed maximum assessment marks (" + assessment.getMaxMarks() + ")");
        }

        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (markRepository.existsByAssessmentIdAndStudentId(assessment.getId(), student.getId())) {
            throw new DuplicateResourceException("Marks already entered for this student and assessment");
        }

        Faculty grader = facultyRepository.findByUserId(principal.getId()).orElse(null);

        Mark mark = Mark.builder()
                .assessment(assessment)
                .student(student)
                .marksObtained(request.getMarksObtained())
                .remarks(request.getRemarks())
                .gradedByFaculty(grader)
                .build();

        Mark saved = markRepository.save(mark);
        auditLogService.record(principal.getId(), "MARK_ENTERED", "MARK",
                String.valueOf(saved.getId()), "Entered marks for student " + student.getStudentCode(), null);
        return toMarkDto(saved);
    }

    @Transactional
    public MarkDto updateMark(Long id, MarkRequest request, UserPrincipal principal) {
        Mark mark = markRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mark record not found"));
        Assessment assessment = mark.getAssessment();
        enforceOfferingWriteAccess(assessment.getCourseOffering(), principal);

        if (assessment.isPublished() && !principal.getRoleNames().contains("ADMIN")) {
            throw new ForbiddenException("Published results cannot be modified by faculty");
        }
        if (request.getMarksObtained().compareTo(assessment.getMaxMarks()) > 0) {
            throw new BadRequestException("Marks obtained cannot exceed maximum assessment marks (" + assessment.getMaxMarks() + ")");
        }

        mark.setMarksObtained(request.getMarksObtained());
        mark.setRemarks(request.getRemarks());
        return toMarkDto(markRepository.save(mark));
    }

    @Transactional(readOnly = true)
    public List<MarkDto> listMarks(Long studentId, Long assessmentId, UserPrincipal principal) {
        boolean isStudent = principal.getRoleNames().contains("STUDENT")
                && !principal.getRoleNames().contains("ADMIN")
                && !principal.getRoleNames().contains("FACULTY");

        if (isStudent) {
            Student self = studentRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
            if (studentId != null && !studentId.equals(self.getId())) {
                throw new ForbiddenException("Students may only view their own marks");
            }
            return markRepository.filterMarks(self.getId(), assessmentId, true).stream()
                    .map(this::toMarkDto)
                    .toList();
        }

        return markRepository.filterMarks(studentId, assessmentId, false).stream()
                .map(this::toMarkDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentPerformanceDto getStudentPerformance(Long studentId, UserPrincipal principal) {
        List<MarkDto> marks = listMarks(studentId, null, principal);
        BigDecimal totalObtained = marks.stream().map(MarkDto::getMarksObtained).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalMax = marks.stream().map(MarkDto::getMaxMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
        double pct = totalMax.compareTo(BigDecimal.ZERO) == 0
                ? 0.0
                : totalObtained.multiply(new BigDecimal("100"))
                .divide(totalMax, 2, RoundingMode.HALF_UP)
                .doubleValue();

        return StudentPerformanceDto.builder()
                .studentId(studentId)
                .totalAssessments(marks.size())
                .totalMarksObtained(totalObtained)
                .totalMaxMarks(totalMax)
                .overallPercentage(pct)
                .marks(marks)
                .build();
    }

    private void enforceOfferingWriteAccess(CourseOffering offering, UserPrincipal principal) {
        if (principal.getRoleNames().contains("ADMIN")) {
            return;
        }
        Faculty faculty = facultyRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Faculty profile not found"));
        if (!offering.getFaculty().getId().equals(faculty.getId())) {
            throw new ForbiddenException("Faculty can only manage assessments for assigned course offerings");
        }
    }

    private AssessmentDto toAssessmentDto(Assessment a) {
        return AssessmentDto.builder()
                .id(a.getId())
                .courseOfferingId(a.getCourseOffering().getId())
                .courseCode(a.getCourseOffering().getCourse().getCourseCode())
                .courseTitle(a.getCourseOffering().getCourse().getTitle())
                .title(a.getTitle())
                .assessmentType(a.getAssessmentType())
                .maxMarks(a.getMaxMarks())
                .weightage(a.getWeightage())
                .assessmentDate(a.getAssessmentDate())
                .published(a.isPublished())
                .build();
    }

    private MarkDto toMarkDto(Mark m) {
        BigDecimal max = m.getAssessment().getMaxMarks();
        double pct = max.compareTo(BigDecimal.ZERO) == 0
                ? 0.0
                : m.getMarksObtained().multiply(new BigDecimal("100"))
                .divide(max, 2, RoundingMode.HALF_UP)
                .doubleValue();

        return MarkDto.builder()
                .id(m.getId())
                .assessmentId(m.getAssessment().getId())
                .assessmentTitle(m.getAssessment().getTitle())
                .courseCode(m.getAssessment().getCourseOffering().getCourse().getCourseCode())
                .courseTitle(m.getAssessment().getCourseOffering().getCourse().getTitle())
                .studentId(m.getStudent().getId())
                .studentCode(m.getStudent().getStudentCode())
                .studentName(m.getStudent().getUser().getFullName())
                .marksObtained(m.getMarksObtained())
                .maxMarks(max)
                .percentage(pct)
                .published(m.getAssessment().isPublished())
                .remarks(m.getRemarks())
                .build();
    }
}
