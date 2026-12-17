package kr.thkim.technote.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final long MAX_FILE_BYTES = 10L * 1024 * 1024; // 10MB
    private static final int MAX_IMAGE_DIMENSION = 6000;
    private static final long MAX_IMAGE_PIXELS = 36_000_000L;
    private static final int MAX_ORIGINAL_FILENAME_LENGTH = 200;

    @Value("${file.upload-dir}")
    private String uploadDir;

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("이미지 파일 크기는 최대 10MB까지 업로드할 수 있습니다.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new IllegalArgumentException("이미지 파일만 업로드할 수 있습니다.");
        }

        String extension = extractExtension(file.getOriginalFilename()).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("지원하지 않는 이미지 형식입니다. (JPG, PNG, GIF, WEBP만 가능)");
        }

        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0 || bytes.length > MAX_FILE_BYTES) {
                throw new IllegalArgumentException("이미지 파일 크기를 확인해주세요. (최대 10MB)");
            }

            validateImageContent(bytes, extension);

            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String storedFilename = UUID.randomUUID() + "." + extension;
            Path targetLocation = uploadPath.resolve(storedFilename).normalize();
            if (!targetLocation.startsWith(uploadPath)) {
                throw new IllegalArgumentException("잘못된 파일 저장 경로입니다.");
            }
            Files.write(targetLocation, bytes);

            return "/uploads/" + storedFilename;
        } catch (IOException e) {
            throw new RuntimeException("이미지 파일 저장 중 오류가 발생했습니다.", e);
        }
    }

    public String sanitizeOriginalFilename(String originalFilename, String storedImageUrl) {
        String ext = extractExtension(storedImageUrl).toLowerCase();
        String fallback = ext.isEmpty() ? "image" : "image." + ext;
        if (originalFilename == null || originalFilename.isBlank()) {
            return fallback;
        }

        String normalized = originalFilename.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        baseName = baseName.replaceAll("[\\p{Cntrl}]", "").trim();

        if (baseName.isEmpty()) {
            return fallback;
        }
        if (baseName.length() > MAX_ORIGINAL_FILENAME_LENGTH) {
            if (!ext.isEmpty() && baseName.toLowerCase().endsWith("." + ext)) {
                int maxStem = Math.max(1, MAX_ORIGINAL_FILENAME_LENGTH - ext.length() - 1);
                return baseName.substring(0, maxStem) + "." + ext;
            }
            return baseName.substring(0, MAX_ORIGINAL_FILENAME_LENGTH);
        }
        return baseName;
    }

    public void deleteImageAfterCommit(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteImage(imageUrl);
                }
            });
        } else {
            deleteImage(imageUrl);
        }
    }

    public void deleteImageOnRollback(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                        deleteImage(imageUrl);
                    }
                }
            });
        }
    }

    public void deleteImage(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return;
        }
        try {
            String filename = imageUrl.substring("/uploads/".length());
            if (filename.isBlank() || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
                return;
            }
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path filePath = uploadPath.resolve(filename).normalize();
            if (filePath.startsWith(uploadPath)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
        }
    }

    private void validateImageContent(byte[] bytes, String extension) throws IOException {
        if ("webp".equals(extension)) {
            validateWebp(bytes);
            return;
        }

        if (("jpg".equals(extension) || "jpeg".equals(extension)) && !isJpegMagic(bytes)) {
            throw new IllegalArgumentException("JPEG 파일 시그니처가 올바르지 않습니다.");
        }
        if ("png".equals(extension) && !isPngMagic(bytes)) {
            throw new IllegalArgumentException("PNG 파일 시그니처가 올바르지 않습니다.");
        }
        if ("gif".equals(extension) && !isGifMagic(bytes)) {
            throw new IllegalArgumentException("GIF 파일 시그니처가 올바르지 않습니다.");
        }

        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (iis == null) {
                throw new IllegalArgumentException("유효한 이미지 파일이 아닙니다.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("유효한 이미지 파일이 아닙니다.");
            }
            ImageReader reader = readers.next();
            try {
                String detectedFormat = reader.getFormatName() == null ? "" : reader.getFormatName().toLowerCase();
                if (!matchesFormat(detectedFormat, extension)) {
                    throw new IllegalArgumentException("파일 확장자와 실제 이미지 형식이 일치하지 않습니다.");
                }
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                validateDimensions(width, height);

                BufferedImage decoded = reader.read(0);
                if (decoded == null) {
                    throw new IllegalArgumentException("유효한 이미지 파일이 아닙니다.");
                }
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalArgumentException("손상되었거나 지원하지 않는 이미지 파일입니다.");
            } finally {
                reader.dispose();
            }
        }
    }

    private void validateWebp(byte[] bytes) {
        if (bytes.length < 30
                || bytes[0] != 'R' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != 'F'
                || bytes[8] != 'W' || bytes[9] != 'E' || bytes[10] != 'B' || bytes[11] != 'P') {
            throw new IllegalArgumentException("유효한 WEBP 이미지 파일이 아닙니다.");
        }

        String chunk = new String(bytes, 12, 4);
        int width;
        int height;

        if ("VP8X".equals(chunk)) {
            width = 1 + ((bytes[24] & 0xFF) | ((bytes[25] & 0xFF) << 8) | ((bytes[26] & 0xFF) << 16));
            height = 1 + ((bytes[27] & 0xFF) | ((bytes[28] & 0xFF) << 8) | ((bytes[29] & 0xFF) << 16));
        } else if ("VP8L".equals(chunk)) {
            if ((bytes[20] & 0xFF) != 0x2F) {
                throw new IllegalArgumentException("유효한 WEBP(VP8L) 이미지 파일이 아닙니다.");
            }
            int bits = (bytes[21] & 0xFF)
                    | ((bytes[22] & 0xFF) << 8)
                    | ((bytes[23] & 0xFF) << 16)
                    | ((bytes[24] & 0xFF) << 24);
            width = (bits & 0x3FFF) + 1;
            height = ((bits >>> 14) & 0x3FFF) + 1;
        } else if ("VP8 ".equals(chunk)) {
            if ((bytes[23] & 0xFF) != 0x9D || (bytes[24] & 0xFF) != 0x01 || (bytes[25] & 0xFF) != 0x2A) {
                throw new IllegalArgumentException("유효한 WEBP(VP8) 이미지 파일이 아닙니다.");
            }
            width = ((bytes[26] & 0xFF) | ((bytes[27] & 0xFF) << 8)) & 0x3FFF;
            height = ((bytes[28] & 0xFF) | ((bytes[29] & 0xFF) << 8)) & 0x3FFF;
        } else {
            throw new IllegalArgumentException("지원하지 않는 WEBP 형식입니다.");
        }

        validateDimensions(width, height);
    }

    private void validateDimensions(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("유효한 이미지 해상도가 아닙니다.");
        }
        if (width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION
                || (long) width * height > MAX_IMAGE_PIXELS) {
            throw new IllegalArgumentException("이미지 해상도가 너무 큽니다. (최대 " + MAX_IMAGE_DIMENSION + "px)");
        }
    }

    private boolean matchesFormat(String detectedFormat, String extension) {
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return "jpeg".equals(detectedFormat) || "jpg".equals(detectedFormat);
        }
        return detectedFormat.equals(extension);
    }

    private boolean isJpegMagic(byte[] b) {
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPngMagic(byte[] b) {
        return b.length >= 8
                && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private boolean isGifMagic(byte[] b) {
        return b.length >= 6
                && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a';
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
