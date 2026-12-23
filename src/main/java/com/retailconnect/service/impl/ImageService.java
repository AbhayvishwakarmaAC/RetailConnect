package com.retailconnect.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.retailconnect.dto.*;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import com.retailconnect.exception.*;
import com.retailconnect.repository.*;
import com.retailconnect.security.AuthUser;
import com.retailconnect.util.*;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ImageService {
    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private final StoredImageRepository images;

    /** Product, shop and delivery photos: resized to 1600px JPEG at 85% quality, plus a thumbnail. */
    public StoredImage saveCompressed(MultipartFile file) {
        byte[] input = validate(file, List.of("image/jpeg", "image/png"));
        try {
            return save(ImageUtil.toJpeg(input, 1600, 0.85f), ImageUtil.toJpeg(input, 320, 0.8f), "image/jpeg");
        } catch (IOException e) {
            throw new BusinessException("Could not read that image.");
        }
    }

    /** Complaint evidence: stored exactly as uploaded, so no detail is lost. */
    public StoredImage saveOriginal(MultipartFile file) {
        byte[] input = validate(file, List.of("image/jpeg", "image/png", "image/webp"));
        return save(input, null, ImageUtil.detectType(input));
    }

    private byte[] validate(MultipartFile file, List<String> allowed) {
        if (file == null || file.isEmpty()) throw new BusinessException("Please choose an image.");
        if (file.getSize() > MAX_BYTES) throw new BusinessException("Image must be 5 MB or smaller.");
        try {
            byte[] data = file.getBytes();
            String type = ImageUtil.detectType(data);
            if (type == null || !allowed.contains(type)) throw new BusinessException("Allowed image types: " + allowed);
            return data;
        } catch (IOException e) {
            throw new BusinessException("Upload failed.");
        }
    }

    private StoredImage save(byte[] data, byte[] thumbnail, String type) {
        StoredImage image = new StoredImage();
        image.setData(data);
        image.setThumbnail(thumbnail);
        image.setContentType(type);
        return images.save(image);
    }
}
