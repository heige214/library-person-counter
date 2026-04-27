package com.library.personcounter.controller;

import com.library.personcounter.service.PythonClientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 公开接口（无需登录）
 * 供普通用户查看当前在馆人数
 */
@RestController
@RequestMapping("/api/public")
public class PublicController {

    @Autowired
    private PythonClientService pythonClientService;

    /**
     * 获取当前在馆人数
     * GET /api/public/current-count
     */
    @GetMapping("/current-count")
    public Map<String, Object> getCurrentCount() {
        int count = pythonClientService.getCurrentOccupancy();
        Map<String, Object> result = new HashMap<>();
        result.put("current", count);
        return result;
    }

    /**
     * 获取当前视频帧（从 Python 服务透传）
     * GET /api/public/frame
     */
    @GetMapping("/frame")
    public ResponseEntity<byte[]> getFrame() {
        byte[] frameBytes = pythonClientService.getFrameBytes();
        if (frameBytes == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(frameBytes);
    }
}
