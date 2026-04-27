"""
生成模拟测试视频
在黑色背景上绘制移动的矩形"人"，自动跨过中间计数线，
用于在没有真实视频素材时验证整套系统流程。

使用方法：
    python generate_test_video.py
    生成的 library_video.mp4 可直接被检测服务使用。
"""

import cv2
import numpy as np
import random

# ========== 参数 ==========
WIDTH, HEIGHT = 640, 480
FPS = 20
DURATION_SEC = 30                  # 生成 30 秒视频
TOTAL_FRAMES = FPS * DURATION_SEC
LINE_Y = HEIGHT // 2               # 计数线位置（正中间）
MAX_PEOPLE = 5                     # 画面中同时最多出现的人数
SPAWN_INTERVAL = 30                # 每隔多少帧生成一个新"人"
PERSON_W, PERSON_H = 20, 40        # "人"的宽高（矩形框大小）
SPEED_RANGE = (2, 5)               # 每帧移动速度

OUTPUT_PATH = "library_video.mp4"

# ========== 颜色 ==========
COLORS = [
    (0, 255, 0),     # 绿
    (255, 0, 0),     # 蓝
    (0, 0, 255),     # 红
    (255, 255, 0),   # 青
    (255, 0, 255),   # 紫
    (0, 255, 255),   # 黄
]


class SimPerson:
    """模拟在画面中行走的人物角色"""

    def __init__(self):
        self.color = random.choice(COLORS)
        self.speed = random.uniform(*SPEED_RANGE)

        # 随机选择方向：从上往下（进馆）或从下往上（出馆）
        self.direction = random.choice([1, -1])  # 1=向下(IN), -1=向上(OUT)

        # 初始位置：从上往下走则出生在画面上方，反之在下方
        if self.direction == 1:
            self.y = -PERSON_H
        else:
            self.y = HEIGHT + PERSON_H

        self.x = random.randint(PERSON_W, WIDTH - PERSON_W)
        self.has_crossed = False  # 是否已经跨线

    def update(self):
        """更新位置，返回是否还在画面内"""
        prev_y = self.y
        self.y += self.speed * self.direction

        # 跨线检测：上一帧在线的一侧，当前帧到了另一侧
        prev_side = prev_y < LINE_Y
        curr_side = self.y < LINE_Y
        if prev_side != curr_side and not self.has_crossed:
            self.has_crossed = True

        # 判断是否完全离开画面
        if self.y > HEIGHT + PERSON_H or self.y < -PERSON_H:
            return False
        return True

    def draw(self, frame):
        """绘制"人"（矩形+标签）"""
        x1 = int(self.x - PERSON_W // 2)
        y1 = int(self.y - PERSON_H // 2)
        x2 = int(self.x + PERSON_W // 2)
        y2 = int(self.y + PERSON_H // 2)

        # 矩形身体
        cv2.rectangle(frame, (x1, y1), (x2, y2), self.color, -1)
        # 边框
        cv2.rectangle(frame, (x1, y1), (x2, y2), (255, 255, 255), 1)
        # 头部（圆）
        cv2.circle(frame, (int(self.x), y1 - 8), 8, self.color, -1)
        cv2.circle(frame, (int(self.x), y1 - 8), 8, (255, 255, 255), 1)

        # 跨线标记
        if self.has_crossed:
            label = "IN" if self.direction == 1 else "OUT"
            cv2.putText(frame, label, (x1, y2 + 15),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.5, (255, 255, 255), 1)


def main():
    print(f"正在生成测试视频: {OUTPUT_PATH}")
    print(f"分辨率: {WIDTH}×{HEIGHT}, 时长: {DURATION_SEC}s, FPS: {FPS}")
    print(f"计数线位置: y={LINE_Y}")
    print("=" * 50)

    fourcc = cv2.VideoWriter_fourcc(*"mp4v")
    out = cv2.VideoWriter(OUTPUT_PATH, fourcc, FPS, (WIDTH, HEIGHT))

    people = []
    frame_count = 0
    total_in = 0
    total_out = 0

    for frame_idx in range(TOTAL_FRAMES):
        frame = np.zeros((HEIGHT, WIDTH, 3), dtype=np.uint8)

        # 每隔一定帧数生成一个新"人"
        if len(people) < MAX_PEOPLE and frame_idx % SPAWN_INTERVAL == 0:
            people.append(SimPerson())

        # 更新并绘制所有"人"
        people = [p for p in people if p.update()]
        for p in people:
            p.draw(frame)
            if p.has_crossed:
                if p.direction == 1:
                    total_in += 1
                    p.has_crossed = False  # 只计一次，避免重复
                else:
                    total_out += 1
                    p.has_crossed = False

        # 画计数线
        cv2.line(frame, (0, LINE_Y), (WIDTH, LINE_Y), (0, 255, 255), 2)
        cv2.putText(frame, "COUNT LINE", (10, LINE_Y - 10),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 255, 255), 2)

        # 画面信息叠加
        current = total_in - total_out
        info = [
            f"In: {total_in}",
            f"Out: {total_out}",
            f"Current: {current}",
        ]
        for i, text in enumerate(info):
            cv2.putText(frame, text, (10, 30 + i * 30),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 255, 0), 2)

        # 进度显示
        cv2.putText(frame, f"Frame: {frame_idx}/{TOTAL_FRAMES}",
                    (WIDTH - 200, 30), cv2.FONT_HERSHEY_SIMPLEX,
                    0.5, (128, 128, 128), 1)

        out.write(frame)

        # 终端进度
        if frame_idx % FPS == 0:
            pct = frame_idx / TOTAL_FRAMES * 100
            print(f"  生成中... {pct:.0f}%  (IN={total_in}, OUT={total_out})")

    out.release()
    print("=" * 50)
    print(f"生成完成！")
    print(f"  文件: {OUTPUT_PATH}")
    print(f"  总帧数: {TOTAL_FRAMES}")
    print(f"  预计进馆: ~{total_in}, 出馆: ~{total_out}")
    print(f"  在馆人数: ~{total_in - total_out}")
    print("\n现在可以运行 python main.py 启动检测服务了！")


if __name__ == "__main__":
    main()
