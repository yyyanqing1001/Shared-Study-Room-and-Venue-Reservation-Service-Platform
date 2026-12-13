package com.campus.studyroom.checkin.support;

import com.campus.studyroom.common.BizException;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;

/**
 * ZXing 二维码生成（D同学）。
 * <p>
 * 只负责把「一次性随机 token」画成 PNG，二维码内容里不含预约 ID、
 * 不含用户信息，扫描方拿到的是一个不可推导、且只能用一次的字符串。
 */
@Component
public class QrCodeService {

    private static final int DEFAULT_SIZE = 320;

    /** 生成 PNG 字节 */
    public byte[] pngBytes(String content, int size) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException("二维码生成失败：" + e.getMessage());
        }
    }

    public byte[] pngBytes(String content) {
        return pngBytes(content, DEFAULT_SIZE);
    }

    /** 生成 data:image/png;base64,... 形式，前端直接塞进 img src */
    public String dataUrl(String content) {
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(pngBytes(content));
    }
}
