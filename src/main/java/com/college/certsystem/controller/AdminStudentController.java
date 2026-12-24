package com.college.certsystem.controller;

import com.college.certsystem.dto.Dtos;
import com.college.certsystem.security.SecurityUtils;
import com.college.certsystem.service.CertificateRequestService;
import com.college.certsystem.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/students")
public class AdminStudentController {

    private final StudentService studentService;
    private final CertificateRequestService requestService;

    public AdminStudentController(StudentService studentService, CertificateRequestService requestService) {
        this.studentService = studentService;
        this.requestService = requestService;
    }

    @GetMapping
    public Page<Dtos.StudentResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        String safeSort = switch (sortBy) {
            case "fullName", "registrationNumber", "department", "course", "createdAt" -> sortBy;
            default -> "createdAt";
        };
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(safeSort).ascending() : Sort.by(safeSort).descending();
        return studentService.searchStudents(search, department, active, PageRequest.of(page, Math.min(size, 100), sort));
    }

    @GetMapping("/{id}")
    public Dtos.StudentResponse get(@PathVariable Long id) {
        return studentService.getStudent(id);
    }

    @PostMapping
    public ResponseEntity<Dtos.StudentResponse> create(@Valid @RequestBody Dtos.CreateStudentRequest req,
                                                       HttpServletRequest http) {
        String adminEmail = SecurityUtils.getCurrentUser().getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.createStudent(req, adminEmail, http.getRemoteAddr()));
    }

    @PutMapping("/{id}")
    public Dtos.StudentResponse update(@PathVariable Long id,
                                       @Valid @RequestBody Dtos.UpdateStudentRequest req,
                                       HttpServletRequest http) {
        String adminEmail = SecurityUtils.getCurrentUser().getEmail();
        return studentService.updateStudentByAdmin(id, req, adminEmail, http.getRemoteAddr());
    }

    @PatchMapping("/{id}/activate")
    public Dtos.StudentResponse activate(@PathVariable Long id, HttpServletRequest http) {
        return studentService.setStudentActive(id, true, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @PatchMapping("/{id}/deactivate")
    public Dtos.StudentResponse deactivate(@PathVariable Long id, HttpServletRequest http) {
        return studentService.setStudentActive(id, false, SecurityUtils.getCurrentUser().getEmail(), http.getRemoteAddr());
    }

    @GetMapping("/{id}/requests")
    public List<Dtos.CertificateRequestSummaryDto> requestHistory(@PathVariable Long id) {
        return requestService.getStudentRequests(id);
    }
}
