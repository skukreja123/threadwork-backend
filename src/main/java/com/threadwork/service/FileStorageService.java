package com.threadwork.service;
import com.threadwork.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
/**
 * Saves product photos, order pictures and AI pictures. The file name is always generated, never taken from the user,
 * and every picture is known by its path, /uploads/<uuid>.<ext>, wherever it is kept:
 * - in Supabase Storage when SUPABASE_URL and SUPABASE_SERVICE_KEY are set (hosting such as Render, whose own disk
 *   is wiped on every redeploy and restart);
 * - otherwise in the uploads folder on this computer.
 */
@Service
public class FileStorageService {
  private static final Map<String, String> TYPES = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
  private static final Map<String, String> MIME = Map.of("jpg", "image/jpeg", "png", "image/png", "webp", "image/webp");
  private final Path dir;
  private final String supabaseUrl, supabaseKey, bucket;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  /** Pictures in a folder on this computer only (used by tests). */
  public FileStorageService(String uploadDir) throws IOException { this(uploadDir, "", "", "uploads"); }
  @org.springframework.beans.factory.annotation.Autowired
  public FileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir,
                            @Value("${app.supabase-url:}") String supabaseUrl,
                            @Value("${app.supabase-service-key:}") String supabaseKey,
                            @Value("${app.supabase-bucket:uploads}") String bucket) throws IOException {
    this.dir = Path.of(uploadDir).toAbsolutePath().normalize();
    this.supabaseUrl = supabaseUrl.trim().replaceAll("/+$", "");
    this.supabaseKey = supabaseKey.trim();
    this.bucket = bucket.trim();
    if (!remote()) Files.createDirectories(dir);
  }
  /** True when pictures are kept in Supabase Storage. */
  public boolean remote() { return !supabaseUrl.isEmpty() && !supabaseKey.isEmpty(); }
  public Path dir() { return dir; }
  private String objectUrl(String name) { return supabaseUrl + "/storage/v1/object/" + bucket + "/" + name; }
  private HttpRequest.Builder authed(String url) {
    return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
      .header("Authorization", "Bearer " + supabaseKey).header("apikey", supabaseKey);
  }

  /** A picture's bytes and type by its file name (the part after /uploads/), or null if there is none. */
  public record Stored(byte[] data, String type) {}
  public Stored read(String name) {
    if (!OWN.matcher("/uploads/" + name).matches()) return null;
    String type = MIME.get(name.substring(name.lastIndexOf('.') + 1));
    try {
      if (!remote()) {
        Path f = dir.resolve(name);
        return Files.isRegularFile(f) ? new Stored(Files.readAllBytes(f), type) : null;
      }
      HttpResponse<byte[]> r = http.send(authed(objectUrl(name)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
      return r.statusCode() == 200 ? new Stored(r.body(), type) : null;
    } catch (IOException e) {
      return null;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return null;
    }
  }
  private boolean exists(String name) {
    if (!remote()) return Files.isRegularFile(dir.resolve(name));
    try {
      return http.send(authed(objectUrl(name)).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
        HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
    } catch (IOException e) {
      return false;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }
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
    if (OWN.matcher(v).matches() && exists(v.substring("/uploads/".length()))) return v;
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
    try {
      if (remote()) {
        HttpResponse<String> r = http.send(authed(objectUrl(name)).header("Content-Type", MIME.get(ext))
          .header("Cache-Control", "max-age=31536000").POST(HttpRequest.BodyPublishers.ofByteArray(data)).build(),
          HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() / 100 != 2) throw new IOException("Supabase Storage answered " + r.statusCode() + ": " + r.body());
      } else {
        Files.write(dir.resolve(name), data);
      }
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image");
    }
    return "/uploads/" + name;
  }
}
