package com.patientreport.controller;

import com.patientreport.dto.ApiResponse;
import com.patientreport.dto.ReportDto;
import com.patientreport.model.Report;
import com.patientreport.model.User;
import com.patientreport.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/doctor")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorController {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(DoctorController.class.getName());

    @Autowired private ReportService reportService;

    @PostMapping("/upload-report")
    public ResponseEntity<ApiResponse<ReportDto>> uploadReport(
            @RequestParam Long doctorId,
            @RequestParam Long patientId,
            @RequestParam String reportName,
            @RequestParam String reportType,
            @RequestParam(required = false) String description,
            @RequestParam("file") MultipartFile file) throws IOException {
        logger.info("[DoctorController] Upload request received — doctorId: " + doctorId
                + ", patientId: " + patientId + ", reportName: " + reportName
                + ", reportType: " + reportType + ", fileName: " + file.getOriginalFilename()
                + ", fileSize: " + file.getSize() + " bytes");
        try {
            ReportDto report = reportService.uploadReport(doctorId, patientId, reportName, reportType, description, file);
            logger.info("[DoctorController] Upload SUCCESS — reportId: " + report.getId());
            return ResponseEntity.ok(ApiResponse.success("Report uploaded successfully", report));
        } catch (Exception e) {
            logger.severe("[DoctorController] Upload FAILED: " + e.getClass().getSimpleName() + " — " + e.getMessage());
            throw e;
        }
    }

    @GetMapping("/{doctorId}/reports")
    public ResponseEntity<ApiResponse<List<ReportDto>>> getDoctorReports(@PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.success("Reports fetched", reportService.getDoctorReports(doctorId)));
    }

    @GetMapping("/patients/search")
    public ResponseEntity<ApiResponse<List<User>>> searchPatients(@RequestParam String query) {
        return ResponseEntity.ok(ApiResponse.success("Patients found", reportService.searchPatients(query)));
    }

    @DeleteMapping("/reports/{reportId}")
    public ResponseEntity<ApiResponse<Void>> deleteReport(
            @PathVariable Long reportId,
            @RequestParam Long doctorId) {
        reportService.deleteReport(reportId, doctorId);
        return ResponseEntity.ok(ApiResponse.success("Report deleted", null));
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
