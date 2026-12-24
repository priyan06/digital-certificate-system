package com.college.certsystem.certificate;

import com.college.certsystem.config.AppProperties;
import com.college.certsystem.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class FileStorageService {

    private final Path baseDir;

    public FileStorageService(AppProperties appProperties) {
        this.baseDir = Paths.get(appProperties.getStorage().getBaseDir()).toAbsolutePath().normalize();
    }

    public String saveSignaturePng(String requestNumber, int signatoryOrder, byte[] pngBytes) {
        String safeReq = sanitizeSegment(requestNumber);
        String rel = "signatures/" + safeReq + "/signatory-" + signatoryOrder + "-" + System.currentTimeMillis() + ".png";
        writeBytes(rel, pngBytes);
        return rel;
    }

    public String saveCertificatePdf(String certificateNumber, byte[] pdfBytes) {
        String safeCert = sanitizeSegment(certificateNumber);
        String rel = "certificates/" + safeCert + ".pdf";
        writeBytes(rel, pdfBytes);
        return rel;
    }

    public String saveQrPng(String certificateNumber, byte[] pngBytes) {
        String safeCert = sanitizeSegment(certificateNumber);
        String rel = "qrcodes/" + safeCert + ".png";
        writeBytes(rel, pngBytes);
        return rel;
    }

    public byte[] readBytes(String relativePath) {
        try {
            Path resolved = resolveSafe(relativePath);
            if (!Files.exists(resolved)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Stored file not found");
            }
            return Files.readAllBytes(resolved);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read stored file");
        }
    }

    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public static String sha256Hex(String text) {
        return sha256Hex(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private void writeBytes(String relativePath, byte[] bytes) {
        try {
            Path resolved = resolveSafe(relativePath);
            Files.createDirectories(resolved.getParent());
            Files.write(resolved, bytes);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file securely");
        }
    }

    private Path resolveSafe(String relativePath) {
        Path resolved = baseDir.resolve(relativePath).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid storage path");
        }
        return resolved;
    }

    private String sanitizeSegment(String value) {
        return value.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}
