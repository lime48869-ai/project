package com.agriorder.service.impl;

import com.agriorder.common.ResultCode;
import com.agriorder.exception.BusinessException;
import com.agriorder.service.FileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileServiceImpl implements FileService {

    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");

    @Value("${order.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${order.upload.url-prefix:/uploads/}")
    private String urlPrefix;

    @Override
    public String upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的文件");
        }
        String original = file.getOriginalFilename();
        String ext = original == null || !original.contains(".")
                ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED.contains(ext)) {
            throw BusinessException.badRequest("仅支持 jpg/jpeg/png/gif/webp/bmp 图片");
        }
        String sub = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = Paths.get(uploadDir, sub).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(name).toFile());
            return urlPrefix + sub + "/" + name;
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BusinessException(ResultCode.ERROR, "文件保存失败，请稍后重试");
        }
    }
}
