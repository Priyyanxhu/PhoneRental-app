import os
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageColor

# Complete specification for all 23 new phones requested by the user
NEW_PHONES_SPECS = [
    # (1) Vivo X Series & Fold
    {
        "filename": "phone_vivo_x200t.png",
        "brand": "Vivo",
        "model": "Vivo X200T",
        "c1": "#F7F3F9",
        "c2": "#DED3EB",
        "wp": ["#2E1045", "#79339E", "#00B4D8"],
        "frame": "#282033",
        "metal": "#967BB6",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },
    {
        "filename": "phone_vivo_x300_fe.png",
        "brand": "Vivo",
        "model": "Vivo X300 FE",
        "c1": "#F4F6F1",
        "c2": "#D7DFCE",
        "wp": ["#1F2B1A", "#4A6B32", "#87C058"],
        "frame": "#232D1F",
        "metal": "#6D8B57",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },
    {
        "filename": "phone_vivo_x300_ultra.png",
        "brand": "Vivo",
        "model": "Vivo X300 Ultra",
        "c1": "#EEF8F4",
        "c2": "#CDECE0",
        "wp": ["#0A261E", "#165944", "#38EF7D"],
        "frame": "#13241C",
        "metal": "#2EA072",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 314
    },
    {
        "filename": "phone_vivo_x_fold6.png",
        "brand": "Vivo",
        "model": "Vivo X Fold6",
        "c1": "#EEF7F8",
        "c2": "#CEECF0",
        "wp": ["#0B2B36", "#146075", "#00F2FE"],
        "frame": "#112933",
        "metal": "#3995B0",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 332,
        "is_fold": True
    },

    # (2) Vivo V Series
    {
        "filename": "phone_vivo_v70.png",
        "brand": "Vivo",
        "model": "Vivo V70",
        "c1": "#FDF8EE",
        "c2": "#F9ECC8",
        "wp": ["#5E0F1A", "#D92027", "#FFD700"],
        "frame": "#3A1218",
        "metal": "#B83244",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_vivo_v70_elite.png",
        "brand": "Vivo",
        "model": "Vivo V70 Elite",
        "c1": "#FAF5EE",
        "c2": "#EBE0CF",
        "wp": ["#3B2A1E", "#8C6A4A", "#E0B589"],
        "frame": "#322822",
        "metal": "#B39274",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },
    {
        "filename": "phone_vivo_v70_fe.png",
        "brand": "Vivo",
        "model": "Vivo V70 FE",
        "c1": "#EFF5FA",
        "c2": "#D1E3F5",
        "wp": ["#1A103D", "#4B2E83", "#00C9FF"],
        "frame": "#1B263B",
        "metal": "#415A77",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_vivo_v80.png",
        "brand": "Vivo",
        "model": "Vivo V80",
        "c1": "#FDF3EC",
        "c2": "#F9DEC9",
        "wp": ["#1C2A44", "#2E5B88", "#FF8C42"],
        "frame": "#1A2536",
        "metal": "#4A729D",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },

    # (3) Vivo S Series
    {
        "filename": "phone_vivo_s2.png",
        "brand": "Vivo",
        "model": "Vivo S2",
        "c1": "#FAF4EC",
        "c2": "#ECE0CB",
        "wp": ["#0F2042", "#1D4ED8", "#93C5FD"],
        "frame": "#2E2218",
        "metal": "#9C7A5B",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_vivo_s2_fe.png",
        "brand": "Vivo",
        "model": "Vivo S2 FE",
        "c1": "#EFF8F4",
        "c2": "#D2ECE0",
        "wp": ["#122B1E", "#2D6A4F", "#74C69D"],
        "frame": "#1B3326",
        "metal": "#4D8C6C",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 308
    },

    # (4) Vivo T Series
    {
        "filename": "phone_vivo_t5.png",
        "brand": "Vivo",
        "model": "Vivo T5",
        "c1": "#F1F7F4",
        "c2": "#D7EADB",
        "wp": ["#292318", "#61533B", "#52B788"],
        "frame": "#242D28",
        "metal": "#658273",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_vivo_t5_pro_5g.png",
        "brand": "Vivo",
        "model": "Vivo T5 Pro 5G",
        "c1": "#EEF8FA",
        "c2": "#CCEBF2",
        "wp": ["#0B2538", "#115E8A", "#38BDF8"],
        "frame": "#182A38",
        "metal": "#4688B2",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },

    # (5) Oppo Reno 15 Series
    {
        "filename": "phone_oppo_reno15_pro_5g.png",
        "brand": "Oppo",
        "model": "Reno15 Pro 5G",
        "c1": "#FAF3EE",
        "c2": "#ECDDD0",
        "wp": ["#3D1E12", "#8B4513", "#FFD700"],
        "frame": "#362217",
        "metal": "#B58750",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },
    {
        "filename": "phone_oppo_reno15_pro_mini_5g.png",
        "brand": "Oppo",
        "model": "Reno15 Pro Mini 5G",
        "c1": "#EEF4FB",
        "c2": "#D1E1F7",
        "wp": ["#0F1E36", "#1E40AF", "#60A5FA"],
        "frame": "#17243B",
        "metal": "#466CA6",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 306
    },
    {
        "filename": "phone_oppo_reno15_5g.png",
        "brand": "Oppo",
        "model": "Reno15 5G",
        "c1": "#EFF6FA",
        "c2": "#D0E5F5",
        "wp": ["#0A2540", "#0077B6", "#00F5D4"],
        "frame": "#132A42",
        "metal": "#2E88C7",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_oppo_reno15c_5g.png",
        "brand": "Oppo",
        "model": "Reno15c 5G",
        "c1": "#FDF2F5",
        "c2": "#F8D5E0",
        "wp": ["#4A1228", "#B5179E", "#7209B7"],
        "frame": "#3B1A28",
        "metal": "#AA4A7A",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 308
    },

    # (6) Oppo Find X9 Series
    {
        "filename": "phone_oppo_find_x9s.png",
        "brand": "Oppo",
        "model": "Find X9s",
        "c1": "#F6F2F9",
        "c2": "#DFD2EC",
        "wp": ["#2B1B47", "#7B2CBF", "#F77F00"],
        "frame": "#2A1F3D",
        "metal": "#8863B8",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 314
    },
    {
        "filename": "phone_oppo_find_x9_ultra.png",
        "brand": "Oppo",
        "model": "Find X9 Ultra",
        "c1": "#FAF3EE",
        "c2": "#E8D5C2",
        "wp": ["#38180A", "#993D0F", "#FB8500"],
        "frame": "#301B12",
        "metal": "#A15D39",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 316
    },

    # (7) Oppo Reno 16 Series
    {
        "filename": "phone_oppo_reno16_5g.png",
        "brand": "Oppo",
        "model": "Reno16 5G",
        "c1": "#F5EEF8",
        "c2": "#DAC7E4",
        "wp": ["#240A34", "#5C1380", "#C77DFF"],
        "frame": "#261533",
        "metal": "#8848AB",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 312
    },
    {
        "filename": "phone_oppo_reno16c_5g.png",
        "brand": "Oppo",
        "model": "Reno16c 5G",
        "c1": "#F3EEF9",
        "c2": "#D8C8EC",
        "wp": ["#1A102E", "#472175", "#9D4EDD"],
        "frame": "#231738",
        "metal": "#6F42A1",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 308
    },

    # (8) Oppo F Series
    {
        "filename": "phone_oppo_f33_pro_5g.png",
        "brand": "Oppo",
        "model": "F33 Pro 5G",
        "c1": "#EFF7F4",
        "c2": "#D0ECE1",
        "wp": ["#0B2B20", "#1B5E45", "#52B788"],
        "frame": "#163327",
        "metal": "#3F8265",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    },
    {
        "filename": "phone_oppo_f33_5g.png",
        "brand": "Oppo",
        "model": "F33 5G",
        "c1": "#F1F7F4",
        "c2": "#D5EBDD",
        "wp": ["#0F291E", "#2D6A4F", "#B7E4C7"],
        "frame": "#1B3327",
        "metal": "#4D8064",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 308
    },

    # (9) Oppo A Series
    {
        "filename": "phone_oppo_a6_pro_5g.png",
        "brand": "Oppo",
        "model": "A6 Pro 5G",
        "c1": "#F8F3EC",
        "c2": "#E7DBC7",
        "wp": ["#362215", "#7F4F24", "#DDA15E"],
        "frame": "#33241A",
        "metal": "#A6794B",
        "time": "10:08",
        "date": "Sun, Nov 15",
        "width": 310
    }
]

def render_photorealistic_phone(spec, output_dir):
    canvas_size = 800
    phone_h = 650
    phone_w = spec.get("width", 312)
    corner_r = 44 if not spec.get("is_fold") else 32
    bezel = 6
    scale = 2  # Super-sample for ultra sharp subpixel rendering

    c1_hex = spec["c1"]
    c2_hex = spec["c2"]
    wallpaper_palette = spec["wp"]
    frame_color = spec["frame"]
    accent_metal = spec["metal"]
    time_str = spec.get("time", "10:08")
    date_str = spec.get("date", "Sun, Nov 15")

    # 1. Studio Radial Backdrop (800x800)
    c1 = ImageColor.getrgb(c1_hex)
    c2 = ImageColor.getrgb(c2_hex)
    res = 120
    base_bg = Image.new("RGB", (res, res))
    pixels = base_bg.load()
    cx, cy = res / 2, res * 0.44
    max_dist = math.sqrt(cx**2 + cy**2)
    for y in range(res):
        for x in range(res):
            dist = math.sqrt((x - cx)**2 + (y - cy)**2)
            t = min(1.0, (dist / (max_dist * 0.88))**1.3)
            r = int(c1[0] * (1 - t) + c2[0] * t)
            g = int(c1[1] * (1 - t) + c2[1] * t)
            b = int(c1[2] * (1 - t) + c2[2] * t)
            pixels[x, y] = (r, g, b)
    backdrop = base_bg.resize((canvas_size, canvas_size), Image.Resampling.BICUBIC).convert("RGBA")

    # 2. Realistic Ground Shadow
    shadow = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    s_draw = ImageDraw.Draw(shadow)
    sh_cx = canvas_size // 2
    sh_by = (canvas_size + phone_h) // 2 - 4
    sh_w = int(phone_w * 0.82)
    sh_h = int(phone_h * 0.048)
    s_draw.ellipse(
        [sh_cx - sh_w // 2, sh_by - sh_h // 2, sh_cx + sh_w // 2, sh_by + sh_h // 2],
        fill=(15, 20, 35, 65)
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=18))
    canvas = Image.alpha_composite(backdrop, shadow)

    # 3. Phone Chassis at 2x Scale
    pw, ph = phone_w * scale, phone_h * scale
    pr = corner_r * scale
    pb = bezel * scale

    phone_im = Image.new("RGBA", (pw + 40, ph + 40), (0, 0, 0, 0))
    p_draw = ImageDraw.Draw(phone_im)
    fx0, fy0 = 20, 20
    fx1, fy1 = fx0 + pw, fy0 + ph

    # Buttons
    p_draw.rounded_rectangle([fx1 - 1, fy0 + int(ph * 0.28), fx1 + 6, fy0 + int(ph * 0.38)], radius=3*scale, fill=accent_metal)
    p_draw.rounded_rectangle([fx0 - 6, fy0 + int(ph * 0.24), fx0 + 1, fy0 + int(ph * 0.35)], radius=3*scale, fill=accent_metal)
    p_draw.rounded_rectangle([fx0 - 6, fy0 + int(ph * 0.38), fx0 + 1, fy0 + int(ph * 0.49)], radius=3*scale, fill=accent_metal)

    # Outer Metal Bevel and Chassis
    p_draw.rounded_rectangle([fx0, fy0, fx1, fy1], radius=pr, fill=accent_metal)
    p_draw.rounded_rectangle([fx0 + 2, fy0 + 2, fx1 - 2, fy1 - 2], radius=pr - 2, fill=frame_color)
    p_draw.rounded_rectangle([fx0 + pb, fy0 + pb, fx1 - pb, fy1 - pb], radius=pr - pb + 2, fill=(6, 8, 12, 255))

    # Fold Hinge indicator if foldable
    if spec.get("is_fold"):
        p_draw.rectangle([fx0 - 3, fy0 + int(ph * 0.08), fx0 + 2, fy1 - int(ph * 0.08)], fill=accent_metal)

    # 4. Active Screen (SCREEN ON!)
    sw = pw - 2 * pb - 4
    sh = ph - 2 * pb - 4
    sr = pr - pb

    wp_w, wp_h = sw // 2, sh // 2
    y_coords, x_coords = np.mgrid[0:wp_h, 0:wp_w]
    x_norm = x_coords / float(wp_w)
    y_norm = y_coords / float(wp_h)

    c_a, c_b, c_c = [ImageColor.getrgb(c) for c in wallpaper_palette]
    # Organic sine waves with device specific phase
    wave1 = np.sin(x_norm * 3.4 + y_norm * 2.5 + float(hash(spec['model']) % 10) * 0.3) * 0.5 + 0.5
    wave2 = np.cos(x_norm * 2.2 - y_norm * 3.6 + 1.1) * 0.5 + 0.5
    t1 = np.clip(wave1 * 0.65 + wave2 * 0.35, 0, 1)[:, :, None]
    t2 = np.clip(y_norm * 0.6 + wave2 * 0.4, 0, 1)[:, :, None]

    arr_a = np.array(c_a, dtype=float)
    arr_b = np.array(c_b, dtype=float)
    arr_c = np.array(c_c, dtype=float)

    wp_rgb = (1.0 - t1) * arr_a + t1 * ((1.0 - t2) * arr_b + t2 * arr_c)
    wp_rgb = np.clip(wp_rgb, 0, 255).astype(np.uint8)

    wp_img = Image.fromarray(wp_rgb).resize((sw, sh), Image.Resampling.BICUBIC)
    screen_draw = ImageDraw.Draw(wp_img)

    # Load high-res system font
    font_clock = None
    font_sub = None
    font_status = None
    font_path = "C:/Windows/Fonts/segoeuib.ttf"
    if not os.path.exists(font_path):
        font_path = "C:/Windows/Fonts/arialbd.ttf"
    if os.path.exists(font_path):
        try:
            font_clock = ImageFont.truetype(font_path, 42 * scale)
            font_sub = ImageFont.truetype(font_path, 13 * scale)
            font_status = ImageFont.truetype(font_path, 11 * scale)
        except Exception:
            pass

    # Punch Hole Front Camera
    cam_x = sw // 2
    cam_y = int(sh * 0.038)
    cam_r = 8 * scale
    screen_draw.ellipse([cam_x - cam_r, cam_y - cam_r, cam_x + cam_r, cam_y + cam_r], fill=(10, 12, 16))
    screen_draw.ellipse([cam_x - cam_r + 2, cam_y - cam_r + 2, cam_x + cam_r - 2, cam_y + cam_r - 2], fill=(22, 28, 40))
    screen_draw.ellipse([cam_x - 2, cam_y - 2, cam_x + 2, cam_y + 2], fill=(60, 140, 255))

    # Status Bar
    # Time (Top Left)
    screen_draw.text((int(sw * 0.08), int(sh * 0.026)), time_str, fill=(255, 255, 255, 240), font=font_status)
    # Signal Bars & 5G & Battery (Top Right)
    screen_draw.text((int(sw * 0.72), int(sh * 0.026)), "5G  100%", fill=(255, 255, 255, 240), font=font_status)

    # Lockscreen Digital Clock (Center Active Screen)
    clk_y = int(sh * 0.16)
    # Clock with soft drop shadow
    screen_draw.text((sw // 2, clk_y), time_str, fill=(0, 0, 0, 90), font=font_clock, anchor="mm")
    screen_draw.text((sw // 2, clk_y - 2), time_str, fill=(255, 255, 255, 255), font=font_clock, anchor="mm")

    # Date
    screen_draw.text((sw // 2, clk_y + 28 * scale), date_str, fill=(255, 255, 255, 215), font=font_sub, anchor="mm")

    # Bottom Swipe Bar
    bar_w = int(sw * 0.36)
    bar_y = int(sh * 0.965)
    screen_draw.rounded_rectangle(
        [sw // 2 - bar_w // 2, bar_y, sw // 2 + bar_w // 2, bar_y + 4 * scale],
        radius=3 * scale,
        fill=(255, 255, 255, 190)
    )

    # Diagonal Premium Glass Sheen
    sheen = Image.new("RGBA", (sw, sh), (0, 0, 0, 0))
    sh_draw = ImageDraw.Draw(sheen)
    poly = [(0, 0), (sw, 0), (0, int(sh * 0.65))]
    sh_draw.polygon(poly, fill=(255, 255, 255, 24))
    poly2 = [(int(sw * 0.25), 0), (sw, 0), (0, int(sh * 0.42))]
    sh_draw.polygon(poly2, fill=(255, 255, 255, 14))
    sheen = sheen.filter(ImageFilter.GaussianBlur(radius=8 * scale))
    wp_img = Image.alpha_composite(wp_img.convert("RGBA"), sheen)

    # Mask screen to rounded corners
    screen_mask = Image.new("L", (sw, sh), 0)
    m_draw = ImageDraw.Draw(screen_mask)
    m_draw.rounded_rectangle([0, 0, sw, sh], radius=sr, fill=255)

    # Paste onto phone
    sx0 = fx0 + pb + 2
    sy0 = fy0 + pb + 2
    phone_im.paste(wp_img, (sx0, sy0), screen_mask)

    # Top Speaker Slit
    spk_w = 38 * scale
    p_draw.rounded_rectangle(
        [(fx0 + fx1) // 2 - spk_w // 2, fy0 + pb - 3, (fx0 + fx1) // 2 + spk_w // 2, fy0 + pb - 1],
        radius=2,
        fill=(30, 32, 38)
    )

    # Scale back to 1x with Lanczos anti-aliasing
    phone_1x = phone_im.resize((phone_w + 20, phone_h + 20), Image.Resampling.LANCZOS)

    # Paste phone centered on 800x800 canvas
    pos_x = (canvas_size - (phone_w + 20)) // 2
    pos_y = (canvas_size - (phone_h + 20)) // 2
    canvas.paste(phone_1x, (pos_x, pos_y), phone_1x)

    out_file = os.path.join(output_dir, spec["filename"])
    canvas.save(out_file, format="PNG", optimize=True)
    print(f"✓ Rendered {spec['model']} -> {spec['filename']} (800x800, Screen ON, Backdrop {c1_hex}->{c2_hex})")

def main():
    out_dir = r"backend/public/images/phones"
    os.makedirs(out_dir, exist_ok=True)
    print(f"Starting photorealistic front-view render for {len(NEW_PHONES_SPECS)} new smartphones...")
    for spec in NEW_PHONES_SPECS:
        render_photorealistic_phone(spec, out_dir)
    print(f"\nAll {len(NEW_PHONES_SPECS)} smartphones generated with screens ON, clean front view, zero humans, and distinct backdrops!")

if __name__ == "__main__":
    main()

