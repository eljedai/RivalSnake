#!/usr/bin/env python3

import os
import random

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "source", "hero.png")
FONT_DISPLAY = os.path.join(ROOT, "app", "src", "main", "res", "font", "bebas_neue.ttf")
FONT_COND = os.path.join(ROOT, "app", "src", "main", "res", "font", "barlow_condensed_semibold.ttf")
OUT = os.path.join(ROOT, "docs", "banner.png")

W, H = 1280, 640

def main():
    hero = Image.open(SRC).convert("RGB")

    crop_top = int(hero.height * 0.30)
    crop_h = int(hero.width * H / W)
    crop_top = min(crop_top, hero.height - crop_h)
    band = hero.crop((0, crop_top, hero.width, crop_top + crop_h)).resize((W, H), Image.LANCZOS)

    dark = Image.new("RGBA", (W, H), (2, 9, 7, 0))
    px = dark.load()
    for x in range(W):
        t = x / W

        alpha = int(238 * max(0.0, 1.0 - t * 1.55) ** 1.25 + 24)
        for y in range(H):
            px[x, y] = (3, 13, 10, min(255, alpha))
    img = Image.alpha_composite(band.convert("RGBA"), dark)

    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-140, 240, 520, 760), fill=(20, 230, 155, 52))
    glow = glow.filter(ImageFilter.GaussianBlur(120))
    img = Image.alpha_composite(img, glow)

    frame = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    fd = ImageDraw.Draw(frame)
    fd.rounded_rectangle((3, 3, W - 4, H - 4), radius=26, outline=(255, 255, 255, 34), width=2)
    img = Image.alpha_composite(img, frame)

    d = ImageDraw.Draw(img)
    f_big = ImageFont.truetype(FONT_DISPLAY, 166)
    f_snake = ImageFont.truetype(FONT_DISPLAY, 176)
    f_sub = ImageFont.truetype(FONT_COND, 30)
    f_small = ImageFont.truetype(FONT_COND, 25)
    f_tag = ImageFont.truetype(FONT_COND, 28)

    d.line((72, 76, 118, 76), fill=(25, 230, 160, 255), width=3)
    d.text((132, 59), "DUELO DE SERPIENTES  ·  1 VS 1", font=f_small, fill=(233, 247, 240, 225))

    d.text((62, 128), "RIVALS", font=f_big, fill=(233, 247, 240, 255))
    d.text((66, 262), "SNAKE", font=f_snake, fill=(140, 255, 211, 255))

    d.line((74, 460, 590, 460), fill=(255, 200, 87, 190), width=2)
    d.text((72, 478), "ENCERRA A TU RIVAL. SU COLA ES TU TRAMPA.", font=f_sub, fill=(233, 247, 240, 245))
    d.text((72, 520), "TU CUERPO NO TE DAÑA A TI · ES LETAL PARA EL BOT", font=f_tag, fill=(157, 185, 173, 235))

    bx, by = W - 200, 52
    d.rounded_rectangle((bx, by, bx + 140, by + 46), radius=23, fill=(255, 200, 87, 240))
    tw = d.textlength("GRATIS", font=f_small)
    d.text((bx + (140 - tw) / 2, by + 8), "GRATIS", font=f_small, fill=(3, 11, 8, 255))

    img.convert("RGB").save(OUT, optimize=True)
    print("banner:", OUT, img.size, round(os.path.getsize(OUT) / 1024), "KB")

if __name__ == "__main__":
    main()
