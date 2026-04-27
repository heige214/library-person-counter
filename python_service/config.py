"""
配置文件
"""

import os


class Config:
    # ========== YOLO 模型配置 ==========
    YOLO_MODEL = "yolov8n.pt"          # 模型名称（首次运行自动下载）
    CONFIDENCE = 0.5                    # 检测置信度阈值
    PERSON_CLASS = 0                    # COCO 数据集中 person 类别的 ID

    # ========== 视频配置 ==========
    # 将你的视频文件放在此路径，或修改为实际路径
    VIDEO_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "library_video.mp4")

    # ========== 虚拟计数线 ==========
    # 线的位置 = 画面高度 × COUNT_LINE_RATIO（0~1，0.5 表示正中间）
    COUNT_LINE_RATIO = 0.5

    # ========== 方向配置 ==========
    # 默认：人从上往下经过计数线 → 进馆(IN)，从下往上 → 出馆(OUT)
    # 如果摄像头安装方向相反（画面倒置），设为 True 则交换 IN/OUT 方向
    REVERSE_DIRECTION = False

    # ========== 跟踪参数 ==========
    TRACK_MAX_DISTANCE = 80             # 帧间匹配的最大质心距离（像素）
    TRACK_MAX_SKIP = 15                 # 跟踪丢失后保留的最大帧数

    # ========== Flask 服务 ==========
    HOST = "0.0.0.0"
    PORT = 5000
    DEBUG = False

    # ========== 处理速度 ==========
    FRAME_INTERVAL = 0.03               # 每帧处理间隔（秒），约 33ms ≈ 30 FPS
