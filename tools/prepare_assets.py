#!/usr/bin/env python3

import os
from collections import deque

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "source")
RES = os.path.join(ROOT, "app", "src", "main", "res")
NODPI = os.path.join(RES, "drawable-nodpi")
os.makedirs(NODPI, exist_ok=True)
os.makedirs(os.path.join(RES, "mipmap-anydpi-v26"), exist_ok=True)

def cutout_white(path, crop_box):
    img = Image.open(path).convert("RGB")
    img = img.crop(crop_box)
    arr = np.asarray(img).astype(np.float32)
    h, w, _ = arr.shape
    mx = arr.max(axis=2)
    mn = arr.min(axis=2)

    candidate = (mn > 222) & ((mx - mn) < 28)
    bg = np.zeros((h, w), dtype=bool)
    dq = deque()
    for x in range(w):
        for y in (0, h - 1):
            if candidate[y, x] and not bg[y, x]:
                bg[y, x] = True
                dq.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if candidate[y, x] and not bg[y, x]:
                bg[y, x] = True
                dq.append((y, x))
    while dq:
        y, x = dq.popleft()
        for ny, nx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1)):
            if 0 <= ny < h and 0 <= nx < w and candidate[ny, nx] and not bg[ny, nx]:
                bg[ny, nx] = True
                dq.append((ny, nx))

    bg_img = Image.fromarray((bg * 255).astype(np.uint8))

    expanded = bg_img.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.GaussianBlur(1.1))
    bg_soft = np.asarray(expanded).astype(np.float32) / 255.0
    alpha = np.clip(1.0 - bg_soft * 1.12, 0.0, 1.0)

    alpha[bg] = 0.0

    rgba = np.dstack([arr, alpha * 255.0]).astype(np.uint8)
    out = Image.fromarray(rgba, "RGBA")

    bbox = out.getbbox()
    if bbox:
        pad = 4
        bbox = (max(0, bbox[0] - pad), max(0, bbox[1] - pad),
                min(out.width, bbox[2] + pad), min(out.height, bbox[3] + pad))
        out = out.crop(bbox)
    return out

def save_head(src_name, crop_box, out_name, target_height=768):
    path = os.path.join(SRC, src_name)
    head = cutout_white(path, crop_box)
    if head.height > target_height:
        ratio = target_height / head.height
        head = head.resize((round(head.width * ratio), target_height), Image.LANCZOS)
    out = os.path.join(NODPI, out_name)
    head.save(out, optimize=True)
    print("sprite", out_name, head.size, round(os.path.getsize(out) / 1024), "KB")
    return head

def save_webp(src_name, out_name, size=None, quality=84):
    path = os.path.join(SRC, src_name)
    img = Image.open(path).convert("RGB")
    if size:
        img = img.resize(size, Image.LANCZOS)
    out = os.path.join(NODPI, out_name)
    img.save(out, "WEBP", quality=quality, method=6)
    print("bg", out_name, img.size, round(os.path.getsize(out) / 1024), "KB")

def make_icon(emerald):

    size = 432
    LAYER_DIR = os.path.join(RES, "drawable-xxxhdpi")
    os.makedirs(LAYER_DIR, exist_ok=True)
    fg = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    center = (size / 2, size / 2)

    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    d = np.sqrt((xx - center[0]) ** 2 + (yy - center[1]) ** 2)
    aura = np.clip(1 - d / 168.0, 0, 1) ** 2.1
    arr = np.zeros((size, size, 4), dtype=np.uint8)
    arr[..., 0] = 28
    arr[..., 1] = 230
    arr[..., 2] = 165
    arr[..., 3] = np.clip(aura * 150, 0, 255).astype(np.uint8)
    fg = Image.fromarray(arr, "RGBA")

    dsh = ImageDraw.Draw(fg)
    ring_box = (68, 68, size - 68, size - 68)
    dsh.arc(ring_box, start=118, end=382, fill=(25, 230, 160, 235), width=7)
    dsh.arc(ring_box, start=382, end=470, fill=(255, 200, 87, 245), width=7)
    dsh.arc(ring_box, start=470, end=486, fill=(25, 230, 160, 235), width=7)

    shadow = Image.new("RGBA", fg.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.ellipse((120, 210, 312, 366), fill=(0, 0, 0, 150))
    shadow = shadow.filter(ImageFilter.GaussianBlur(22))
    fg.alpha_composite(shadow)

    face = emerald.copy()
    fa = np.asarray(face).astype(np.float32).copy()
    fade_px = int(face.height * 0.20)
    ramp = np.linspace(1.0, 0.0, fade_px)[:, None]
    fa[-fade_px:, :, 3] *= ramp
    face = Image.fromarray(np.clip(fa, 0, 255).astype(np.uint8), "RGBA")
    target_h = 272
    ratio = target_h / face.height
    face = face.resize((round(face.width * ratio), target_h), Image.LANCZOS)
    fx = (size - face.width) // 2
    fy = (size - face.height) // 2 + 4
    fg.alpha_composite(face, (fx, fy))
    fg.save(os.path.join(LAYER_DIR, "ic_launcher_fg.png"), optimize=True)

    top = np.array([7, 28, 22], dtype=np.float32)
    bottom = np.array([2, 7, 6], dtype=np.float32)
    t = (yy / size)[..., None]
    base = top * (1 - t) + bottom * t
    glow = np.clip(1 - d / (size * 0.62), 0, 1) ** 2
    bgc = base + glow[..., None] * np.array([6, 62, 46], dtype=np.float32)
    bgc += np.random.default_rng(7).normal(0, 1.6, (size, size, 1))
    bg = Image.fromarray(np.clip(bgc, 0, 255).astype(np.uint8), "RGB")
    bg.save(os.path.join(LAYER_DIR, "ic_launcher_bg.png"), optimize=True)

    full = bg.convert("RGBA")
    full.alpha_composite(fg)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=92, fill=255)
    rounded = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    rounded.paste(full, (0, 0), mask)
    rounded.save(os.path.join(NODPI, "app_icon_preview.png"), optimize=True)
    for density, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        folder = os.path.join(RES, "mipmap-" + density)
        os.makedirs(folder, exist_ok=True)
        rounded.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher.png"))
        roundmask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(roundmask).ellipse((0, 0, size - 1, size - 1), fill=255)
        rc = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        rc.paste(full, (0, 0), roundmask)
        rc.resize((px, px), Image.LANCZOS).save(os.path.join(folder, "ic_launcher_round.png"))
    print("icon ok")

def main():
    emerald = save_head(
        "emerald.png", (295, 40, 735, 690), "head_emerald.png", target_height=780
    )
    save_head("ruby.png", (295, 40, 735, 700), "head_ruby.png", target_height=780)
    save_webp("hero.png", "hero_menu.webp", size=(768, 1368), quality=86)
    save_webp("arena.png", "arena_bg.webp", size=(768, 1368), quality=82)
    make_icon(emerald)

if __name__ == "__main__":
    main()
