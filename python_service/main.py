"""
Flask API 服务 — 图书馆人数统计系统 Python 检测端

提供以下接口（前缀均为 /api）：
  GET  /api/counts      → 返回当前进/出/在馆人数
  POST /api/control     → 启动/暂停/停止视频分析
  GET  /api/frame       → 返回当前帧 JPEG 图片
  GET  /api/frame/base64→ 返回当前帧 Base64 编码
  GET  /api/status      → 返回服务运行状态
"""

import cv2
import base64

from flask import Flask, jsonify, request, Response
from flask_cors import CORS

from video_processor import VideoProcessor

app = Flask(__name__)
CORS(app)  # 允许前端跨域访问

# 全局单例
processor = VideoProcessor()


# ==============================================================
#  API 路由
# ==============================================================

@app.route("/api/counts", methods=["GET"])
def get_counts():
    """获取当前进馆、出馆、在馆人数"""
    counts = processor.get_counts()
    return jsonify(counts)


@app.route("/api/control", methods=["POST"])
def control():
    """控制视频分析任务

    请求体: {"action": "start" | "stop" | "shutdown" | "resume"}
      - start:    启动分析（视频从头开始）
      - stop:     暂停分析（保持当前帧）
      - resume:   恢复分析
      - shutdown: 完全停止并释放资源
    """
    data = request.get_json()
    if not data or "action" not in data:
        return jsonify({"error": "缺少 action 参数"}), 400

    action = data["action"]
    try:
        if action == "start":
            if not processor.running:
                processor.start()
                return jsonify({"status": "started", "message": "分析已启动"})
            elif processor.paused:
                processor.resume()
                return jsonify({"status": "resumed", "message": "分析已恢复"})
            else:
                return jsonify({"status": "already_running", "message": "分析正在运行中"})

        elif action == "stop":
            if processor.running and not processor.paused:
                processor.pause()
                return jsonify({"status": "paused", "message": "分析已暂停"})
            else:
                return jsonify({"status": "not_running", "message": "分析未在运行"})

        elif action == "resume":
            if processor.paused:
                processor.resume()
                return jsonify({"status": "resumed", "message": "分析已恢复"})
            return jsonify({"status": "already_running", "message": "分析正在运行"})

        elif action == "shutdown":
            processor.stop()
            return jsonify({"status": "stopped", "message": "分析已完全停止"})

        else:
            return jsonify({"error": f"未知操作: {action}"}), 400

    except Exception as e:
        return jsonify({"error": str(e)}), 500


@app.route("/api/frame", methods=["GET"])
def get_frame():
    """返回当前视频帧（原始 JPEG 字节流，适合 <img src> 直接使用）"""
    frame = processor.get_current_frame()
    if frame is None:
        return jsonify({"error": "暂无视频帧"}), 404

    _, buffer = cv2.imencode(".jpg", frame)
    return Response(buffer.tobytes(), mimetype="image/jpeg")


@app.route("/api/frame/base64", methods=["GET"])
def get_frame_base64():
    """返回当前视频帧的 Base64 编码（用于 WebSocket 或 JSON 场景）"""
    frame = processor.get_current_frame()
    if frame is None:
        return jsonify({"error": "暂无视频帧"}), 404

    _, buffer = cv2.imencode(".jpg", frame)
    b64_str = base64.b64encode(buffer).decode("utf-8")
    return jsonify({"frame": b64_str, "format": "jpeg"})


@app.route("/api/status", methods=["GET"])
def get_status():
    """获取服务当前运行状态"""
    return jsonify({
        "running": processor.running,
        "paused": processor.paused,
        "frame_width": processor.frame_width,
        "frame_height": processor.frame_height,
        "video_path": processor.config.VIDEO_PATH,
    })


# ==============================================================
#  入口
# ==============================================================

if __name__ == "__main__":
    BANNER = """
    ============================================
      图书馆人数统计系统 — Python 检测服务
    ============================================
      视频文件 : {}
      YOLO模型 : {}
      监听地址 : http://{}:{}
    ============================================
    """.format(processor.config.VIDEO_PATH,
               processor.config.YOLO_MODEL,
               processor.config.HOST,
               processor.config.PORT)
    print(BANNER)

    # 自动启动视频处理
    try:
        processor.start()
        print("[✓] 视频处理已自动启动")
        print("[i] 按 Ctrl+C 停止服务\n")
    except Exception as e:
        print(f"[✗] 视频处理启动失败: {e}")
        print("[i] 请检查视频文件是否存在且格式正确")
        print("[i] 服务仍会启动，可通过 POST /api/control 手动控制\n")

    app.run(host=processor.config.HOST, port=processor.config.PORT, debug=processor.config.DEBUG)
