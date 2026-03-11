package com.patientreport.service;

import com.patientreport.dto.ReportDto;
import com.patientreport.model.Report;
import com.patientreport.model.User;
import com.patientreport.repository.ReportRepository;
import com.patientreport.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Logger logger = Logger.getLogger(ReportService.class.getName());

    @Autowired private ReportRepository reportRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DriveHQService driveHQService;

    public ReportDto uploadReport(Long doctorId, Long patientId, String reportName,
                                   String reportType, String description, MultipartFile file) throws IOException {
        logger.info("[ReportService] Starting upload — doctor: " + doctorId + ", patient: " + patientId
                + ", file: " + file.getOriginalFilename() + " (" + file.getSize() + " bytes)");

        logger.info("[ReportService] Looking up doctor id: " + doctorId);
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> {
                    logger.severe("[ReportService] Doctor NOT FOUND with id: " + doctorId);
                    return new RuntimeException("Doctor not found");
                });
        logger.info("[ReportService] Doctor found: " + doctor.getEmail() + " (role: " + doctor.getRole() + ")");

        logger.info("[ReportService] Looking up patient id: " + patientId);
        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> {
                    logger.severe("[ReportService] Patient NOT FOUND with id: " + patientId);
                    return new RuntimeException("Patient not found");
                });
        logger.info("[ReportService] Patient found: " + patient.getEmail() + " (role: " + patient.getRole() + ")");

        logger.info("[ReportService] Uploading file to DriveHQ...");
        DriveHQService.UploadResult uploadResult = driveHQService.uploadFile(file, patientId);
        logger.info("[ReportService] DriveHQ upload done — url: " + uploadResult.getFileUrl());

        Report report = new Report();
        report.setReportName(reportName);
        report.setReportType(reportType);
        report.setFileName(file.getOriginalFilename());
        report.setFileUrl(uploadResult.getFileUrl());
        report.setDrivehqPath(uploadResult.getDrivehqPath());
        report.setFileSize(file.getSize());
        report.setDescription(description);
        report.setPatient(patient);
        report.setDoctor(doctor);

        logger.info("[ReportService] Saving report to database...");
        Report saved = reportRepository.save(report);
        logger.info("[ReportService] Report SAVED — id: " + saved.getId() + ", name: " + reportName + ", patient: " + patientId);
        return toDto(saved);
    }

    public List<ReportDto> getPatientReports(Long patientId) {
        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        return reportRepository.findByPatientOrderByUploadedAtDesc(patient)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    public List<ReportDto> getDoctorReports(Long doctorId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        return reportRepository.findByDoctorOrderByUploadedAtDesc(doctor)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    public ReportDto getReportById(Long reportId) {
        return toDto(reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Report not found")));
    }

    public Report getReportEntity(Long reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Report not found"));
    }

    public byte[] downloadReportFile(Long reportId) throws IOException {
        Report report = getReportEntity(reportId);
        if (report.getDrivehqPath() == null) {
            throw new RuntimeException("No file path stored for this report");
        }
        return driveHQService.downloadFile(report.getDrivehqPath());
    }

    public void deleteReport(Long reportId, Long doctorId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Report not found"));
        if (!report.getDoctor().getId().equals(doctorId)) {
            throw new RuntimeException("Access denied");
        }
        if (report.getDrivehqPath() != null) {
            driveHQService.deleteFile(report.getDrivehqPath());
        }
        reportRepository.delete(report);
    }

    public List<User> searchPatients(String query) {
        return userRepository.findByRole(User.Role.PATIENT)
                .stream()
                .filter(p -> p.getName().toLowerCase().contains(query.toLowerCase())
                          || p.getEmail().toLowerCase().contains(query.toLowerCase()))
                .collect(Collectors.toList());
    }

    private ReportDto toDto(Report r) {
        ReportDto dto = new ReportDto();
        dto.setId(r.getId());
        dto.setReportName(r.getReportName());
        dto.setReportType(r.getReportType());
        dto.setFileName(r.getFileName());
        dto.setFileUrl(r.getFileUrl());
        dto.setFileSize(r.getFileSize());
        dto.setDescription(r.getDescription());
        dto.setPatientId(r.getPatient().getId());
        dto.setPatientName(r.getPatient().getName());
        dto.setDoctorId(r.getDoctor().getId());
        dto.setDoctorName(r.getDoctor().getName());
        dto.setUploadedAt(r.getUploadedAt());
        return dto;
    }
}
