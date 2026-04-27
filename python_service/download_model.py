"""
下载 YOLOv8 模型权重文件
自动尝试多个国内镜像源，解决 GitHub 无法访问的问题
"""

import os
import sys

# 模型保存路径（与 config.py 一致）
SAVE_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "yolov8n.pt")

# 多个下载源（按优先级排列）
DOWNLOAD_URLS = [
    # 方案1：GitHub 官方（直连，适合有代理的环境）
    "https://github.com/ultralytics/assets/releases/download/v8.4.0/yolov8n.pt",
    # 方案2：镜像站 ghproxy
    "https://ghproxy.net/https://github.com/ultralytics/assets/releases/download/v8.4.0/yolov8n.pt",
    # 方案3：镜像站 ghfast
    "https://githubfast.com/ultralytics/assets/releases/download/v8.4.0/yolov8n.pt",
    # 方案4：镜像站 kkgithub
    "https://hub.kkgithub.com/ultralytics/assets/releases/download/v8.4.0/yolov8n.pt",
]


def download_file(url, save_path):
    """使用 urllib 下载文件，显示进度"""
    import urllib.request
    import time

    try:
        print(f"正在尝试: {url[:60]}...")

        req = urllib.request.Request(url, headers={
            "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
        })

        with urllib.request.urlopen(req, timeout=60) as response:
            total = int(response.headers.get("content-length", 0))
            downloaded = 0
            chunk_size = 8192

            with open(save_path, "wb") as f:
                while True:
                    chunk = response.read(chunk_size)
                    if not chunk:
                        break
                    f.write(chunk)
                    downloaded += len(chunk)

                    # 显示进度
                    if total > 0:
                        pct = downloaded / total * 100
                        bar = "=" * int(pct // 5) + " " * (20 - int(pct // 5))
                        sys.stdout.write(f"\r  [{bar}] {pct:.1f}% ({downloaded//1024}KB/{total//1024}KB)")
                        sys.stdout.flush()

            print()
            return True
    except Exception as e:
        print(f"  ✗ 失败: {type(e).__name__}")
        return False


def main():
    # 如果文件已存在，检查是否有效
    if os.path.exists(SAVE_PATH):
        size_mb = os.path.getsize(SAVE_PATH) / 1024 / 1024
        if size_mb > 5:  # yolov8n.pt 约 6.2MB
            print(f"模型文件已存在: {SAVE_PATH} ({size_mb:.1f}MB)")
            print("无需重复下载。")
            return
        else:
            print(f"模型文件不完整 ({size_mb:.1f}MB)，重新下载...")

    print("=" * 50)
    print("下载 YOLOv8n 模型权重文件")
    print(f"大小: ~6.2MB")
    print(f"保存到: {SAVE_PATH}")
    print("=" * 50)
    print()

    for url in DOWNLOAD_URLS:
        if download_file(url, SAVE_PATH):
            size_mb = os.path.getsize(SAVE_PATH) / 1024 / 1024
            print(f"\n✓ 下载完成! ({size_mb:.1f}MB)")
            print("现在可以正常启动 python main.py 了。")
            return
        print()

    # 所有源都失败
    print("=" * 50)
    print("所有下载源均失败，请尝试以下方案：")
    print("1. 开启 VPN/代理后重新运行此脚本")
    print("2. 手动下载 yolov8n.pt（约6MB）放到 python_service/ 目录下")
    print("   下载链接: https://github.com/ultralytics/assets/releases/download/v8.4.0/yolov8n.pt")
    print("3. 或用手机热点（可能不同运营商网络策略不同）")
    print("=" * 50)


if __name__ == "__main__":
    main()
