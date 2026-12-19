package net.woggioni.envelope.loader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JarFileEntriesCertificationTest {

	@TempDir
	Path tempDir;

	@Test
	void certificatesAreNotReadWhenTheContentDiffersFromTheStream() throws IOException {
		try (JarFile jarFile = new JarFile(jar(true).toFile())) {
			JarEntry entry = jarFile.getJarEntry("content");
			IllegalStateException exception = assertThrows(IllegalStateException.class, entry::getCodeSigners);
			assertEquals("Content mismatch when reading security info for entry 'content'", exception.getMessage());
		}
	}

	@Test
	void certificatesAreReadWhenTheContentMatchesTheStream() throws IOException {
		try (JarFile jarFile = new JarFile(jar(false).toFile())) {
			JarEntry entry = jarFile.getJarEntry("content");
			assertDoesNotThrow(() -> assertNull(entry.getCodeSigners()));
		}
	}

	/**
	 * Creates an archive that looks signed (it has a signature file, so certificates are
	 * collected). When {@code repointed} is true the central directory says that "content"
	 * is stored where "other" is, so the loader serves different bytes than the stream does.
	 */
	private Path jar(boolean repointed) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
			zip.putNextEntry(new ZipEntry("META-INF/X.SF"));
			zip.write('x');
			zip.closeEntry();
			zip.putNextEntry(new ZipEntry("content"));
			zip.write("signed content".getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
			zip.putNextEntry(new ZipEntry("other"));
			zip.write("other content!!".getBytes(StandardCharsets.UTF_8));
			zip.closeEntry();
		}
		byte[] jar = bytes.toByteArray();
		if (repointed) {
			// A central directory record is 46 bytes followed by the entry name
			int centralDirectory = jar.length - 22 - 3 * 46 - "META-INF/X.SF".length() - "content".length()
					- "other".length();
			int contentRecord = centralDirectory + 46 + "META-INF/X.SF".length();
			int otherRecord = contentRecord + 46 + "content".length();
			// Copy CRC, sizes and local header offset of "other" into the record of "content"
			System.arraycopy(jar, otherRecord + 16, jar, contentRecord + 16, 12);
			System.arraycopy(jar, otherRecord + 42, jar, contentRecord + 42, 4);
		}
		Path file = tempDir.resolve("mismatch.jar");
		Files.write(file, jar);
		return file;
	}
}
