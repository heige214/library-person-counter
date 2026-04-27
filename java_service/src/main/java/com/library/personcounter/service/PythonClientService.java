package com.library.personcounter.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 调用 Python YOLOv8 检测服务的客户端
 */
@Service
public class PythonClientService {

    @Value("${python.api.base-url}")
    private String baseUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 上一次记录的累计进馆数（用于计算增量） */
    private int lastIn = 0;

    /** 上一次记录的累计出馆数 */
    private int lastOut = 0;

    /** 是否首次同步（首次不同步增量，只记录当前值） */
    private boolean firstSync = true;

    /** 当前在馆人数（缓存） */
    private int currentOccupancy = 0;

    /**
     * 从 Python 服务获取最新计数
     * @return 当前计数数据，失败返回 null
     */
    public CountResult fetchCounts() {
        try {
            String json = restTemplate.getForObject(baseUrl + "/counts", String.class);
            JsonNode node = objectMapper.readTree(json);

            int inVal = node.get("in").asInt();
            int outVal = node.get("out").asInt();
            int currentVal = node.get("current").asInt();

            currentOccupancy = currentVal;

            // 首次同步：只记录数值，不返回增量
            if (firstSync) {
                lastIn = inVal;
                lastOut = outVal;
                firstSync = false;
                return new CountResult(0, 0, currentVal);
            }

            // 计算增量
            int inDelta = inVal - lastIn;
            int outDelta = outVal - lastOut;

            // 防止异常值（Python 服务重启等情况）
            if (inDelta < 0) inDelta = 0;
            if (outDelta < 0) outDelta = 0;

            lastIn = inVal;
            lastOut = outVal;

            return new CountResult(inDelta, outDelta, currentVal);

        } catch (Exception e) {
            System.err.println("[PythonClient] 调用 Python 服务失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 获取当前在馆人数缓存
     */
    public int getCurrentOccupancy() {
        // 尝试获取最新值
        fetchCounts();
        return currentOccupancy;
    }

    /**
     * 向 Python 服务发送控制指令
     */
    public boolean sendControl(String action) {
        try {
            String json = restTemplate.postForObject(
                    baseUrl + "/control",
                    Map.of("action", action),
                    String.class
            );
            System.out.println("[PythonClient] 控制指令响应: " + json);
            return true;
        } catch (Exception e) {
            System.err.println("[PythonClient] 发送控制指令失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 从 Python 服务获取当前视频帧（JPEG 字节数组）
     */
    public byte[] getFrameBytes() {
        try {
            ResponseEntity<byte[]> response = restTemplate.getForEntity(
                    baseUrl + "/frame", byte[].class);
            return response.getBody();
        } catch (Exception e) {
            System.err.println("[PythonClient] 获取视频帧失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 检查 Python 服务是否在线
     */
    public boolean isOnline() {
        try {
            restTemplate.getForObject(baseUrl + "/status", String.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 计数结果（增量）
     */
    public record CountResult(int inDelta, int outDelta, int currentOccupancy) {
    }
}
