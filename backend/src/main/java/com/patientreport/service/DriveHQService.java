package com.patientreport.service;

import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class DriveHQService {

    private static final Logger logger = Logger.getLogger(DriveHQService.class.getName());

    @Value("${drivehq.ftp.host}")
    private String host;

    @Value("${drivehq.ftp.username}")
    private String username;

    @Value("${drivehq.ftp.password}")
    private String password;

    @Value("${drivehq.ftp.base-url}")
    private String baseUrl;

    @Value("${drivehq.ftp.folder}")
    private String folder;

    public UploadResult uploadFile(MultipartFile file, Long patientId) throws IOException {
        FTPClient ftpClient = new FTPClient();
        ftpClient.setConnectTimeout(10000);
        ftpClient.setDataTimeout(30000);
        try {
            logger.info("[DriveHQ] Step 1: Connecting to FTP host: " + host);
            ftpClient.connect(host);
            int reply = ftpClient.getReplyCode();
            logger.info("[DriveHQ] Step 2: Connect reply code: " + reply);
            if (!FTPReply.isPositiveCompletion(reply)) {
                ftpClient.disconnect();
                throw new IOException("[DriveHQ] FTP server refused connection. Reply code: " + reply);
            }

            logger.info("[DriveHQ] Step 3: Logging in as user: " + username);
            boolean loginSuccess = ftpClient.login(username, password);
            if (!loginSuccess) {
                throw new IOException("[DriveHQ] FTP login FAILED for user: " + username + " — reply: " + ftpClient.getReplyString());
            }
            logger.info("[DriveHQ] Step 3: Login SUCCESS");

            ftpClient.setUseEPSVwithIPv4(false);
            ftpClient.setRemoteVerificationEnabled(false);
            ftpClient.enterLocalPassiveMode();
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
            logger.info("[DriveHQ] Step 4: Passive mode + binary type set");

            String patientFolder = folder + "patient_" + patientId + "/";
            logger.info("[DriveHQ] Step 5: Creating folder: " + patientFolder);
            boolean mkdirResult = ftpClient.makeDirectory(patientFolder);
            logger.info("[DriveHQ] Step 5: mkdir result: " + mkdirResult + " — reply: " + ftpClient.getReplyString());

            boolean cwdResult = ftpClient.changeWorkingDirectory(patientFolder);
            logger.info("[DriveHQ] Step 6: cd to " + patientFolder + " — result: " + cwdResult + " — reply: " + ftpClient.getReplyString());
            if (!cwdResult) {
                throw new IOException("[DriveHQ] Cannot change to folder: " + patientFolder + " — reply: " + ftpClient.getReplyString());
            }

            String originalName = file.getOriginalFilename();
            String extension = (originalName != null && originalName.contains("."))
                    ? originalName.substring(originalName.lastIndexOf(".")) : ".pdf";
            String storedName = UUID.randomUUID() + extension;
            logger.info("[DriveHQ] Step 7: Uploading file as: " + storedName + " (original: " + originalName + ", size: " + file.getSize() + " bytes)");

            InputStream inputStream = file.getInputStream();
            boolean uploaded = ftpClient.storeFile(storedName, inputStream);
            inputStream.close();
            logger.info("[DriveHQ] Step 8: storeFile result: " + uploaded + " — reply: " + ftpClient.getReplyString());

            if (!uploaded) {
                throw new IOException("[DriveHQ] File upload FAILED — FTP reply: " + ftpClient.getReplyString());
            }

            String fileUrl = baseUrl + username + patientFolder + storedName;
            String drivehqPath = patientFolder + storedName;
            logger.info("[DriveHQ] Step 9: Upload COMPLETE — url: " + fileUrl);
            return new UploadResult(fileUrl, drivehqPath);
        } catch (IOException e) {
            logger.severe("[DriveHQ] UPLOAD ERROR: " + e.getMessage());
            throw e;
        } finally {
            try {
                if (ftpClient.isConnected()) { ftpClient.logout(); ftpClient.disconnect(); }
            } catch (IOException ex) {
                logger.warning("[DriveHQ] Error during FTP disconnect: " + ex.getMessage());
            }
        }
    }

    public byte[] downloadFile(String remotePath) throws IOException {
        FTPClient ftpClient = new FTPClient();
        try {
            ftpClient.connect(host);
            ftpClient.login(username, password);
            ftpClient.setUseEPSVwithIPv4(false);
            ftpClient.setRemoteVerificationEnabled(false);
            ftpClient.enterLocalPassiveMode();
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            boolean success = ftpClient.retrieveFile(remotePath, outputStream);
            if (!success) {
                throw new IOException("Failed to download file from DriveHQ: " + remotePath);
            }
            return outputStream.toByteArray();
        } finally {
            try { if (ftpClient.isConnected()) { ftpClient.logout(); ftpClient.disconnect(); } }
            catch (IOException ignored) {}
        }
    }

    public static class UploadResult {
        private final String fileUrl;
        private final String drivehqPath;

        public UploadResult(String fileUrl, String drivehqPath) {
            this.fileUrl = fileUrl;
            this.drivehqPath = drivehqPath;
        }

        public String getFileUrl() { return fileUrl; }
        public String getDrivehqPath() { return drivehqPath; }
    }

    public boolean deleteFile(String drivehqPath) {
        FTPClient ftpClient = new FTPClient();
        try {
            ftpClient.connect(host);
            ftpClient.login(username, password);
            ftpClient.setUseEPSVwithIPv4(false);
            ftpClient.setRemoteVerificationEnabled(false);
            ftpClient.enterLocalPassiveMode();
            boolean deleted = ftpClient.deleteFile(drivehqPath);
            logger.info("File deletion: " + deleted);
            return deleted;
        } catch (IOException e) {
            logger.severe("Error deleting file: " + e.getMessage());
            return false;
        } finally {
            try { if (ftpClient.isConnected()) { ftpClient.logout(); ftpClient.disconnect(); } }
            catch (IOException ignored) {}
        }
    }
}
