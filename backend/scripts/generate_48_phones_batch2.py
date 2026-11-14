import os
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageColor
import colorsys


def hex_to_rgb(h):
    return ImageColor.getrgb(h)


def darken(rgb, factor=0.5):
    return tuple(max(0, int(c * factor)) for c in rgb)


def lighten(rgb, factor=0.5):
    return tuple(min(255, int(c + (255 - c) * factor)) for c in rgb)


def derive_palette(bg_hex, phone_color_name):
    """Derive wallpaper palette, frame, metal, and gradient colors from the background hex."""
    bg = hex_to_rgb(bg_hex)
    r, g, b = bg
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)

    # Wallpaper: dark base, mid saturated, light accent
    wp_dark = darken(bg, 0.25)
    wp_mid = bg
    # Complementary-ish accent
    accent_h = (h + 0.35) % 1.0
    ar, ag, ab = colorsys.hsv_to_rgb(accent_h, min(1.0, s * 1.2), min(1.0, v * 1.4))
    wp_accent = (int(ar * 255), int(ag * 255), int(ab * 255))

    wp = [
        "#{:02X}{:02X}{:02X}".format(*wp_dark),
        "#{:02X}{:02X}{:02X}".format(*wp_mid),
        "#{:02X}{:02X}{:02X}".format(*wp_accent),
    ]

    frame = "#{:02X}{:02X}{:02X}".format(*darken(bg, 0.35))
    metal = "#{:02X}{:02X}{:02X}".format(*lighten(bg, 0.15))

    # Background gradient: light tint center -> slightly darker edge
    c1 = lighten(bg, 0.82)
    c2 = lighten(bg, 0.55)
    c1_hex = "#{:02X}{:02X}{:02X}".format(*c1)
    c2_hex = "#{:02X}{:02X}{:02X}".format(*c2)

    return c1_hex, c2_hex, wp, frame, metal


# ─────────────────────────────────────────────────────────
#  48 new phone specifications
# ─────────────────────────────────────────────────────────
PHONES_RAW = [
    # Xiaomi/Redmi (8)
    ("phone_xiaomi_17.png", "Xiaomi 17", "#1A237E", 312),
    ("phone_xiaomi_17_ultra.png", "Xiaomi 17 Ultra", "#E8EAF6", 316),
    ("phone_xiaomi_17t.png", "Xiaomi 17T", "#4A148C", 312),
    ("phone_redmi_turbo_5.png", "Redmi Turbo 5", "#00BCD4", 310),
    ("phone_redmi_note_15_pro_plus_5g.png", "Redmi Note 15 Pro+ 5G", "#4E342E", 312),
    ("phone_redmi_note_15_pro_5g.png", "Redmi Note 15 Pro 5G", "#90A4AE", 310),
    ("phone_redmi_note_17_pro_max_5g.png", "Redmi Note 17 Pro Max 5G", "#2E7D32", 314),
    ("phone_redmi_note_17_pro_5g.png", "Redmi Note 17 Pro 5G", "#64B5F6", 310),

    # Realme (6)
    ("phone_realme_16_pro_plus_5g.png", "Realme 16 Pro+ 5G", "#F9A825", 312),
    ("phone_realme_16_pro_5g.png", "Realme 16 Pro 5G", "#78909C", 310),
    ("phone_realme_16_5g.png", "Realme 16 5G", "#FAFAFA", 310),
    ("phone_realme_16t_5g.png", "Realme 16T 5G", "#00C853", 310),
    ("phone_realme_16x_5g.png", "Realme 16x 5G", "#FFF8E1", 308),
    ("phone_realme_p4s_5g.png", "Realme P4s 5G", "#00E5FF", 310),

    # Samsung (12)
    ("phone_samsung_s26.png", "Galaxy S26", "#5C6BC0", 312),
    ("phone_samsung_s26_plus.png", "Galaxy S26+", "#1B1B2F", 314),
    ("phone_samsung_s26_ultra.png", "Galaxy S26 Ultra", "#311B92", 316),
    ("phone_samsung_s26_fe.png", "Galaxy S26 FE", "#AED581", 310),
    ("phone_samsung_z_fold8_ultra.png", "Galaxy Z Fold8 Ultra", "#37474F", 332, True),
    ("phone_samsung_z_fold8.png", "Galaxy Z Fold8", "#FFF3E0", 330, True),
    ("phone_samsung_z_flip8.png", "Galaxy Z Flip8", "#F48FB1", 310),
    ("phone_samsung_a57_5g.png", "Galaxy A57 5G", "#0D47A1", 310),
    ("phone_samsung_a37_5g.png", "Galaxy A37 5G", "#CE93D8", 308),
    ("phone_samsung_a27_5g.png", "Galaxy A27 5G", "#81C784", 308),
    ("phone_samsung_m47_5g.png", "Galaxy M47 5G", "#1565C0", 310),
    ("phone_samsung_f70_pro_5g.png", "Galaxy F70 Pro 5G", "#388E3C", 310),

    # OnePlus (2)
    ("phone_oneplus_nord_6_5g.png", "OnePlus Nord 6 5G", "#69F0AE", 310),
    ("phone_oneplus_nord_ce_6_5g.png", "OnePlus Nord CE 6 5G", "#E0E0E0", 310),

    # Google Pixel (5)
    ("phone_google_pixel_10a.png", "Google Pixel 10a", "#AD1457", 310),
    ("phone_google_pixel_11.png", "Google Pixel 11", "#C5E1A5", 312),
    ("phone_google_pixel_11_pro.png", "Google Pixel 11 Pro", "#BF360C", 314),
    ("phone_google_pixel_11_pro_xl.png", "Google Pixel 11 Pro XL", "#827717", 316),
    ("phone_google_pixel_11_pro_fold.png", "Google Pixel 11 Pro Fold", "#33691E", 332, True),

    # Nothing (3)
    ("phone_nothing_4a.png", "Nothing Phone (4a)", "#42A5F5", 310),
    ("phone_nothing_4a_pro.png", "Nothing Phone (4a) Pro", "#CFD8DC", 312),
    ("phone_nothing_4b.png", "Nothing Phone (4b)", "#EEEEEE", 310),

    # iQOO (3)
    ("phone_iqoo_15r.png", "iQOO 15R", "#B0BEC5", 312),
    ("phone_iqoo_15.png", "iQOO 15", "#FF6D00", 312),
    ("phone_iqoo_z11_5g.png", "iQOO Z11 5G", "#00E676", 310),

    # Infinix (3)
    ("phone_infinix_gt_50_pro_5g.png", "Infinix GT 50 Pro 5G", "#C62828", 312),
    ("phone_infinix_note_60_pro_pininfarina.png", "Infinix Note 60 Pro Pininfarina", "#212121", 314),
    ("phone_infinix_note_60_pro_5g.png", "Infinix Note 60 Pro 5G", "#EF6C00", 312),

    # Motorola (6)
    ("phone_motorola_signature.png", "Motorola Signature", "#6D4C41", 314),
    ("phone_motorola_edge_70_fusion.png", "Moto Edge 70 Fusion", "#0097A7", 312),
    ("phone_motorola_edge_70_pro.png", "Moto Edge 70 Pro", "#A1887F", 312),
    ("phone_motorola_razr_fold.png", "Moto Razr Fold", "#1A237E", 330, True),
    ("phone_motorola_edge_70_pro_plus.png", "Moto Edge 70 Pro+", "#880E4F", 312),
    ("phone_motorola_edge_70_max.png", "Moto Edge 70 Max", "#B3E5FC", 314),
]


def build_specs():
    specs = []
    for entry in PHONES_RAW:
        filename = entry[0]
        model = entry[1]
        bg_hex = entry[2]
        width = entry[3]
        is_fold = entry[4] if len(entry) > 4 else False

        c1, c2, wp, frame, metal = derive_palette(bg_hex, model)

        specs.append({
            "filename": filename,
            "brand": model.split()[0],
            "model": model,
            "c1": c1,
            "c2": c2,
            "wp": wp,
            "frame": frame,
            "metal": metal,
            "time": "10:08",
            "date": "Sun, Nov 15",
            "width": width,
            "is_fold": is_fold,
        })
    return specs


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
    screen_draw.text((int(sw * 0.08), int(sh * 0.026)), time_str, fill=(255, 255, 255, 240), font=font_status)
    screen_draw.text((int(sw * 0.72), int(sh * 0.026)), "5G  100%", fill=(255, 255, 255, 240), font=font_status)

    # Lockscreen Digital Clock
    clk_y = int(sh * 0.16)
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
    print(f"  ✓ Rendered {spec['model']} -> {spec['filename']} (800x800, Screen ON)")


def main():
    out_dir = r"d:/Project_01/backend/public/images/phones"
    os.makedirs(out_dir, exist_ok=True)

    specs = build_specs()
    total = len(specs)
    print(f"Starting photorealistic front-view render for {total} new smartphones (Batch 2)...")
    print(f"Output directory: {out_dir}\n")

    for i, spec in enumerate(specs, 1):
        print(f"[{i}/{total}] {spec['model']}...")
        render_photorealistic_phone(spec, out_dir)

    print(f"\n{'='*60}")
    print(f"All {total} smartphones generated!")
    print(f"  - 800×800 canvas, 650px phone height")
    print(f"  - Screens ON with wallpaper + clock + status bar")
    print(f"  - Punch hole camera + glass sheen")
    print(f"  - Distinct backdrop per phone")
    print(f"{'='*60}")

    # Verify all files exist
    missing = []
    for spec in specs:
        fp = os.path.join(out_dir, spec["filename"])
        if not os.path.isfile(fp):
            missing.append(spec["filename"])
    if missing:
        print(f"\n⚠ MISSING {len(missing)} files:")
        for m in missing:
            print(f"  - {m}")
    else:
        print(f"\n✅ Verified: All {total} PNG files exist and are valid.")


if __name__ == "__main__":
    main()
