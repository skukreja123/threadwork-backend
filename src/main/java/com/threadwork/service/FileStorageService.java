package com.threadwork.service;
import com.threadwork.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
/** Saves product photos and AI pictures to the uploads folder. The file name is always generated, never taken from the user. */
@Service
public class FileStorageService {
  private static final Map<String, String> TYPES = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
  private final Path dir;
  public FileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) throws IOException {
    this.dir = Path.of(uploadDir).toAbsolutePath().normalize();
    Files.createDirectories(dir);
  }
  public Path dir() { return dir; }
  public String save(MultipartFile file) {
    if (file.isEmpty() || TYPES.get(file.getContentType()) == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Upload a JPG, PNG or WebP image");
    byte[] data;
    try (InputStream in = file.getInputStream()) { data = in.readAllBytes(); }
    catch (IOException e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the upload"); }
    return saveImage(data, MAX_BYTES);
  }

  private static final int MAX_BYTES = 5 * 1024 * 1024;
  private static final Pattern DATA_URL = Pattern.compile("^data:image/(png|jpeg|webp);base64,([A-Za-z0-9+/=\\s]+)$");
  private static final Pattern OWN = Pattern.compile("^/uploads/[0-9a-f-]{36}\\.(jpg|png|webp)$");

  /** The real type of an image, read from its first bytes. The browser's claimed type and the file name don't count. */
  static String typeOf(byte[] b) {
    if (b.length > 8 && (b[0] & 0xff) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "png";
    if (b.length > 3 && (b[0] & 0xff) == 0xFF && (b[1] & 0xff) == 0xD8 && (b[2] & 0xff) == 0xFF) return "jpg";
    if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "webp";
    return null;
  }

  /** Checks image bytes (real type and size) and saves them. */
  public String saveImage(byte[] data, int maxBytes) {
    String ext = typeOf(data);
    if (ext == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Upload a JPG, PNG or WebP image");
    if (data.length > maxBytes) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "This picture is too big. Use one under " + maxBytes / (1024 * 1024) + " MB.");
    return saveBytes(data, ext);
  }

  /**
   * A picture sent with an order: either a file already in uploads, or a data URL from the studio, which is checked
   * and saved as a file so the database keeps a short path instead of megabytes of text.
   */
  public String orderImage(String value, int maxBytes) {
    if (value == null || value.isBlank()) return null;
    String v = value.trim();
    if (OWN.matcher(v).matches() && Files.isRegularFile(dir.resolve(v.substring("/uploads/".length())))) return v;
    var m = DATA_URL.matcher(v);
    if (!m.matches()) throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid picture in the design");
    byte[] data;
    try { data = Base64.getMimeDecoder().decode(m.group(2)); }
    catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid picture in the design"); }
    return saveImage(data, maxBytes);
  }

  /** Saves image bytes made on the server, such as an AI picture. */
  public String saveBytes(byte[] data, String ext) {
    String name = UUID.randomUUID() + "." + ext;
    try { Files.write(dir.resolve(name), data); }
    catch (IOException e) { throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image"); }
    return "/uploads/" + name;
  }
}
