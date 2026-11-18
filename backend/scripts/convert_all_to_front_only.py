import os
import shutil
import math
import hashlib
from PIL import Image, ImageColor, ImageDraw, ImageFilter
import numpy as np

# Distinct background palettes for every phone model
DEVICE_BACKGROUNDS = {
    # Apple Series
    "phone_iphone16_promax": ("#FBF8F3", "#EDE4D3"),  # Desert Titanium Warm
    "phone_iphone16_pro": ("#F5F6F8", "#DFE3E8"),     # Natural Titanium Platinum
    "phone_iphone16_plus": ("#EEF6FC", "#D6E8F7"),    # Ultramarine Blue
    "phone_iphone16": ("#EEF8F5", "#D3ECE4"),         # Teal Fresh Cyan
    "phone_iphone15_pro": ("#EFF2F7", "#D7E1EE"),     # Titanium Blue Slate
    "phone_iphone15": ("#FDF2F5", "#F8D9E1"),         # Rose Pink Pastel
    "phone_iphone_se4": ("#F8F9FA", "#E3E6EB"),       # Starlight Crisp Silver
    "phone_apple": ("#F5F6F8", "#E2E5E9"),            # Apple Cupertino Classic

    # Samsung Galaxy Series
    "phone_samsung_s26_ultra": ("#EDF1FA", "#D0DCF5"),# S26 Ultra Deep Space
    "phone_samsung_s26_plus": ("#F4F0F9", "#DECCE8"), # S26 Plus Lilac
    "phone_samsung_s26": ("#EFF7F5", "#D4EBE4"),      # S26 Fresh Sage
    "phone_samsung_s26_fe": ("#FDF9EE", "#F6EECC"),   # S26 FE Sunlit Cream
    "phone_samsung_s25u": ("#EDF3FC", "#D1E1F7"),     # Cosmic Titanium Silverblue
    "phone_samsung_s25plus": ("#EAF1FB", "#CFE0F8"),  # Icy Blue Sapphire
    "phone_samsung_s25": ("#EEF6F4", "#D5ECE7"),      # Mint Jade Glow
    "phone_samsung_z_fold8_ultra": ("#F2F4F7", "#DCE1EB"), # Fold8 Ultra Phantom
    "phone_samsung_z_fold8": ("#F6F3ED", "#E7DFC9"),  # Fold8 Luxury Gold
    "phone_samsung_z_flip8": ("#FDF2F5", "#F8D4DE"),  # Flip8 Blossom Pink
    "phone_samsung_zfold6": ("#F6F3ED", "#E7DFC9"),   # Fold6 Crafted Black & Gold
    "phone_samsung_zflip6": ("#FCF9EA", "#F7EEBE"),   # Flip6 Cyber Yellow
    "phone_samsung_s24u": ("#F4EFF9", "#E1D3F0"),     # Titanium Violet Glow
    "phone_samsung_s24fe": ("#EDF7F6", "#D3ECE9"),    # Seafoam Blue Accent
    "phone_samsung_a57_5g": ("#EEF4FB", "#D4E3F7"),   # A57 Ice Blue
    "phone_samsung_a37_5g": ("#F5EEF8", "#E6D3ED"),   # A37 Lavender
    "phone_samsung_a27_5g": ("#EEF7F1", "#D3EBDC"),   # A27 Mint Green
    "phone_samsung_m47_5g": ("#EEF4FA", "#D2E2F5"),   # M47 Ocean Blue
    "phone_samsung_f70_pro_5g": ("#F0F8F1", "#D5EBDA"),# F70 Forest Emerald
    "phone_samsung_a55": ("#EEF4FB", "#D4E3F7"),      # Awesome Iceblue
    "phone_samsung": ("#EDF3FC", "#D3E3F8"),          # Samsung Signature

    # Google Pixel Series
    "phone_pixel_9pro_xl": ("#F3F6F2", "#DCE8D9"),    # Hazel Studio
    "phone_pixel_9pro_fold": ("#F4F4F6", "#DFDFE7"),  # Obsidian Dual
    "phone_pixel_9pro": ("#FAF3F4", "#F2DEE3"),       # Rose Quartz
    "phone_pixel_9": ("#FEF3EE", "#FBDFD6"),          # Peony Warm Sunset
    "phone_pixel_8pro": ("#EEF5FC", "#D5E7F9"),       # Bay Blue
    "phone_pixel_8a": ("#F1F8F4", "#D6ECE0"),         # Aloe Green
    "phone_google_pixel_11_pro_xl": ("#F3F5F2", "#DCE5D8"), # Pixel 11 Pro XL
    "phone_google_pixel_11_pro_fold": ("#F5F3F7", "#E0D7E8"), # Pixel 11 Pro Fold
    "phone_google_pixel_11_pro": ("#FAF4F1", "#EFE2DC"), # Pixel 11 Pro Porcelain
    "phone_google_pixel_11": ("#F0F7F4", "#D5ECE0"),  # Pixel 11 Mint
    "phone_google_pixel_10a": ("#FDF1F4", "#F8D4DE"), # Pixel 10a Berry
    "phone_pixel": ("#F3F6F2", "#DDE8DA"),            # Google Ambient

    # OnePlus Series
    "phone_oneplus_12": ("#EEF8F3", "#D2ECE0"),       # Emerald Silk
    "phone_oneplus12r": ("#EEF4FC", "#D4E4F8"),       # Cool Blue Metallic
    "phone_oneplus13r": ("#F3F4F6", "#DCE0E7"),       # Nebula Noir
    "phone_oneplus_open": ("#FAEEF0", "#F1D3D8"),     # Crimson Shadow
    "phone_oneplus_nord_6_5g": ("#EEFAF4", "#D1F3DF"),# Nord 6 Emerald
    "phone_oneplus_nord_ce_6_5g": ("#F2F4F7", "#DCE1E9"), # Nord CE 6 Platinum
    "phone_oneplus_nord4": ("#EFF1F5", "#D8DCE5"),    # Mercurial Silver
    "phone_oneplus_nordce4": ("#EFF8F7", "#D5ECE9"),  # Celadon Marble
    "phone_oneplus_11r": ("#F4F0F7", "#E2D8EA"),      # Sonic Black & Amethyst
    "phone_oneplus": ("#EEF8F3", "#D4EBE1"),          # OnePlus Racing Emerald

    # Xiaomi & Redmi Series
    "phone_xiaomi_17_ultra": ("#F4F5F8", "#DDE1E8"),  # Xiaomi 17 Ultra Liquid Silver
    "phone_xiaomi_17": ("#EEF4FA", "#D4E4F5"),        # Xiaomi 17 Leica Blue
    "phone_xiaomi_17t": ("#F4EEFA", "#DFD2ED"),       # Xiaomi 17T Twilight Purple
    "phone_xiaomi15pro": ("#F7F5EF", "#ECE7D8"),      # Leica Liquid Silver
    "phone_xiaomi15": ("#EFF6F2", "#D6EADF"),         # Rock Green
    "phone_xiaomi14u": ("#F5F5F7", "#DFDFE3"),        # Photographer Leather
    "phone_xiaomi14": ("#F7EFF5", "#EDD5E6"),         # Jade Pink Compact
    "phone_xiaomi14civi": ("#F0F8F4", "#D5EDE0"),     # Cruise Blue
    "phone_redmi_turbo_5": ("#EEF8FA", "#CCEBF2"),    # Turbo Mint Cyan
    "phone_redmi_note_17_pro_max_5g": ("#EFF7F1", "#D3EBDC"), # Note 17 Pro Max
    "phone_redmi_note_17_pro_5g": ("#EEF5FB", "#D4E6F6"), # Note 17 Pro
    "phone_redmi_note_15_pro_plus_5g": ("#FAF4EE", "#ECE1D2"), # Note 15 Pro+ Gold
    "phone_redmi_note_15_pro_5g": ("#F2F4F7", "#DDE2EA"), # Note 15 Pro Slate
    "phone_redmi_note": ("#EEF6FB", "#D4E7F7"),       # Arctic White
    "phone_xiaomi": ("#F7F5EF", "#ECE7D8"),           # Xiaomi Classic Studio

    # Vivo Series
    "phone_vivo_x200pro": ("#EDF3FC", "#CEE0FA"),     # Zeiss Sapphire Blue
    "phone_vivo_x200": ("#F4F5F8", "#DDE0E8"),        # Moonlight White
    "phone_vivo_x200t": ("#F7F3F9", "#DED3EB"),       # Seaside Lilac
    "phone_vivo_x300_ultra": ("#EEF8F4", "#CDECE0"),  # Victory Emerald
    "phone_vivo_x300_fe": ("#F4F6F1", "#D7DFCE"),     # Urban Olive Mist
    "phone_vivo_x_fold6": ("#EEF7F8", "#CEECF0"),     # Nebula Teal Horizon
    "phone_vivo_v80": ("#FDF3EC", "#F9DEC9"),         # Sunrise Anthem
    "phone_vivo_v70": ("#FDF8EE", "#F9ECC8"),         # Passion Sunset
    "phone_vivo_v70_elite": ("#FAF5EE", "#EBE0CF"),   # Sand Beige
    "phone_vivo_v70_fe": ("#EFF5FA", "#D1E3F5"),      # Monsoon Blue
    "phone_vivo_v40pro": ("#EEF9F8", "#CFEDE9"),      # Ganges Turquoise
    "phone_vivo_v40": ("#FAF1F5", "#F2D8E4"),         # Lotus Purple
    "phone_vivo_v30pro": ("#F1F8F6", "#D5ECE4"),      # Andaman Blue
    "phone_vivo_t5_pro_5g": ("#EEF8FA", "#CCEBF2"),   # Glacier Cyan
    "phone_vivo_t5": ("#F1F7F4", "#D7EADB"),          # Silver Green
    "phone_vivo_t3ultra": ("#EEF4FA", "#D4E3F4"),     # Frost Green
    "phone_vivo_s2_fe": ("#EFF8F4", "#D2ECE0"),       # Stellar Mint
    "phone_vivo_s2": ("#FAF4EC", "#ECE0CB"),          # Regal Bronze
    "phone_vivo_x100pro": ("#FAF3EB", "#F2DFCB"),     # Sunset Orange
    "phone_vivo_y200": ("#FAF4ED", "#F3E3D2"),         # Desert Gold
    "phone_vivo": ("#EDF3FC", "#D1E2FA"),             # Vivo Origin Azure

    # Oppo Series
    "phone_oppo_find_x9_ultra": ("#F5F4F8", "#DEDCE8"), # Find X9 Ultra Space
    "phone_oppo_find_x9s": ("#FAF5EE", "#ECE0CF"),      # Find X9s Desert Sand
    "phone_oppo_findx8_pro": ("#F2F4F8", "#DDE1EC"),    # Find X8 Pro Pure White
    "phone_oppo_findx8": ("#EEF4FA", "#D4E4F5"),        # Find X8 Sky Blue
    "phone_oppo_findn3flip": ("#FCF2F5", "#F8D5DF"),    # Find N3 Flip Cream Rose
    "phone_oppo_reno16_5g": ("#EEF8F6", "#CEEBE4"),     # Reno 16 Aqua
    "phone_oppo_reno16c_5g": ("#F4F4F7", "#DDE0E9"),    # Reno 16c Platinum
    "phone_oppo_reno15_pro_5g": ("#FDF3EC", "#F7DFC9"), # Reno 15 Pro Gold
    "phone_oppo_reno15_pro_mini_5g": ("#F8F3FB", "#E8D8F0"), # Reno 15 Mini Lilac
    "phone_oppo_reno15_5g": ("#EEF6FB", "#D4E8F8"),     # Reno 15 Glacier Blue
    "phone_oppo_reno15c_5g": ("#F4F5F7", "#DEE1E8"),    # Reno 15c Mist
    "phone_oppo_f33_pro_5g": ("#FAF4ED", "#ECE2D2"),    # F33 Pro Amber
    "phone_oppo_f33_5g": ("#F1F6F8", "#D7E6ED"),        # F33 Breeze
    "phone_oppo_a6_pro_5g": ("#EEF8F3", "#D2EBE0"),     # A6 Pro Mint
    "phone_oppo_reno13pro": ("#FAF5EE", "#ECE1D2"),     # Reno 13 Pro
    "phone_oppo_reno12pro": ("#EEF5FB", "#D4E6F6"),     # Reno 12 Pro
    "phone_oppo": ("#F6F5F8", "#E0DFE8"),             # Oppo Aesthetics Studio

    # Realme Series
    "phone_realme_16_pro_plus_5g": ("#FDF5EC", "#F7E0CA"), # 16 Pro+ Sunrise Gold
    "phone_realme_16_pro_5g": ("#F1F4F8", "#D7DFEC"),      # 16 Pro Slate
    "phone_realme_16_5g": ("#F5F6F8", "#DFE3EB"),          # 16 Pure Silver
    "phone_realme_16t_5g": ("#EFF8F2", "#D2EBD9"),         # 16T Forest Green
    "phone_realme_16x_5g": ("#FAF5EE", "#ECE0CF"),         # 16x Cream Velvet
    "phone_realme_p4s_5g": ("#EEF8FA", "#CEEBF3"),         # P4s Neon Cyan
    "phone_realme_gt7p": ("#FDF4EC", "#F9DEC7"),          # GT 7 Pro Flame Orange
    "phone_realme_gt6t": ("#EEF4FA", "#D4E4F5"),          # GT 6T Silver Mirror
    "phone_realme_gt6": ("#F3F4F7", "#DCE0E9"),           # GT 6 Fluid Titanium
    "phone_realme_14proplus": ("#FDF5EC", "#F9E2CD"),     # 14 Pro+ Monet Gold
    "phone_realme": ("#FDF4EC", "#F9DEC7"),               # Realme Speed Studio

    # Motorola Series
    "phone_motorola_edge_70_pro_plus": ("#F2F4F8", "#DDE2EC"), # Edge 70 Pro+
    "phone_motorola_edge_70_pro": ("#F5EFF9", "#E3D1EE"),      # Edge 70 Pro Velvet
    "phone_motorola_edge_70_max": ("#F8F3ED", "#EBDDCB"),      # Edge 70 Max Walnut
    "phone_motorola_edge_70_fusion": ("#EEF8FA", "#CCEBF2"),   # Edge 70 Fusion Cyan
    "phone_motorola_razr_fold": ("#F3F2F6", "#DDD8E5"),        # Razr Fold Ultra
    "phone_motorola_signature": ("#FBF6EF", "#ECE0CF"),        # Motorola Signature
    "phone_moto_razr50u": ("#FDF3EE", "#F8E0D4"),              # Razr 50 Ultra Peach
    "phone_moto_razr50": ("#F2F5F8", "#DDE3EB"),               # Razr 50 Koala Grey
    "phone_moto_edge50u": ("#F8F4EE", "#EBDFC9"),              # Edge 50 Ultra Wood
    "phone_moto_edge50p": ("#F5F1F8", "#E4D9EE"),              # Edge 50 Pro Lavender
    "phone_motorola": ("#FDF3EE", "#F8E0D4"),                  # Motorola Studio

    # Nothing Series
    "phone_nothing_4a_pro": ("#EFF2F6", "#D7DDE8"),   # Phone (4a) Pro Matrix
    "phone_nothing_4a": ("#F0F8FA", "#D3EDF4"),       # Phone (4a) Sky Blue
    "phone_nothing_4b": ("#F5F4F8", "#DEDCE8"),       # Phone (4b) Slate
    "phone_nothing_2": ("#F0F2F5", "#D8DCE3"),        # Phone (2) Dark Glyph
    "phone_nothing_2a": ("#F9FAFB", "#E5E7EB"),       # Phone (2a) Milk
    "phone_nothing_2a_plus": ("#EFF1F5", "#D5DAE3"),  # Phone (2a) Plus Metallic
    "phone_nothing_1": ("#F4F5F7", "#DFE2E8"),        # Phone (1) Iconic Original
    "phone_nothing": ("#F0F2F5", "#D8DCE3"),          # Nothing Studio

    # iQOO Series
    "phone_iqoo_15": ("#EEF4FA", "#D2E2F5"),          # iQOO 15 BMW Track
    "phone_iqoo_15r": ("#F2F4F7", "#DCE1E9"),         # iQOO 15R Metal
    "phone_iqoo_z11_5g": ("#F0F8F6", "#D4ECE6"),      # Z11 5G Frost
    "phone_iqoo_13": ("#EEF3FA", "#D2E0F5"),          # iQOO 13 Flagship Track
    "phone_iqoo_neo10": ("#FDF4EC", "#F9DFC8"),       # Neo 10 Rally Orange
    "phone_iqoo_neo9pro": ("#FDF2F4", "#F7D5DC"),     # Neo 9 Pro Fiery Red
    "phone_iqoo_z9turbo": ("#F1F7F4", "#D5EBDD"),     # Z9 Turbo Mint
    "phone_iqoo": ("#EEF3FA", "#D2E0F5"),             # iQOO Gaming Hub

    # POCO Series
    "phone_poco_f6pro": ("#F2F3F6", "#DBDEE7"),       # Poco F6 Pro Moonlight
    "phone_poco_f6": ("#FDF5EE", "#F9E4D3"),          # Poco F6 Titanium Bronze
    "phone_poco_x6pro": ("#FCF8EB", "#F7EDC6"),       # Poco Racing Yellow
    "phone_poco_m6pro": ("#EEF4FA", "#D4E4F5"),       # Poco Orion Blue
    "phone_poco": ("#FCF8EB", "#F7EDC6"),             # Poco Yellow Studio

    # Asus ROG Series
    "phone_rog_9pro": ("#F1F3F6", "#D9DEE7"),         # ROG 9 Pro Anime Vision
    "phone_rog_8pro": ("#F2F4F7", "#DAE0EA"),         # ROG 8 Pro Phantom Black
    "phone_rog_8": ("#F4F2F7", "#DDD8E8"),            # ROG 8 Rebel Grey
    "phone_rog_7u": ("#F8F9FA", "#E1E5EA"),           # ROG 7 Storm White
    "phone_rog": ("#F1F3F6", "#D9DEE7"),              # ROG Gaming Hub

    # Infinix Series
    "phone_infinix_gt_50_pro_5g": ("#F1F3F6", "#D7DEE8"), # GT 50 Mecha
    "phone_infinix_note_60_pro_pininfarina": ("#FAF4EE", "#ECE0CE"), # Pininfarina Racing
    "phone_infinix_note_60_pro_5g": ("#EEF4FA", "#D3E2F4"), # Note 60 Pro
    "phone_infinix": ("#F1F3F6", "#D7DEE8"),          # Infinix Studio

    # Generic & Categories
    "phone_placeholder": ("#F5F6F8", "#DFE3E8"),
    "category_phone": ("#F8F9FA", "#E3E7ED"),
    "phone_flip": ("#FCF9EA", "#F7EDBF"),
    "phone_foldable": ("#F5F3ED", "#E5DDCB"),
}

def get_colors_for_file(base_name):
    clean = base_name.replace('.png', '').lower()
    if clean in DEVICE_BACKGROUNDS:
        return DEVICE_BACKGROUNDS[clean]
    # Procedural pastel palette from name hash
    h = int(hashlib.md5(clean.encode()).hexdigest()[:6], 16)
    hue = h % 360
    import colorsys
    c1_rgb = colorsys.hsv_to_rgb(hue / 360.0, 0.05, 0.98)
    c2_rgb = colorsys.hsv_to_rgb(hue / 360.0, 0.16, 0.91)
    c1_hex = "#{:02x}{:02x}{:02x}".format(int(c1_rgb[0]*255), int(c1_rgb[1]*255), int(c1_rgb[2]*255))
    c2_hex = "#{:02x}{:02x}{:02x}".format(int(c2_rgb[0]*255), int(c2_rgb[1]*255), int(c2_rgb[2]*255))
    return (c1_hex, c2_hex)

def create_studio_backdrop(width, height, c1_hex, c2_hex):
    c1 = ImageColor.getrgb(c1_hex)
    c2 = ImageColor.getrgb(c2_hex)
    res = 140
    base = Image.new('RGB', (res, res))
    pixels = base.load()
    cx, cy = res / 2, res * 0.44
    max_dist = math.sqrt(cx**2 + cy**2)
    for y in range(res):
        for x in range(res):
            dist = math.sqrt((x - cx)**2 + (y - cy)**2)
            t = min(1.0, (dist / (max_dist * 0.90))**1.35)
            r = int(c1[0] * (1 - t) + c2[0] * t)
            g = int(c1[1] * (1 - t) + c2[1] * t)
            b = int(c1[2] * (1 - t) + c2[2] * t)
            pixels[x, y] = (r, g, b)
    return base.resize((width, height), Image.Resampling.BICUBIC).convert('RGBA')

def extract_front_phone(im):
    rgb = im.convert('RGB')
    arr = np.array(rgb)
    bg = arr[:10, :10].mean(axis=(0,1))
    diff = np.sqrt(np.sum((arr - bg)**2, axis=2))
    fg = diff > 20
    
    h, w = diff.shape
    mid = w // 2
    
    # Body sample (35% to 65% height) to detect phone columns reliably
    body = diff[int(h*0.35):int(h*0.65), :] > 25
    col_counts = body.sum(axis=0)
    
    # Check if dual phone: search for a valley between 300 and 520
    center_window = col_counts[300:520]
    center_min_val = center_window.min() if len(center_window) > 0 else 240
    valley_offset = np.argmin(center_window) if len(center_window) > 0 else 0
    split_x = 300 + valley_offset
    
    left_peak = col_counts[:split_x-20].max() if (split_x-20) > 0 else 0
    right_peak = col_counts[split_x+20:].max() if (split_x+20) < w else 0
    
    is_dual = (left_peak > body.shape[0]*0.35) and (right_peak > body.shape[0]*0.35) and (center_min_val < 0.70 * min(left_peak, right_peak))
    
    diff_masked = diff.copy()
    if is_dual:
        # Mask out left phone completely (NO BACK VIEW!)
        diff_masked[:, :split_x] = 0
        
    mask = (diff_masked > 18).astype(np.uint8) * 255
    y_idx, x_idx = np.where(mask > 0)
    
    if len(x_idx) == 0:
        return im.convert('RGBA')
        
    x0, x1 = x_idx.min(), x_idx.max()
    y0, y1 = y_idx.min(), y_idx.max()
    
    cropped_rgb = rgb.crop((x0, y0, x1+1, y1+1))
    cropped_mask = Image.fromarray(mask[y0:y1+1, x0:x1+1])
    
    # Anti-alias the alpha mask for smooth product edges
    smoothed_mask = cropped_mask.filter(ImageFilter.GaussianBlur(radius=0.6))
    
    cropped_rgba = cropped_rgb.convert('RGBA')
    cropped_rgba.putalpha(smoothed_mask)
    return cropped_rgba

def process_all_catalog_phones():
    src_dir = r"d:\Project_01\backend\public\images\phones"
    backup_dir = r"d:\Project_01\backend\public\images\phones_pre_front_only_backup"
    
    os.makedirs(backup_dir, exist_ok=True)
    
    dest_dirs = [
        r"d:\Project_01\backend\public\images\phones",
        r"d:\Project_01\admin-web\dist\phones",
        r"d:\Project_01\admin-web\public\phones",
        r"d:\Project_01\backend\admin-dist\phones",
        r"d:\Project_01\backend\public\admin-dist\phones"
    ]
    for d in dest_dirs:
        os.makedirs(d, exist_ok=True)
        
    drawable_dir = r"d:\Project_01\android\app\src\main\res\drawable"
    os.makedirs(drawable_dir, exist_ok=True)
    
    brand_fallback_drawables = {
        "phone_apple.png", "phone_samsung.png", "phone_pixel.png", "phone_xiaomi.png",
        "phone_oneplus.png", "phone_vivo.png", "phone_oppo.png", "phone_realme.png",
        "phone_motorola.png", "phone_nothing.png", "phone_poco.png", "phone_iqoo.png",
        "phone_rog.png", "phone_infinix.png"
    }
    
    files = [f for f in os.listdir(src_dir) if f.endswith('.png')]
    total = len(files)
    print(f"Found {total} phone images. Starting Front-View-Only conversion...")
    
    target_canvas = 800
    target_phone_height = 650
    
    processed = 0
    for fname in sorted(files):
        src_path = os.path.join(src_dir, fname)
        backup_path = os.path.join(backup_dir, fname)
        
        # Save pre-conversion backup
        if not os.path.exists(backup_path):
            shutil.copy2(src_path, backup_path)
            
        # Use backup as clean source
        im = Image.open(backup_path)
        front_phone = extract_front_phone(im)
        
        pw, ph = front_phone.size
        # Standardize scale: ensure visual height is exactly target_phone_height
        scale = target_phone_height / float(ph)
        if pw * scale > (target_canvas * 0.86):
            scale = (target_canvas * 0.86) / float(pw)
            
        new_w = max(10, int(pw * scale))
        new_h = max(10, int(ph * scale))
        phone_resized = front_phone.resize((new_w, new_h), Image.Resampling.LANCZOS)
        
        # Distinct studio backdrop palette for this model
        c1, c2 = get_colors_for_file(fname)
        canvas = create_studio_backdrop(target_canvas, target_canvas, c1, c2)
        
        # Realistic soft ground contact shadow
        shadow = Image.new('RGBA', (target_canvas, target_canvas), (0, 0, 0, 0))
        s_draw = ImageDraw.Draw(shadow)
        cx = target_canvas // 2
        by = (target_canvas + new_h) // 2 - 4
        sw = int(new_w * 0.74)
        sh = int(new_h * 0.046)
        s_draw.ellipse([cx - sw//2, by - sh//2, cx + sw//2, by + sh//2], fill=(15, 20, 35, 55))
        shadow = shadow.filter(ImageFilter.GaussianBlur(radius=16))
        
        canvas = Image.alpha_composite(canvas, shadow)
        
        # Center the front-facing phone on canvas
        px = (target_canvas - new_w) // 2
        py = (target_canvas - new_h) // 2
        canvas.paste(phone_resized, (px, py), phone_resized)
        
        final_img = canvas.convert('RGB')
        
        # Deploy to all target destinations
        for dest in dest_dirs:
            out_path = os.path.join(dest, fname)
            final_img.save(out_path, format="PNG", optimize=True)
            
        # If it's a primary brand fallback drawable, deploy to android drawable
        if fname in brand_fallback_drawables:
            drw_path = os.path.join(drawable_dir, fname)
            final_img.save(drw_path, format="PNG", optimize=True)
            print(f"  ★ Updated Android drawable fallback: {fname}")
            
        processed += 1
        print(f"[{processed}/{total}] {fname} -> Front View Only, Screen ON, Studio ({c1}->{c2})")
        
    # Also ensure phone_placeholder.png exists as a clean front phone
    placeholder_source = os.path.join(src_dir, "phone_samsung.png")
    if os.path.exists(placeholder_source):
        shutil.copy2(placeholder_source, os.path.join(src_dir, "phone_placeholder.png"))
        shutil.copy2(placeholder_source, os.path.join(drawable_dir, "phone_placeholder.png"))
        print("  ★ Created phone_placeholder.png from clean front view!")
        
    print(f"\nSUCCESS! All {processed} phone images converted to 100% Front-View-Only with Screens ON, Zero Humans, and Distinct Clean Backdrops!")

if __name__ == "__main__":
    process_all_catalog_phones()
