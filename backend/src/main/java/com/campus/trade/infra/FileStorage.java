package com.campus.trade.infra;

import com.campus.trade.common.exception.BizException;
import com.campus.trade.common.result.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 本地磁盘图片存储（spec §12.3 / §17）：
 * 后缀白名单 jpg/jpeg/png/webp + ≤5MB + UUID 重命名（不保留原文件名与路径，防路径穿越）。
 */
@Slf4j
@Component
public class FileStorage {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final Path baseDir;

    public FileStorage(@Value("${app.upload.dir}") String uploadDir) {
        this.baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.UPLOAD_FAILED, "文件为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ErrorCode.UPLOAD_FAILED, "图片大小不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.lastIndexOf('.') >= 0) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ErrorCode.UPLOAD_FAILED, "仅支持 jpg/jpeg/png/webp 图片");
        }
        String month = LocalDate.now().format(MONTH);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = baseDir.resolve(month).normalize();
            if (!dir.startsWith(baseDir)) {
                throw new BizException(ErrorCode.UPLOAD_FAILED);
            }
            Files.createDirectories(dir);
            Path target = dir.resolve(filename);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/files/" + month + "/" + filename;
        } catch (IOException e) {
            log.error("保存上传文件失败", e);
            throw new BizException(ErrorCode.UPLOAD_FAILED);
        }
    }
}
