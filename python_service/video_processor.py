"""
视频处理器
整合 YOLOv8 检测 + 质心跟踪 + 虚拟线计数
在独立线程中循环读取视频帧并处理。
"""

import cv2
import time
import threading

from ultralytics import YOLO

from config import Config
from tracker import CentroidTracker


class VideoProcessor:
    def __init__(self):
        self.config = Config()
        self.model = YOLO(self.config.YOLO_MODEL)
        self.tracker = CentroidTracker(
            max_distance=self.config.TRACK_MAX_DISTANCE,
            max_skip=self.config.TRACK_MAX_SKIP,
        )

        # ---------- 视频相关 ----------
        self.cap = None
        self.frame_width = 0
        self.frame_height = 0
        self.count_line_y = 0          # 虚拟计数线的 y 坐标（像素）

        # ---------- 计数状态 ----------
        self.in_count = 0
        self.out_count = 0
        self.current_occupancy = 0     # 当前在馆人数 = in - out

        # ---------- 跟踪状态 ----------
        self.track_side = {}           # track_id -> "above" | "below"

        # ---------- 控制标志 ----------
        self.running = False            # 处理线程是否在运行
        self.paused = False             # 是否暂停
        self.thread = None              # 工作线程

        # ---------- 线程锁（保证 API 读取时数据一致） ----------
        self.frame_lock = threading.Lock()
        self.count_lock = threading.Lock()
        self.current_frame = None       # 最新处理完成的帧

    # ==============================================================
    #  公开控制方法
    # ==============================================================

    def start(self):
        """启动视频处理（打开视频、启动工作线程）"""
        if self.running:
            return

        self.cap = cv2.VideoCapture(self.config.VIDEO_PATH)
        if not self.cap.isOpened():
            raise RuntimeError(f"无法打开视频文件：{self.config.VIDEO_PATH}")

        self.frame_width = int(self.cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        self.frame_height = int(self.cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        self.count_line_y = int(self.frame_height * self.config.COUNT_LINE_RATIO)

        print(f"[视频信息] {self.frame_width}×{self.frame_height}")
        print(f"[计数线位置] y = {self.count_line_y}")

        # 重置所有计数与跟踪状态
        self.in_count = 0
        self.out_count = 0
        self.current_occupancy = 0
        self.track_side = {}
        self.tracker = CentroidTracker(
            max_distance=self.config.TRACK_MAX_DISTANCE,
            max_skip=self.config.TRACK_MAX_SKIP,
        )

        self.running = True
        self.paused = False
        self.thread = threading.Thread(target=self._process_loop, daemon=True)
        self.thread.start()

    def stop(self):
        """完全停止视频处理并释放资源"""
        self.running = False
        self.paused = False
        if self.thread:
            self.thread.join(timeout=2)
            self.thread = None
        if self.cap:
            self.cap.release()
            self.cap = None

    def pause(self):
        """暂停处理（保持当前帧不变）"""
        self.paused = True

    def resume(self):
        """恢复处理"""
        self.paused = False

    # ==============================================================
    #  线程安全获取数据
    # ==============================================================

    def get_counts(self):
        """返回当前计数（线程安全）"""
        with self.count_lock:
            return {
                "in": self.in_count,
                "out": self.out_count,
                "current": self.current_occupancy,
            }

    def get_current_frame(self):
        """返回当前帧的副本（线程安全），若无帧则返回 None"""
        with self.frame_lock:
            if self.current_frame is None:
                return None
            return self.current_frame.copy()

    # ==============================================================
    #  内部：帧处理主循环（在独立线程中运行）
    # ==============================================================

    def _process_loop(self):
        fps_time = time.time()

        while self.running:
            # ----- 暂停态：空转等待 -----
            if self.paused:
                time.sleep(0.1)
                continue

            # ----- 读取一帧 -----
            ret, frame = self.cap.read()
            if not ret:
                # 视频播放完毕 → 从头循环
                self.cap.set(cv2.CAP_PROP_POS_FRAMES, 0)
                continue

            # ----- YOLOv8 检测（只检测 person 类）-----
            results = self.model(
                frame,
                classes=[self.config.PERSON_CLASS],
                conf=self.config.CONFIDENCE,
                verbose=False,
            )

            # 提取检测框
            detections = []
            for r in results:
                for box in r.boxes:
                    x1, y1, x2, y2 = box.xyxy[0].tolist()
                    conf = box.conf[0].item()
                    detections.append((x1, y1, x2, y2, conf))

            # ----- 更新跟踪器 -----
            tracked = self.tracker.update(detections)

            # ----- 画计数线 -----
            cv2.line(
                frame,
                (0, self.count_line_y),
                (self.frame_width, self.count_line_y),
                (0, 255, 255),
                2,
            )
            cv2.putText(
                frame,
                "COUNT LINE",
                (10, self.count_line_y - 10),
                cv2.FONT_HERSHEY_SIMPLEX,
                0.6,
                (0, 255, 255),
                2,
            )

            # ----- 跨线检测 & 更新计数 & 画框 -----
            with self.count_lock:
                for track_id, centroid, bbox in tracked:
                    cx, cy = centroid
                    x1, y1, x2, y2 = bbox

                    current_side = "above" if cy < self.count_line_y else "below"

                    # 首次出现：记录当前侧
                    if track_id not in self.track_side:
                        self.track_side[track_id] = current_side

                    prev_side = self.track_side.get(track_id, current_side)

                    # 根据摄像头方向决定 IN/OUT 对应的穿越方向
                    if self.config.REVERSE_DIRECTION:
                        above_to_below = "out"   # 反转：上→下 为出馆
                        below_to_above = "in"    # 反转：下→上 为进馆
                    else:
                        above_to_below = "in"    # 默认：上→下 为进馆
                        below_to_above = "out"   # 默认：下→上 为出馆

                    # 从上侧跨到下侧
                    if prev_side == "above" and current_side == "below":
                        if above_to_below == "in":
                            self.in_count += 1
                        else:
                            self.out_count += 1
                        self.current_occupancy = max(0, self.in_count - self.out_count)
                        self.track_side[track_id] = current_side
                    # 从下侧跨到上侧
                    elif prev_side == "below" and current_side == "above":
                        if below_to_above == "in":
                            self.in_count += 1
                        else:
                            self.out_count += 1
                        self.current_occupancy = max(0, self.in_count - self.out_count)
                        self.track_side[track_id] = current_side

                    # ----- 绘制检测框和跟踪 ID -----
                    cv2.rectangle(frame, (x1, y1), (x2, y2), (0, 255, 0), 2)
                    label = f"ID:{track_id}"
                    cv2.putText(
                        frame,
                        label,
                        (x1, y1 - 10),
                        cv2.FONT_HERSHEY_SIMPLEX,
                        0.5,
                        (0, 255, 0),
                        2,
                    )
                    cv2.circle(frame, (cx, cy), 4, (0, 0, 255), -1)

                # 当前在馆人数 = 画面中检测到的人数（活跃跟踪目标数）
                self.current_occupancy = len(tracked)

                # ----- 画面左上角叠加计数信息 -----
                info_lines = [
                    f"In (进馆): {self.in_count}",
                    f"Out (出馆): {self.out_count}",
                    f"Current (在馆): {self.current_occupancy}",
                ]
                for i, text in enumerate(info_lines):
                    cv2.putText(
                        frame,
                        text,
                        (10, 30 + i * 30),
                        cv2.FONT_HERSHEY_SIMPLEX,
                        0.8,
                        (0, 255, 0),
                        2,
                    )

            # ----- 保存当前帧（API 通过它返回画面）-----
            with self.frame_lock:
                self.current_frame = frame

            # ----- 控制处理速度 -----
            elapsed = time.time() - fps_time
            sleep_time = self.config.FRAME_INTERVAL - elapsed
            if sleep_time > 0:
                time.sleep(sleep_time)
            fps_time = time.time()

        # 循环自然结束 → 释放 VideoCapture
        if self.cap:
            self.cap.release()
            self.cap = None
