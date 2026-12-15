package coursework.petcareapi.util;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Shared validation and file-system persistence helper for uploaded PNG/JPEG images. */
public final class PhotoStorage {
    private static final long MAX_BYTES = 5_000_000L;

    private PhotoStorage() {}

    public static byte[] readValidatedBytes(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Photo must be 1 byte to 5 MB.");
        }
        return file.getBytes();
    }

    public static String detectExtension(byte[] bytes) {
        if (bytes.length >= 8 && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
            return ".png";
        }
        if (bytes.length >= 3 && bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xD8 && bytes[2] == (byte) 0xFF) {
            return ".jpg";
        }
        throw new IllegalArgumentException("Only PNG and JPEG photos are accepted.");
    }

    public static void save(Path directory, String baseName, byte[] bytes) throws IOException {
        String extension = detectExtension(bytes);
        Files.createDirectories(directory);
        Files.write(directory.resolve(baseName + extension), bytes);
        String otherExtension = ".png".equals(extension) ? ".jpg" : ".png";
        Files.deleteIfExists(directory.resolve(baseName + otherExtension));
    }

    public static void delete(Path directory, String baseName) throws IOException {
        Files.deleteIfExists(directory.resolve(baseName + ".png"));
        Files.deleteIfExists(directory.resolve(baseName + ".jpg"));
    }

    public static ResponseEntity<Resource> serve(Path directory, String baseName) {
        Path png = directory.resolve(baseName + ".png");
        Path jpg = directory.resolve(baseName + ".jpg");
        Path target = Files.exists(png) ? png : jpg;
        if (!Files.exists(target)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo file missing.");
        }
        return ResponseEntity.ok()
                .contentType(target.equals(png) ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(5, TimeUnit.MINUTES).cachePrivate())
                .body(new FileSystemResource(target));
    }
}
