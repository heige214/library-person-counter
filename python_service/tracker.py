"""
简易质心跟踪器
基于检测框质心之间的欧氏距离进行帧间目标匹配，
无需额外安装 deep-sort 等复杂跟踪库。
"""

import numpy as np
from collections import OrderedDict


class CentroidTracker:
    """基于质心距离的简易多目标跟踪器"""

    def __init__(self, max_distance=80, max_skip=15):
        """
        :param max_distance: 同一目标在两帧之间的最大允许位移（像素）
        :param max_skip:     目标丢失后最多保留多少帧，超过则删除轨迹
        """
        self.next_id = 0
        self.tracks = OrderedDict()         # track_id -> {centroids, bbox, skipped}
        self.max_distance = max_distance
        self.max_skip = max_skip

    def update(self, detections):
        """
        使用当前帧的检测结果更新跟踪状态

        :param detections: list of (x1, y1, x2, y2, conf)
        :return: list of (track_id, centroid, bbox)
        """
        n_det = len(detections)

        # ---------- 1. 计算当前帧所有检测框的质心 ----------
        curr_centroids = []
        curr_bboxes = []
        for det in detections:
            x1, y1, x2, y2, conf = det
            cx = int((x1 + x2) / 2)
            cy = int((y1 + y2) / 2)
            curr_centroids.append((cx, cy))
            curr_bboxes.append((int(x1), int(y1), int(x2), int(y2)))

        # ---------- 2. 没有已有轨迹 → 全部初始化为新轨迹 ----------
        if len(self.tracks) == 0:
            for i in range(n_det):
                self.tracks[self.next_id] = {
                    "centroids": [curr_centroids[i]],
                    "bbox": curr_bboxes[i],
                    "skipped": 0,
                }
                self.next_id += 1
            return [
                (tid, t["centroids"][-1], t["bbox"])
                for tid, t in self.tracks.items()
            ]

        # ---------- 3. 贪心匹配（Greedy Matching） ----------
        track_ids = list(self.tracks.keys())
        prev_centroids = [self.tracks[tid]["centroids"][-1] for tid in track_ids]

        matched_idx = set()   # 当前帧已匹配的检测索引
        matched_tid = set()   # 已匹配的轨迹 ID
        result = []

        for i, tid in enumerate(track_ids):
            best_dist = self.max_distance
            best_j = -1
            px, py = prev_centroids[i]

            for j, (cx, cy) in enumerate(curr_centroids):
                if j in matched_idx:
                    continue
                dist = np.sqrt((px - cx) ** 2 + (py - cy) ** 2)
                if dist < best_dist:
                    best_dist = dist
                    best_j = j

            if best_j >= 0:
                matched_idx.add(best_j)
                matched_tid.add(tid)
                self.tracks[tid]["centroids"].append(curr_centroids[best_j])
                self.tracks[tid]["bbox"] = curr_bboxes[best_j]
                self.tracks[tid]["skipped"] = 0
                result.append((tid, curr_centroids[best_j], curr_bboxes[best_j]))

        # ---------- 4. 未匹配的检测 → 新建轨迹 ----------
        for j in range(n_det):
            if j not in matched_idx:
                self.tracks[self.next_id] = {
                    "centroids": [curr_centroids[j]],
                    "bbox": curr_bboxes[j],
                    "skipped": 0,
                }
                result.append((self.next_id, curr_centroids[j], curr_bboxes[j]))
                self.next_id += 1

        # ---------- 5. 未匹配的旧轨迹 → 累加丢失计数 ----------
        for tid in track_ids:
            if tid not in matched_tid:
                self.tracks[tid]["skipped"] += 1
                if self.tracks[tid]["skipped"] > self.max_skip:
                    del self.tracks[tid]

        return result
