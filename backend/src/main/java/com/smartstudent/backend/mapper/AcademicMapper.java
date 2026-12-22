package com.smartstudent.backend.mapper;

import com.smartstudent.backend.dto.course.CourseDto;
import com.smartstudent.backend.dto.course.CourseOfferingDto;
import com.smartstudent.backend.dto.course.EnrollmentDto;
import com.smartstudent.backend.dto.department.DepartmentDto;
import com.smartstudent.backend.dto.faculty.FacultyDto;
import com.smartstudent.backend.dto.student.StudentDto;
import com.smartstudent.backend.entity.Course;
import com.smartstudent.backend.entity.CourseOffering;
import com.smartstudent.backend.entity.Department;
import com.smartstudent.backend.entity.Enrollment;
import com.smartstudent.backend.entity.Faculty;
import com.smartstudent.backend.entity.Student;
import org.springframework.stereotype.Component;

@Component
public class AcademicMapper {

    public DepartmentDto toDepartmentDto(Department d) {
        return DepartmentDto.builder()
                .id(d.getId())
                .code(d.getCode())
                .name(d.getName())
                .description(d.getDescription())
                .headName(d.getHeadName())
                .active(d.isActive())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }

    public StudentDto toStudentDto(Student s) {
        return StudentDto.builder()
                .id(s.getId())
                .userId(s.getUser().getId())
                .username(s.getUser().getUsername())
                .email(s.getUser().getEmail())
                .fullName(s.getUser().getFullName())
                .phone(s.getUser().getPhone())
                .departmentId(s.getDepartment().getId())
                .departmentCode(s.getDepartment().getCode())
                .departmentName(s.getDepartment().getName())
                .studentCode(s.getStudentCode())
                .academicYear(s.getAcademicYear())
                .semester(s.getSemester())
                .enrollmentDate(s.getEnrollmentDate())
                .guardianName(s.getGuardianName())
                .guardianPhone(s.getGuardianPhone())
                .address(s.getAddress())
                .active(s.isActive())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    public FacultyDto toFacultyDto(Faculty f) {
        return FacultyDto.builder()
                .id(f.getId())
                .userId(f.getUser().getId())
                .username(f.getUser().getUsername())
                .email(f.getUser().getEmail())
                .fullName(f.getUser().getFullName())
                .phone(f.getUser().getPhone())
                .departmentId(f.getDepartment().getId())
                .departmentCode(f.getDepartment().getCode())
                .departmentName(f.getDepartment().getName())
                .facultyCode(f.getFacultyCode())
                .designation(f.getDesignation())
                .specialization(f.getSpecialization())
                .hireDate(f.getHireDate())
                .active(f.isActive())
                .createdAt(f.getCreatedAt())
                .updatedAt(f.getUpdatedAt())
                .build();
    }

    public CourseDto toCourseDto(Course c) {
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

    public CourseOfferingDto toCourseOfferingDto(CourseOffering o) {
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

    public EnrollmentDto toEnrollmentDto(Enrollment e) {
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
