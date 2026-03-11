package com.patientreport.repository;

import com.patientreport.model.Report;
import com.patientreport.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByPatientOrderByUploadedAtDesc(User patient);
    List<Report> findByDoctorOrderByUploadedAtDesc(User doctor);
    List<Report> findByPatientAndReportTypeOrderByUploadedAtDesc(User patient, String reportType);
    long countByPatient(User patient);
    long countByDoctor(User doctor);
}
