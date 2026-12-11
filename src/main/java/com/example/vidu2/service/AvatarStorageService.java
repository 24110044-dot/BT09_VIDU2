package com.example.vidu2.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AvatarStorageService {

	private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
	private static final long MAX_IMAGE_PIXELS = 4_000_000L;
	private static final String PUBLIC_PATH = "/uploads/avatars/";
	private static final String INVALID_IMAGE_MESSAGE = "Ảnh phải là PNG hoặc JPEG hợp lệ và không vượt quá 5 MB.";

	private final Path storageDirectory;

	public AvatarStorageService(@Value("${app.avatar.storage-dir:uploads/avatars}") String storageDirectory) {
		this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
	}

	public String store(MultipartFile file) {
		if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE) {
			throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
		}

		BufferedImage image = decodeImage(file);
		String fileName = UUID.randomUUID() + ".png";
		Path destination = storageDirectory.resolve(fileName);

		try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			if (!ImageIO.write(image, "png", output)) {
				throw new AvatarStorageException("Không tìm thấy bộ mã hóa PNG trên máy chủ.");
			}
			Files.createDirectories(storageDirectory);
			Files.write(destination, output.toByteArray(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		} catch (IOException exception) {
			try {
				Files.deleteIfExists(destination);
			} catch (IOException cleanupException) {
				exception.addSuppressed(cleanupException);
			}
			throw new AvatarStorageException("Không thể lưu ảnh đại diện.", exception);
		}

		return PUBLIC_PATH + fileName;
	}

	public void deleteStoredAvatar(String publicPath) {
		if (publicPath == null || !publicPath.startsWith(PUBLIC_PATH)) {
			throw new IllegalArgumentException("Đường dẫn ảnh không thuộc vùng lưu avatar.");
		}
		String fileName = publicPath.substring(PUBLIC_PATH.length());
		if (!fileName.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.png")) {
			throw new IllegalArgumentException("Tên file avatar không hợp lệ.");
		}

		Path file = storageDirectory.resolve(fileName).normalize();
		if (!file.startsWith(storageDirectory)) {
			throw new IllegalArgumentException("Đường dẫn ảnh không hợp lệ.");
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException exception) {
			throw new AvatarStorageException("Không thể dọn ảnh đại diện vừa tải lên.", exception);
		}
	}

	private BufferedImage decodeImage(MultipartFile file) {
		try (InputStream input = file.getInputStream();
				ImageInputStream imageInput = ImageIO.createImageInputStream(input)) {
			if (imageInput == null) {
				throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
			}

			Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
			if (!readers.hasNext()) {
				throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
			}

			ImageReader reader = readers.next();
			try {
				reader.setInput(imageInput, true, true);
				String format = reader.getFormatName().toLowerCase(Locale.ROOT);
				if (!format.equals("png") && !format.equals("jpeg") && !format.equals("jpg")) {
					throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
				}

				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
					throw new InvalidAvatarException("Kích thước ảnh không được vượt quá 4 megapixel.");
				}

				BufferedImage image = reader.read(0);
				if (image == null) {
					throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
				}
				return image;
			} finally {
				reader.dispose();
			}
		} catch (IOException exception) {
			throw new InvalidAvatarException(INVALID_IMAGE_MESSAGE);
		}
	}
}
