package com.patientreport.controller;

import com.patientreport.dto.ApiResponse;
import com.patientreport.dto.ReportDto;
import com.patientreport.model.Report;
import com.patientreport.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/patient")
@PreAuthorize("hasRole('PATIENT')")
public class PatientController {

    @Autowired private ReportService reportService;

    @GetMapping("/{patientId}/reports")
    public ResponseEntity<ApiResponse<List<ReportDto>>> getMyReports(@PathVariable Long patientId) {
        return ResponseEntity.ok(ApiResponse.success("Reports fetched", reportService.getPatientReports(patientId)));
    }

    @GetMapping("/reports/{reportId}")
    public ResponseEntity<ApiResponse<ReportDto>> getReport(@PathVariable Long reportId) {
        return ResponseEntity.ok(ApiResponse.success("Report fetched", reportService.getReportById(reportId)));
    }

    @GetMapping("/reports/{reportId}/download")
    public ResponseEntity<byte[]> downloadReport(@PathVariable Long reportId) throws IOException {
        Report report = reportService.getReportEntity(reportId);
        byte[] fileData = reportService.downloadReportFile(reportId);
        String contentType = guessContentType(report.getFileName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + report.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(fileData);
    }

    private String guessContentType(String fileName) {
        if (fileName == null) return "application/octet-stream";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        return "application/octet-stream";
    }
}
