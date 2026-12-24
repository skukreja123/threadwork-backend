package com.threadwork.service;

import com.threadwork.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pictures are recognised by their content, and order pictures end up as files in uploads. */
class FileStorageServiceTest {
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};
  private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
  private static String dataUrl(String type, byte[] b) { return "data:image/" + type + ";base64," + Base64.getEncoder().encodeToString(b); }

  @Test void readsTheRealType() {
    assertThat(FileStorageService.typeOf(PNG)).isEqualTo("png");
    assertThat(FileStorageService.typeOf(JPG)).isEqualTo("jpg");
    assertThat(FileStorageService.typeOf("<svg onload=alert(1)>".getBytes())).isNull();
  }

  @Test void savesAPictureFromTheStudio(@TempDir Path dir) throws Exception {
    var fs = new FileStorageService(dir.toString());
    String path = fs.orderImage(dataUrl("png", PNG), 1000);
    assertThat(path).matches("/uploads/[0-9a-f-]{36}\\.png");
    assertThat(Files.readAllBytes(dir.resolve(path.substring("/uploads/".length())))).isEqualTo(PNG);
    assertThat(fs.orderImage(path, 1000)).isEqualTo(path);   // a saved picture can be sent again as its path
  }

  @Test void refusesWhatIsNotAPicture(@TempDir Path dir) throws Exception {
    var fs = new FileStorageService(dir.toString());
    assertThatThrownBy(() -> fs.orderImage(dataUrl("png", "<svg/>".getBytes()), 1000)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> fs.orderImage("https://elsewhere.example/a.png", 1000)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> fs.orderImage("/uploads/../../etc/passwd", 1000)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> fs.orderImage(dataUrl("png", PNG), 4)).isInstanceOf(ApiException.class);   // too big
  }
}
