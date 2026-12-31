package com.coolchat.controller;

import com.coolchat.exception.BizException;
import com.coolchat.service.UserService;
import com.coolchat.util.Result;
import com.coolchat.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> ALLOWED_EXT = new HashSet<>(Arrays.asList("jpg", "jpeg", "png", "gif", "webp"));
    private static final Set<String> ALLOWED_AUDIO_EXT = new HashSet<>(Arrays.asList("webm", "ogg", "mp3", "wav", "m4a"));
    private static final long MAX_AVATAR_SIZE = 2 * 1024 * 1024;
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final long MAX_VOICE_SIZE = 10 * 1024 * 1024;
    private static final String AVATAR_URL_PREFIX = "/uploads/avatar/";
    private static final String CHAT_URL_PREFIX = "/uploads/chat/";
    private static final String VOICE_URL_PREFIX = "/uploads/voice/";

    @Value("${coolchat.upload-dir:uploads}")
    private String uploadDir;

    private final UserService userService;

    @PostMapping("/avatar")
    public Result<UserVO> uploadAvatar(
            @RequestAttribute("userId") Long userId,
            @RequestParam("file") MultipartFile file) {
        String ext = validateImage(file, MAX_AVATAR_SIZE, "头像大小不能超过 2MB");

        Path dir = Paths.get(uploadDir, "avatar").toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            file.transferTo(dir.resolve(filename).toFile());

            UserVO current = userService.getById(userId);
            String oldUrl = current.getAvatarUrl();
            if (oldUrl != null && oldUrl.startsWith(AVATAR_URL_PREFIX)) {
                String oldName = oldUrl.substring(AVATAR_URL_PREFIX.length());
                if (!oldName.contains("/") && !oldName.contains("\\")) {
                    Files.deleteIfExists(dir.resolve(oldName));
                }
            }
            return Result.success(userService.updateAvatar(userId, AVATAR_URL_PREFIX + filename));
        } catch (IOException e) {
            throw new BizException("头像保存失败，请重试");
        }
    }

    @PostMapping("/image")
    public Result<String> uploadImage(
            @RequestAttribute("userId") Long userId,
            @RequestParam("file") MultipartFile file) {
        String ext = validateImage(file, MAX_IMAGE_SIZE, "图片大小不能超过 5MB");

        Path dir = Paths.get(uploadDir, "chat").toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            file.transferTo(dir.resolve(filename).toFile());
            return Result.success(CHAT_URL_PREFIX + filename);
        } catch (IOException e) {
            throw new BizException("图片保存失败，请重试");
        }
    }

    @PostMapping("/voice")
    public Result<String> uploadVoice(
            @RequestAttribute("userId") Long userId,
            @RequestParam("file") MultipartFile file) {
        String ext = validateAudio(file, MAX_VOICE_SIZE, "语音大小不能超过 10MB");

        Path dir = Paths.get(uploadDir, "voice").toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            file.transferTo(dir.resolve(filename).toFile());
            return Result.success(VOICE_URL_PREFIX + filename);
        } catch (IOException e) {
            throw new BizException("语音保存失败，请重试");
        }
    }

    private String validateAudio(MultipartFile file, long maxSize, String sizeMessage) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择语音文件");
        }
        if (file.getSize() > maxSize) {
            throw new BizException(sizeMessage);
        }
        String ext = extractExt(file.getOriginalFilename());
        if (!ALLOWED_AUDIO_EXT.contains(ext)) {
            throw new BizException("仅支持 webm/ogg/mp3/wav/m4a 格式语音");
        }
        String detected = detectAudioExt(file);
        if (detected == null) {
            throw new BizException("语音内容不合法");
        }
        if (!detected.equals(ext)) {
            throw new BizException("语音格式与扩展名不匹配");
        }
        return ext;
    }

    private String detectAudioExt(MultipartFile file) {
        byte[] head = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(head);
        } catch (IOException e) {
            throw new BizException("语音读取失败，请重试");
        }
        if (read < 4) {
            return null;
        }
        // WebM (MediaRecorder 常见输出)
        if ((head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45
                && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3) {
            return "webm";
        }
        // OGG
        if (head[0] == 'O' && head[1] == 'g' && head[2] == 'g' && head[3] == 'S') {
            return "ogg";
        }
        // WAV
        if (read >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'A' && head[10] == 'V' && head[11] == 'E') {
            return "wav";
        }
        // M4A / MP4 (ftyp box)
        if (read >= 8 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') {
            return "m4a";
        }
        // MP3
        if (read >= 3 && head[0] == 'I' && head[1] == 'D' && head[2] == '3') {
            return "mp3";
        }
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xE0) == 0xE0) {
            return "mp3";
        }
        return null;
    }

    private String validateImage(MultipartFile file, long maxSize, String sizeMessage) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择图片文件");
        }
        if (file.getSize() > maxSize) {
            throw new BizException(sizeMessage);
        }
        String ext = extractExt(file.getOriginalFilename());
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("仅支持 jpg/png/gif/webp 格式图片");
        }
        String detected = detectImageExt(file);
        if (detected == null) {
            throw new BizException("图片内容不合法");
        }
        boolean match = detected.equals(ext) || ("jpg".equals(detected) && "jpeg".equals(ext));
        if (!match) {
            throw new BizException("图片格式与扩展名不匹配");
        }
        return ext;
    }

    private String detectImageExt(MultipartFile file) {
        byte[] head = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(head);
        } catch (IOException e) {
            throw new BizException("图片读取失败，请重试");
        }
        if (read < 4) {
            return null;
        }
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (read >= 8
                && (head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E && head[3] == 0x47
                && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A) {
            return "png";
        }
        if (head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8') {
            return "gif";
        }
        if (read >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private String extractExt(String originalName) {
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        return "";
    }
}
