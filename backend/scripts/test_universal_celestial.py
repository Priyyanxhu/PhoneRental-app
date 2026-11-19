import colorsys
import hashlib
import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

def generate_pro_celestial_wallpaper(
    w: int,
    h: int,
    brand: str,
    model_name: str,
    filename: str
) -> Image.Image:
    """Generate an authentic 8K AMOLED celestial orb / cosmic stock wallpaper for any smartphone model."""
    seed_str = f"{brand}:{model_name}:{filename}"
    digest = hashlib.sha256(seed_str.encode("utf-8")).hexdigest()
    seed = int(digest[:14], 16)
    np.random.seed(seed % (2**31))

    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    fn_l = filename.lower()
    mod_l = model_name.lower()
    brand_l = brand.lower()

    is_fold = any(k in fn_l or k in mod_l for k in ["fold", "open"])
    is_flip = any(k in fn_l or k in mod_l for k in ["flip", "razr50", "razr_50"])

    # 1. Foldable Dual Iridescent Butterfly Wings / Prismatic Crystals on AMOLED Black
    if is_fold:
        base = np.zeros((h, w, 3), dtype=np.float32)
        mid_x = 0.50
        mid_y = 0.50

        # Determine fold wing palette based on brand
        if "oneplus" in brand_l:
            c1 = np.array([80, 225, 140], dtype=np.float32) # Emerald
            c2 = np.array([215, 245, 190], dtype=np.float32)
            c3 = np.array([40, 160, 220], dtype=np.float32)
        elif "pixel" in brand_l or "google" in brand_l:
            c1 = np.array([90, 195, 245], dtype=np.float32) # Bay Blue & Porcelain
            c2 = np.array([245, 210, 180], dtype=np.float32)
            c3 = np.array([180, 150, 230], dtype=np.float32)
        elif "vivo" in brand_l:
            c1 = np.array([245, 195, 90], dtype=np.float32) # Apollo Gold
            c2 = np.array([120, 210, 255], dtype=np.float32)
            c3 = np.array([220, 110, 240], dtype=np.float32)
        else: # Samsung Galaxy Fold & others
            c1 = np.array([238, 198, 122], dtype=np.float32) # Champagne Gold
            c2 = np.array([85, 205, 245], dtype=np.float32)  # Cyan
            c3 = np.array([175, 115, 242], dtype=np.float32) # Violet

        for side in [-1.0, 1.0]:
            wcx = mid_x + side * 0.22
            wcy = mid_y
            wdx = (nx - wcx) * side
            wdy = (ny - wcy)
            r = np.sqrt(wdx**2 + (wdy * 1.35)**2)
            theta = np.arctan2(wdy, wdx)
            wing_shape = np.sin(theta * 2.0 + 1.25) * 0.5 + 0.5
            wing_mask = np.clip(1.0 - r / (0.32 + 0.16 * wing_shape), 0.0, 1.0) ** 1.8
            wing_mask = wing_mask[..., None]
            ridges = (np.sin(r * 44.0 - theta * 6.0) * 0.5 + 0.5) ** 4.0
            ridge_glow = ridges[..., None] * wing_mask

            grad = np.clip(nx + ny * 0.5, 0.0, 1.0)[..., None]
            wing_color = c1 * (1.0 - grad) + c2 * (grad * 0.7) + c3 * 0.3
            base += wing_mask * wing_color * 0.88 + ridge_glow * np.array([255, 248, 235]) * 0.95

        amb_dist = np.sqrt((nx - 0.5)**2 + ((ny - 0.5) * 1.2)**2)
        base += np.exp(-amb_dist / 0.35)[..., None] * np.array([18, 14, 28], dtype=np.float32)
        img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
        return img.filter(ImageFilter.GaussianBlur(1.0))

    # 2. Celestial Spherical Orb Palette Determination
    # Palette structure:
    # bg: base background tint
    # dark_pole: deep dark hemisphere tone
    # mid_body: rich vibrant body tone
    # bright_crest: upper illuminated hemisphere
    # rim_highlight: sharp crescent edge highlight
    # halo: outer atmospheric halo glow
    # stardust: sparkling particles color
    # light_dir: 3D vector towards illumination source
    
    # Defaults to iconic Lavender
    pal = {
        "bg": np.array([6, 3, 11], dtype=np.float32),
        "dark_pole": np.array([32, 16, 54], dtype=np.float32),
        "mid_body": np.array([115, 62, 185], dtype=np.float32),
        "bright_crest": np.array([210, 168, 255], dtype=np.float32),
        "rim_highlight": np.array([255, 250, 255], dtype=np.float32),
        "halo": np.array([175, 120, 250], dtype=np.float32),
        "stardust": np.array([250, 240, 255], dtype=np.float32),
        "light_dir": np.array([-0.35, -0.76, 0.55], dtype=np.float32),
    }

    if "apple" in brand_l:
        if any(k in fn_l for k in ["promax", "16_pro", "15_pro"]):
            # Desert / Natural Titanium: Warm Radiant Bronze & Platinum
            pal = {
                "bg": np.array([12, 9, 6], dtype=np.float32),
                "dark_pole": np.array([42, 32, 22], dtype=np.float32),
                "mid_body": np.array([165, 125, 75], dtype=np.float32),
                "bright_crest": np.array([235, 195, 140], dtype=np.float32),
                "rim_highlight": np.array([255, 250, 240], dtype=np.float32),
                "halo": np.array([210, 165, 110], dtype=np.float32),
                "stardust": np.array([255, 240, 215], dtype=np.float32),
                "light_dir": np.array([-0.32, -0.78, 0.54], dtype=np.float32),
            }
        elif "plus" in fn_l or "ultramarine" in fn_l:
            # Ultramarine Sapphire Blue
            pal = {
                "bg": np.array([5, 8, 22], dtype=np.float32),
                "dark_pole": np.array([16, 28, 64], dtype=np.float32),
                "mid_body": np.array([45, 95, 215], dtype=np.float32),
                "bright_crest": np.array([115, 185, 255], dtype=np.float32),
                "rim_highlight": np.array([245, 252, 255], dtype=np.float32),
                "halo": np.array([80, 155, 255], dtype=np.float32),
                "stardust": np.array([220, 242, 255], dtype=np.float32),
                "light_dir": np.array([-0.35, -0.75, 0.55], dtype=np.float32),
            }
        elif "teal" in fn_l or "16.png" in fn_l:
            # Teal Emerald
            pal = {
                "bg": np.array([4, 14, 14], dtype=np.float32),
                "dark_pole": np.array([12, 42, 42], dtype=np.float32),
                "mid_body": np.array([32, 135, 135], dtype=np.float32),
                "bright_crest": np.array([95, 225, 220], dtype=np.float32),
                "rim_highlight": np.array([240, 255, 252], dtype=np.float32),
                "halo": np.array([65, 205, 195], dtype=np.float32),
                "stardust": np.array([205, 255, 248], dtype=np.float32),
                "light_dir": np.array([-0.34, -0.76, 0.55], dtype=np.float32),
            }
        else: # iPhone 15 / SE4: Rose Quartz & Titanium
            pal = {
                "bg": np.array([14, 6, 12], dtype=np.float32),
                "dark_pole": np.array([48, 18, 38], dtype=np.float32),
                "mid_body": np.array([175, 65, 125], dtype=np.float32),
                "bright_crest": np.array([245, 155, 205], dtype=np.float32),
                "rim_highlight": np.array([255, 245, 250], dtype=np.float32),
                "halo": np.array([225, 115, 175], dtype=np.float32),
                "stardust": np.array([255, 225, 242], dtype=np.float32),
                "light_dir": np.array([-0.34, -0.76, 0.55], dtype=np.float32),
            }

    elif "pixel" in brand_l or "google" in brand_l:
        if "pro" in fn_l or "xl" in fn_l:
            # Mineral Hazel & Platinum Quartz
            pal = {
                "bg": np.array([6, 10, 8], dtype=np.float32),
                "dark_pole": np.array([24, 38, 30], dtype=np.float32),
                "mid_body": np.array([75, 125, 100], dtype=np.float32),
                "bright_crest": np.array([175, 220, 195], dtype=np.float32),
                "rim_highlight": np.array([248, 255, 250], dtype=np.float32),
                "halo": np.array([135, 195, 165], dtype=np.float32),
                "stardust": np.array([230, 255, 242], dtype=np.float32),
                "light_dir": np.array([-0.33, -0.77, 0.55], dtype=np.float32),
            }
        else:
            # Bay Blue / Aloe
            pal = {
                "bg": np.array([5, 10, 20], dtype=np.float32),
                "dark_pole": np.array([18, 35, 68], dtype=np.float32),
                "mid_body": np.array([55, 125, 215], dtype=np.float32),
                "bright_crest": np.array([140, 205, 255], dtype=np.float32),
                "rim_highlight": np.array([245, 252, 255], dtype=np.float32),
                "halo": np.array([95, 180, 255], dtype=np.float32),
                "stardust": np.array([220, 245, 255], dtype=np.float32),
                "light_dir": np.array([-0.35, -0.75, 0.55], dtype=np.float32),
            }

    elif "oneplus" in brand_l:
        # Emerald Flowing Silk
        pal = {
            "bg": np.array([4, 12, 8], dtype=np.float32),
            "dark_pole": np.array([16, 42, 28], dtype=np.float32),
            "mid_body": np.array([42, 135, 88], dtype=np.float32),
            "bright_crest": np.array([135, 235, 175], dtype=np.float32),
            "rim_highlight": np.array([245, 255, 248], dtype=np.float32),
            "halo": np.array([90, 210, 140], dtype=np.float32),
            "stardust": np.array([215, 255, 230], dtype=np.float32),
            "light_dir": np.array([-0.32, -0.76, 0.56], dtype=np.float32),
        }

    elif "xiaomi" in brand_l or "redmi" in brand_l:
        # HyperOS Cyber Violet & Ice Blue
        pal = {
            "bg": np.array([7, 3, 14], dtype=np.float32),
            "dark_pole": np.array([28, 14, 55], dtype=np.float32),
            "mid_body": np.array([110, 55, 195], dtype=np.float32),
            "bright_crest": np.array([205, 155, 255], dtype=np.float32),
            "rim_highlight": np.array([255, 248, 255], dtype=np.float32),
            "halo": np.array([165, 115, 250], dtype=np.float32),
            "stardust": np.array([245, 235, 255], dtype=np.float32),
            "light_dir": np.array([-0.35, -0.75, 0.55], dtype=np.float32),
        }

    elif "vivo" in brand_l:
        # Zeiss Apollo Solar Gold & Horizon
        pal = {
            "bg": np.array([12, 8, 4], dtype=np.float32),
            "dark_pole": np.array([52, 34, 16], dtype=np.float32),
            "mid_body": np.array([190, 135, 55], dtype=np.float32),
            "bright_crest": np.array([255, 215, 135], dtype=np.float32),
            "rim_highlight": np.array([255, 255, 240], dtype=np.float32),
            "halo": np.array([235, 180, 95], dtype=np.float32),
            "stardust": np.array([255, 238, 180], dtype=np.float32),
            "light_dir": np.array([-0.30, -0.78, 0.54], dtype=np.float32),
        }

    elif "oppo" in brand_l:
        # Hasselblad Cyan & Champagne
        pal = {
            "bg": np.array([4, 12, 12], dtype=np.float32),
            "dark_pole": np.array([14, 40, 38], dtype=np.float32),
            "mid_body": np.array([38, 135, 130], dtype=np.float32),
            "bright_crest": np.array([115, 230, 220], dtype=np.float32),
            "rim_highlight": np.array([245, 255, 252], dtype=np.float32),
            "halo": np.array([80, 205, 195], dtype=np.float32),
            "stardust": np.array([215, 255, 250], dtype=np.float32),
            "light_dir": np.array([-0.34, -0.76, 0.55], dtype=np.float32),
        }

    elif "realme" in brand_l:
        # Racing Sunset Amber & Coral
        pal = {
            "bg": np.array([16, 6, 4], dtype=np.float32),
            "dark_pole": np.array([55, 22, 14], dtype=np.float32),
            "mid_body": np.array([215, 80, 50], dtype=np.float32),
            "bright_crest": np.array([255, 175, 110], dtype=np.float32),
            "rim_highlight": np.array([255, 248, 235], dtype=np.float32),
            "halo": np.array([250, 125, 75], dtype=np.float32),
            "stardust": np.array([255, 230, 195], dtype=np.float32),
            "light_dir": np.array([-0.33, -0.77, 0.55], dtype=np.float32),
        }

    elif "nothing" in brand_l:
        # Monochrome Obsidian with Brilliant White Crest & Red Accent Sparkle
        pal = {
            "bg": np.array([5, 5, 6], dtype=np.float32),
            "dark_pole": np.array([22, 22, 25], dtype=np.float32),
            "mid_body": np.array([75, 75, 85], dtype=np.float32),
            "bright_crest": np.array([195, 195, 210], dtype=np.float32),
            "rim_highlight": np.array([255, 255, 255], dtype=np.float32),
            "halo": np.array([140, 140, 160], dtype=np.float32),
            "stardust": np.array([240, 240, 250], dtype=np.float32),
            "light_dir": np.array([-0.35, -0.75, 0.55], dtype=np.float32),
        }

    elif "iqoo" in brand_l or "rog" in brand_l:
        # Cyber Plasma Violet & Electric Cyan
        pal = {
            "bg": np.array([8, 2, 16], dtype=np.float32),
            "dark_pole": np.array([30, 12, 60], dtype=np.float32),
            "mid_body": np.array([125, 45, 215], dtype=np.float32),
            "bright_crest": np.array([215, 135, 255], dtype=np.float32),
            "rim_highlight": np.array([255, 245, 255], dtype=np.float32),
            "halo": np.array([185, 95, 255], dtype=np.float32),
            "stardust": np.array([245, 220, 255], dtype=np.float32),
            "light_dir": np.array([-0.36, -0.74, 0.56], dtype=np.float32),
        }

    elif "motorola" in brand_l:
        # Pantone Peach Fuzz & Cosmic Silk
        pal = {
            "bg": np.array([14, 8, 8], dtype=np.float32),
            "dark_pole": np.array([48, 25, 22], dtype=np.float32),
            "mid_body": np.array([185, 95, 80], dtype=np.float32),
            "bright_crest": np.array([255, 185, 160], dtype=np.float32),
            "rim_highlight": np.array([255, 250, 245], dtype=np.float32),
            "halo": np.array([235, 135, 115], dtype=np.float32),
            "stardust": np.array([255, 235, 220], dtype=np.float32),
            "light_dir": np.array([-0.34, -0.76, 0.55], dtype=np.float32),
        }

    elif "infinix" in brand_l:
        # Cyber Horizon Azure
        pal = {
            "bg": np.array([4, 8, 16], dtype=np.float32),
            "dark_pole": np.array([15, 28, 55], dtype=np.float32),
            "mid_body": np.array([40, 105, 195], dtype=np.float32),
            "bright_crest": np.array([110, 200, 255], dtype=np.float32),
            "rim_highlight": np.array([245, 252, 255], dtype=np.float32),
            "halo": np.array([75, 165, 255], dtype=np.float32),
            "stardust": np.array([215, 245, 255], dtype=np.float32),
            "light_dir": np.array([-0.35, -0.75, 0.55], dtype=np.float32),
        }

    elif "samsung" in brand_l:
        # Samsung specific colorways
        if any(k in fn_l for k in ["s24u", "s24_ultra", "s25.png", "zflip6"]):
            # Cream Gold
            pal["bg"] = np.array([10, 7, 3], dtype=np.float32)
            pal["dark_pole"] = np.array([55, 36, 18], dtype=np.float32)
            pal["mid_body"] = np.array([195, 142, 60], dtype=np.float32)
            pal["bright_crest"] = np.array([255, 222, 145], dtype=np.float32)
            pal["rim_highlight"] = np.array([255, 255, 242], dtype=np.float32)
            pal["halo"] = np.array([230, 185, 100], dtype=np.float32)
            pal["stardust"] = np.array([255, 242, 185], dtype=np.float32)
        elif any(k in fn_l for k in ["s26_ultra", "a37", "m47"]):
            # Sapphire Blue
            pal["bg"] = np.array([5, 8, 18], dtype=np.float32)
            pal["dark_pole"] = np.array([20, 32, 65], dtype=np.float32)
            pal["mid_body"] = np.array([52, 108, 220], dtype=np.float32)
            pal["bright_crest"] = np.array([130, 205, 255], dtype=np.float32)
            pal["rim_highlight"] = np.array([248, 254, 255], dtype=np.float32)
            pal["halo"] = np.array([85, 165, 255], dtype=np.float32)
            pal["stardust"] = np.array([225, 245, 255], dtype=np.float32)
        elif any(k in fn_l for k in ["s26.png", "a27"]):
            # Botanic Green
            pal["bg"] = np.array([4, 12, 8], dtype=np.float32)
            pal["dark_pole"] = np.array([18, 44, 30], dtype=np.float32)
            pal["mid_body"] = np.array([46, 130, 90], dtype=np.float32)
            pal["bright_crest"] = np.array([140, 230, 180], dtype=np.float32)
            pal["rim_highlight"] = np.array([245, 255, 248], dtype=np.float32)
            pal["halo"] = np.array([95, 200, 145], dtype=np.float32)
            pal["stardust"] = np.array([220, 255, 235], dtype=np.float32)
        elif any(k in fn_l for k in ["s24fe", "s26_fe", "f70"]):
            # Solar Coral
            pal["bg"] = np.array([14, 6, 6], dtype=np.float32)
            pal["dark_pole"] = np.array([52, 20, 16], dtype=np.float32)
            pal["mid_body"] = np.array([205, 75, 60], dtype=np.float32)
            pal["bright_crest"] = np.array([255, 165, 120], dtype=np.float32)
            pal["rim_highlight"] = np.array([255, 248, 238], dtype=np.float32)
            pal["halo"] = np.array([245, 115, 85], dtype=np.float32)
            pal["stardust"] = np.array([255, 225, 205], dtype=np.float32)
        elif any(k in fn_l for k in ["s26_plus", "s25plus"]):
            # Phantom Black
            pal["bg"] = np.array([4, 6, 12], dtype=np.float32)
            pal["dark_pole"] = np.array([16, 22, 36], dtype=np.float32)
            pal["mid_body"] = np.array([50, 85, 145], dtype=np.float32)
            pal["bright_crest"] = np.array([125, 190, 255], dtype=np.float32)
            pal["rim_highlight"] = np.array([245, 252, 255], dtype=np.float32)
            pal["halo"] = np.array([80, 150, 240], dtype=np.float32)
            pal["stardust"] = np.array([210, 235, 255], dtype=np.float32)

    # 3. Celestial Spherical Math
    l_dir = pal["light_dir"] / np.linalg.norm(pal["light_dir"])

    cx = 0.50 + ((seed % 7) - 3) * 0.005
    cy = 0.53 + (((seed >> 3) % 7) - 3) * 0.005
    rad = min(w, h) * 0.385

    pdx = x - (cx * w)
    pdy = y - (cy * h)
    pdist = np.sqrt(pdx**2 + pdy**2)

    # Ambient deep space background with subtle directional glow
    bg_d = np.sqrt((nx - (cx - 0.15))**2 + (ny - (cy - 0.25))**2)
    base = pal["bg"] * 0.6 + pal["halo"] * (np.exp(-bg_d / 0.48)[..., None]) * 0.18

    # Outer atmospheric aura
    h_dist = np.maximum(0.0, pdist - rad)
    ang_l = (pdx * l_dir[0] + pdy * l_dir[1]) / (pdist + 1e-6)
    halo_dir = np.clip(ang_l * 0.65 + 0.35, 0.05, 1.0)
    base += (np.exp(-h_dist / (rad * 0.35)) * halo_dir)[..., None] * pal["halo"] * 0.85

    # 3D Spherical Volume
    inside = pdist <= rad
    norm_d = np.clip(pdist / rad, 0.0, 1.0)
    sz = np.sqrt(np.maximum(0.0, 1.0 - norm_d**2))
    snx = pdx / rad
    sny = pdy / rad
    ndotl = np.clip(snx * l_dir[0] + sny * l_dir[1] + sz * l_dir[2], 0.0, 1.0)

    t1 = np.clip(ndotl * 1.6, 0.0, 1.0)[..., None]
    t2 = np.clip((ndotl - 0.35) * 1.6, 0.0, 1.0)[..., None]
    sp_col = (pal["dark_pole"] * (1.0 - t1) + pal["mid_body"] * t1) * (1.0 - t2) + pal["bright_crest"] * t2
    sp_col *= np.clip(0.35 + 0.65 * ndotl, 0.0, 1.0)[..., None]

    # Brilliant Crescent Rim Highlight (Fresnel edge bloom)
    edge_p = np.clip(1.0 - np.abs(norm_d - 0.97) / 0.075, 0.0, 1.0)
    crescent_w = (edge_p ** 2.0) * np.clip(ang_l * 0.85 + 0.15, 0.0, 1.0)
    crescent_glow = crescent_w[..., None] * pal["rim_highlight"] * 1.75
    apex_w = (edge_p ** 4.5) * (np.clip(ang_l, 0.0, 1.0) ** 2.2)
    apex_glow = apex_w[..., None] * np.array([255, 255, 255], dtype=np.float32) * 1.35

    in_3d = inside[..., None].astype(np.float32)
    base = base * (1.0 - in_3d) + (sp_col + crescent_glow + apex_glow) * in_3d

    # Cosmic Stardust Particles along lower rim
    dust_cnt = 220 + (seed % 80)
    for _ in range(dust_cnt):
        theta = np.random.uniform(0.25 * np.pi, 1.45 * np.pi)
        r_off = np.random.normal(rad * 0.93, rad * 0.08)
        px = int(cx * w + r_off * np.cos(theta))
        py = int(cy * h + r_off * np.sin(theta))
        if 3 <= px < w - 3 and 3 <= py < h - 3:
            p_c = pal["stardust"] * np.random.uniform(0.4, 1.0)
            base[py, px] += p_c
            base[py-1:py+2, px] += p_c * 0.4
            base[py, px-1:px+2] += p_c * 0.4

    # Special for Nothing phone: red glyph accent stardust at core
    if "nothing" in brand_l:
        n_red = np.array([245, 35, 35], dtype=np.float32)
        rcx, rcy = int(cx * w), int((cy - 0.28) * h)
        if 5 <= rcx < w - 5 and 5 <= rcy < h - 5:
            base[rcy-2:rcy+3, rcx-2:rcx+3] += n_red * 0.85

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))
