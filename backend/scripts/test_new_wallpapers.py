"""Test and preview the 8 flagship wallpaper archetypes inspired by Samsung S23 Ultra 8K wallpapers."""

import colorsys
import hashlib
import math
import os
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import numpy as np

OUTPUT_DIR = Path(__file__).parent / "test_wallpapers_preview"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

def render_celestial_orb(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 1: 3D Volumetric Celestial Orb with brilliant crescent rim and stardust (S23 Ultra flagship)."""
    palettes = [
        # Amber Gold
        {"bg": np.array([10, 7, 3]), "dark": np.array([55, 36, 18]), "mid": np.array([195, 142, 60]), "crest": np.array([255, 222, 145]), "rim": np.array([255, 255, 242]), "halo": np.array([230, 185, 100]), "star": np.array([255, 242, 185])},
        # Lavender Violet
        {"bg": np.array([6, 3, 11]), "dark": np.array([32, 16, 54]), "mid": np.array([115, 62, 185]), "crest": np.array([210, 168, 255]), "rim": np.array([255, 250, 255]), "halo": np.array([175, 120, 250]), "star": np.array([250, 240, 255])},
        # Sapphire Blue
        {"bg": np.array([4, 6, 16]), "dark": np.array([18, 30, 65]), "mid": np.array([52, 110, 225]), "crest": np.array([135, 210, 255]), "rim": np.array([248, 254, 255]), "halo": np.array([85, 170, 255]), "star": np.array([225, 245, 255])},
        # Botanic Emerald
        {"bg": np.array([4, 12, 7]), "dark": np.array([16, 44, 28]), "mid": np.array([45, 132, 88]), "crest": np.array([140, 235, 178]), "rim": np.array([245, 255, 248]), "halo": np.array([90, 205, 145]), "star": np.array([220, 255, 235])},
        # Solar Coral
        {"bg": np.array([14, 5, 5]), "dark": np.array([54, 18, 14]), "mid": np.array([210, 72, 58]), "crest": np.array([255, 168, 120]), "rim": np.array([255, 248, 238]), "halo": np.array([248, 110, 80]), "star": np.array([255, 225, 205])},
        # Electric Cyan / Turquoise
        {"bg": np.array([3, 10, 14]), "dark": np.array([12, 38, 52]), "mid": np.array([35, 145, 195]), "crest": np.array([120, 235, 255]), "rim": np.array([240, 255, 255]), "halo": np.array([65, 215, 245]), "star": np.array([205, 250, 255])},
        # Ruby Crimson
        {"bg": np.array([12, 3, 5]), "dark": np.array([50, 12, 22]), "mid": np.array([190, 40, 75]), "crest": np.array([255, 130, 165]), "rim": np.array([255, 245, 248]), "halo": np.array([235, 80, 125]), "star": np.array([255, 215, 230])},
        # Titanium Chrome
        {"bg": np.array([7, 8, 10]), "dark": np.array([28, 30, 36]), "mid": np.array([96, 106, 124]), "crest": np.array([198, 208, 228]), "rim": np.array([255, 255, 255]), "halo": np.array([152, 168, 194]), "star": np.array([235, 242, 252])},
    ]
    p = palettes[seed % len(palettes)]
    l_dir = np.array([-0.34, -0.76, 0.55], dtype=np.float32)
    l_dir /= np.linalg.norm(l_dir)

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    cx = 0.50 + ((seed % 7) - 3) * 0.006
    cy = 0.53 + (((seed >> 3) % 7) - 3) * 0.006
    rad = min(w, h) * 0.385

    pdx = x - (cx * w)
    pdy = y - (cy * h)
    pdist = np.sqrt(pdx**2 + pdy**2)

    bg_d = np.sqrt((nx - (cx - 0.15))**2 + (ny - (cy - 0.25))**2)
    base = p["bg"] * 0.6 + p["halo"] * (np.exp(-bg_d / 0.48)[..., None]) * 0.18

    h_dist = np.maximum(0.0, pdist - rad)
    ang_l = (pdx * l_dir[0] + pdy * l_dir[1]) / (pdist + 1e-6)
    halo_dir = np.clip(ang_l * 0.65 + 0.35, 0.05, 1.0)
    base += (np.exp(-h_dist / (rad * 0.35)) * halo_dir)[..., None] * p["halo"] * 0.85

    inside = pdist <= rad
    norm_d = np.clip(pdist / rad, 0.0, 1.0)
    sz = np.sqrt(np.maximum(0.0, 1.0 - norm_d**2))
    snx = pdx / rad
    sny = pdy / rad
    ndotl = np.clip(snx * l_dir[0] + sny * l_dir[1] + sz * l_dir[2], 0.0, 1.0)

    t1 = np.clip(ndotl * 1.6, 0.0, 1.0)[..., None]
    t2 = np.clip((ndotl - 0.35) * 1.6, 0.0, 1.0)[..., None]
    sp_col = (p["dark"] * (1.0 - t1) + p["mid"] * t1) * (1.0 - t2) + p["crest"] * t2
    sp_col *= np.clip(0.35 + 0.65 * ndotl, 0.0, 1.0)[..., None]

    edge_p = np.clip(1.0 - np.abs(norm_d - 0.97) / 0.075, 0.0, 1.0)
    crescent_w = (edge_p ** 2.0) * np.clip(ang_l * 0.85 + 0.15, 0.0, 1.0)
    crescent_glow = crescent_w[..., None] * p["rim"] * 1.75
    apex_w = (edge_p ** 4.5) * (np.clip(ang_l, 0.0, 1.0) ** 2.2)
    apex_glow = apex_w[..., None] * np.array([255, 255, 255], dtype=np.float32) * 1.35

    in_3d = inside[..., None].astype(np.float32)
    base = base * (1.0 - in_3d) + (sp_col + crescent_glow + apex_glow) * in_3d

    np.random.seed(seed % (2**31))
    for _ in range(240):
        theta = np.random.uniform(0.25 * np.pi, 1.45 * np.pi)
        r_off = np.random.normal(rad * 0.93, rad * 0.08)
        px = int(cx * w + r_off * np.cos(theta))
        py = int(cy * h + r_off * np.sin(theta))
        if 3 <= px < w - 3 and 3 <= py < h - 3:
            p_c = p["star"] * np.random.uniform(0.4, 1.0)
            base[py, px] += p_c
            base[py-1:py+2, px] += p_c * 0.4
            base[py, px-1:px+2] += p_c * 0.4

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))


def render_silk_wave_ribbon(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 2: Abstract Flowing Silk Waves with Shimmering Metallic Gold Trims."""
    themes = [
        # Magenta & Gold
        {"bg_top": np.array([24, 4, 18]), "bg_bot": np.array([4, 2, 8]), "silk": np.array([230, 25, 125]), "trim": np.array([255, 215, 110])},
        # Midnight Blue & Cyan
        {"bg_top": np.array([4, 10, 26]), "bg_bot": np.array([2, 4, 12]), "silk": np.array([30, 130, 245]), "trim": np.array([120, 245, 255])},
        # Emerald & Gold
        {"bg_top": np.array([4, 22, 14]), "bg_bot": np.array([2, 8, 5]), "silk": np.array([30, 185, 110]), "trim": np.array([255, 225, 120])},
        # Royal Purple & Coral
        {"bg_top": np.array([20, 6, 28]), "bg_bot": np.array([6, 2, 12]), "silk": np.array([160, 50, 235]), "trim": np.array([255, 145, 100])},
        # Velvet Burgundy & Rose Gold
        {"bg_top": np.array([28, 6, 12]), "bg_bot": np.array([8, 2, 4]), "silk": np.array([215, 45, 80]), "trim": np.array([255, 205, 170])},
    ]
    t = themes[seed % len(themes)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    # Background gradient
    base = t["bg_top"] * (1.0 - ny[..., None]) + t["bg_bot"] * ny[..., None]

    # Two overlapping undulating 3D ribbon waves with metallic golden edges
    freq1 = 2.4 + (seed % 5) * 0.25
    phase1 = (seed % 628) / 100.0
    amp1 = 0.16 + ((seed >> 4) % 6) * 0.02

    freq2 = 3.1 + ((seed >> 2) % 4) * 0.3
    phase2 = phase1 + 1.8
    amp2 = 0.14 + ((seed >> 6) % 5) * 0.02

    wave1_y = 0.36 + np.sin(nx * freq1 * np.pi + phase1) * amp1
    wave2_y = 0.65 + np.sin(nx * freq2 * np.pi + phase2) * amp2

    d1 = np.abs(ny - wave1_y)
    d2 = np.abs(ny - wave2_y)

    thick1 = 0.16
    thick2 = 0.18

    # Silk 1
    m1 = np.clip(1.0 - d1 / thick1, 0.0, 1.0)
    m1_smooth = np.sin(m1 * np.pi / 2) ** 2.5
    # Silk striation texture
    lines1 = (np.sin((nx * 12.0 + ny * 35.0) * np.pi) * 0.5 + 0.5) ** 3.0
    col1 = (0.55 + 0.45 * m1_smooth)[..., None] * t["silk"] + (0.25 * lines1)[..., None] * t["silk"]
    edge1 = np.clip(1.0 - np.abs(d1 - thick1) / 0.015, 0.0, 1.0) ** 2.0

    # Silk 2
    m2 = np.clip(1.0 - d2 / thick2, 0.0, 1.0)
    m2_smooth = np.sin(m2 * np.pi / 2) ** 2.5
    lines2 = (np.sin((nx * 15.0 - ny * 30.0) * np.pi) * 0.5 + 0.5) ** 3.0
    col2 = (0.65 + 0.35 * m2_smooth)[..., None] * t["silk"] + (0.28 * lines2)[..., None] * t["silk"]
    edge2 = np.clip(1.0 - np.abs(d2 - thick2) / 0.015, 0.0, 1.0) ** 2.0

    m1_3d = m1_smooth[..., None]
    m2_3d = m2_smooth[..., None]
    trim1_3d = (edge1[..., None] * t["trim"] * 1.8)
    trim2_3d = (edge2[..., None] * t["trim"] * 1.8)

    base = base * (1.0 - m1_3d * 0.85) + col1 * (m1_3d * 0.85) + trim1_3d
    base = base * (1.0 - m2_3d * 0.90) + col2 * (m2_3d * 0.90) + trim2_3d

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(1.0))


def render_cyber_hexagon_matrix(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 3: 3D Dark Hexagonal Tiles with Radiant Neon Core Glow (AMOLED Cyberpunk)."""
    glow_colors = [
        np.array([255, 35, 45]),   # Neon Red
        np.array([30, 220, 255]),  # Cyan
        np.array([255, 160, 20]),  # Neon Orange
        np.array([50, 255, 110]),  # Toxic Green
        np.array([215, 50, 255]),  # Electric Violet
    ]
    glow_col = glow_colors[seed % len(glow_colors)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    base = np.zeros((h, w, 3), dtype=np.float32) + 12.0

    hex_size = 44.0 + (seed % 10) * 2.0
    sqrt3 = math.sqrt(3)

    # Normalized axial hexagon coords
    # Hexagon center distance approximation
    u = x / hex_size
    v = y / (hex_size * sqrt3 * 0.5)

    # Radial distance from focal point
    fx = 0.48 + ((seed % 7) - 3) * 0.02
    fy = 0.52 + (((seed >> 3) % 7) - 3) * 0.02
    r_focal = np.sqrt((nx - fx)**2 + ((ny - fy) * 1.2)**2)
    glow_falloff = np.exp(-r_focal / 0.38)[..., None]

    # Hex boundary distance field
    gx = (u % 1.0) - 0.5
    gy = (v % 1.0) - 0.5
    d_edge = np.maximum(np.abs(gx) * 0.866 + np.abs(gy) * 0.5, np.abs(gy))

    # Tile face bevel
    tile_face = np.clip(1.0 - d_edge / 0.44, 0.0, 1.0)
    tile_light = (gx * -0.4 - gy * 0.6)
    tile_shade = np.clip(0.18 + tile_light * 0.15, 0.08, 0.32)[..., None]

    # Seam neon glow where d_edge is close to boundary
    seam = np.clip(1.0 - np.abs(d_edge - 0.48) / 0.06, 0.0, 1.0) ** 3.0
    seam_glow = seam[..., None] * glow_falloff * glow_col * 2.4

    base = (np.array([22, 24, 28]) * tile_shade * (tile_face[..., None] > 0.05)) + seam_glow
    base += glow_falloff * glow_col * 0.14

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.85))


def render_twilight_mountain_moon(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 4: Cinematic Twilight Crescent Moon & Mountains over Calm Water."""
    sky_themes = [
        {"top": np.array([6, 5, 14]), "mid": np.array([45, 18, 52]), "bot": np.array([210, 75, 55]), "moon": np.array([255, 235, 215])},
        {"top": np.array([4, 8, 22]), "mid": np.array([24, 38, 75]), "bot": np.array([235, 135, 65]), "moon": np.array([255, 245, 220])},
        {"top": np.array([10, 4, 16]), "mid": np.array([55, 14, 40]), "bot": np.array([245, 95, 90]), "moon": np.array([255, 230, 240])},
    ]
    st = sky_themes[seed % len(sky_themes)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    # 1. Sky twilight gradient
    sky = np.zeros((h, w, 3), dtype=np.float32)
    horizon_y = 0.68
    sky_t = np.clip(ny / horizon_y, 0.0, 1.0)[..., None]
    sky = (st["top"] * (1.0 - sky_t) + st["mid"] * sky_t) * (1.0 - sky_t**2) + st["bot"] * (sky_t**2)

    # 2. Stars in upper half
    np.random.seed(seed % (2**31))
    for _ in range(160):
        sx = np.random.randint(4, w - 4)
        sy = np.random.randint(4, int(horizon_y * h * 0.8))
        bright = np.random.uniform(140, 255)
        sky[sy, sx] = np.maximum(sky[sy, sx], bright)
        sky[sy-1:sy+2, sx] = np.maximum(sky[sy-1:sy+2, sx], bright * 0.4)
        sky[sy, sx-1:sx+2] = np.maximum(sky[sy, sx-1:sx+2], bright * 0.4)

    # 3. Luminous Crescent Moon
    mx = int(w * 0.72)
    my = int(h * 0.38)
    mrad = 34
    mdx = x - mx
    mdy = y - my
    mdist = np.sqrt(mdx**2 + mdy**2)
    # Outer disc minus shifted inner disc
    inner_mdist = np.sqrt((mdx + 10)**2 + (mdy - 2)**2)
    moon_mask = ((mdist <= mrad) & (inner_mdist >= mrad * 0.86)).astype(np.float32)
    moon_halo = np.exp(-mdist / 45.0)[..., None] * st["moon"] * 0.55
    sky += moon_halo + moon_mask[..., None] * st["moon"] * 1.3

    # 4. Layered Mountains
    # Ridge 1 (distant)
    m1_curve = horizon_y - 0.12 + np.sin(nx * 5.0) * 0.05 + np.sin(nx * 12.0) * 0.02
    ridge1 = (ny >= m1_curve) & (ny <= horizon_y)
    sky[ridge1] = sky[ridge1] * 0.45 + np.array([28, 18, 35]) * 0.55

    # Ridge 2 (foreground)
    m2_curve = horizon_y - 0.06 + np.sin(nx * 4.2 + 1.5) * 0.06 + np.sin(nx * 18.0) * 0.015
    ridge2 = (ny >= m2_curve) & (ny <= horizon_y)
    sky[ridge2] = np.array([12, 10, 18])

    # 5. Lake water below horizon
    water = ny > horizon_y
    refl_y = np.clip((2 * horizon_y - ny), 0, horizon_y)
    refl_idx = (refl_y * (h - 1)).astype(int)
    # Add ripples
    ripple = (np.sin(ny * 160.0 + nx * 20.0) * 0.15 + 0.85)[..., None]
    water_col = sky[refl_idx, (x).astype(int)] * 0.45 * ripple + np.array([4, 6, 12]) * 0.55
    sky[water] = water_col[water]

    img = Image.fromarray(np.clip(sky, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))


def render_origami_crystal_facets(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 5: Geometric Origami & Folded Crystal Prisms (Champagne Gold & Titanium)."""
    metal_tones = [
        {"base": np.array([195, 168, 120]), "highlight": np.array([255, 245, 210]), "dark": np.array([48, 40, 28])}, # Champagne Gold
        {"base": np.array([140, 155, 175]), "highlight": np.array([240, 248, 255]), "dark": np.array([25, 32, 42])}, # Titanium Silver
        {"base": np.array([185, 125, 105]), "highlight": np.array([255, 220, 205]), "dark": np.array([52, 28, 22])}, # Rose Bronze
    ]
    m = metal_tones[seed % len(metal_tones)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    base = np.zeros((h, w, 3), dtype=np.float32) + m["dark"] * 0.6

    # Generate 5-7 large geometric facets converging toward a central diagonal spine
    fx = 0.52 + ((seed % 5) - 2) * 0.04
    fy = 0.48 + (((seed >> 3) % 5) - 2) * 0.04

    for i in range(6):
        ang1 = (i / 6.0) * 2 * np.pi + (seed % 60) / 100.0
        ang2 = ((i + 1) / 6.0) * 2 * np.pi + (seed % 60) / 100.0
        # Facet normal computation
        light_factor = 0.3 + 0.7 * (np.sin(ang1 * 1.5 + seed) * 0.5 + 0.5)
        spec = (np.cos(ang1 - 0.8) * 0.5 + 0.5) ** 4.0

        theta = np.arctan2(ny - fy, nx - fx) % (2 * np.pi)
        in_slice = (theta >= ang1 % (2*np.pi)) & (theta < ang2 % (2*np.pi))
        if ang2 % (2*np.pi) < ang1 % (2*np.pi):
            in_slice = (theta >= ang1 % (2*np.pi)) | (theta < ang2 % (2*np.pi))

        r = np.sqrt((nx - fx)**2 + (ny - fy)**2)
        r_grad = np.clip(1.0 - r / 0.85, 0.1, 1.0)[..., None]

        facet_color = (m["dark"] * (1.0 - light_factor) + m["base"] * light_factor) * r_grad + m["highlight"] * spec * 0.6
        mask_3d = in_slice[..., None].astype(np.float32)
        base = base * (1.0 - mask_3d) + facet_color * mask_3d

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(1.0))


def render_vibrant_fluid_highway(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 6: Dynamic 3D Flowing Multi-Spectrum Fluid Ribbon (Lime-Orange-Cyan-Violet)."""
    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    # Dark background
    base = np.zeros((h, w, 3), dtype=np.float32) + np.array([12, 14, 18])

    # Dynamic S-curve ribbon
    freq = 2.0 + (seed % 3) * 0.4
    center_y = 0.52 + np.sin(nx * freq * np.pi + (seed % 628) / 100.0) * 0.28
    d = ny - center_y
    thick = 0.15

    in_ribbon = np.abs(d) <= thick
    # Normalized position across ribbon width (-1 to +1)
    u = np.clip(d / thick, -1.0, 1.0)

    # Multi-band vivid gradient: Lime -> Gold -> Orange -> Violet
    c_lime = np.array([140, 235, 45])
    c_gold = np.array([255, 205, 30])
    c_orange = np.array([255, 75, 35])
    c_violet = np.array([150, 40, 220])

    t = (u + 1.0) / 2.0  # 0 to 1
    ribbon_col = np.zeros((h, w, 3), dtype=np.float32)
    s1 = t < 0.33
    s2 = (t >= 0.33) & (t < 0.66)
    s3 = t >= 0.66

    f1 = t[s1] / 0.33
    ribbon_col[s1] = c_lime * (1.0 - f1[..., None]) + c_gold * f1[..., None]
    f2 = (t[s2] - 0.33) / 0.33
    ribbon_col[s2] = c_gold * (1.0 - f2[..., None]) + c_orange * f2[..., None]
    f3 = (t[s3] - 0.66) / 0.34
    ribbon_col[s3] = c_orange * (1.0 - f3[..., None]) + c_violet * f3[..., None]

    # Cylindrical volume 3D lighting
    vol = np.sqrt(np.maximum(0.0, 1.0 - u**2))[..., None]
    ribbon_col = ribbon_col * (0.45 + 0.55 * vol)

    # Soft drop shadow below ribbon
    shadow = np.clip(1.0 - np.abs(d - (thick + 0.05)) / 0.08, 0.0, 1.0) ** 2.0
    base *= (1.0 - shadow[..., None] * 0.6)

    m = in_ribbon[..., None].astype(np.float32)
    base = base * (1.0 - m) + ribbon_col * m

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(1.2))


def render_liquid_glass_orbs(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 7: Iridescent Floating Glass Orbs with Chromatic Caustics and Specular Glints."""
    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    # Deep violet-indigo gradient background
    base = np.array([8, 12, 28]) * (1.0 - ny[..., None]) + np.array([2, 4, 12]) * ny[..., None]

    np.random.seed(seed % (2**31))
    orbs = [
        {"x": 0.38, "y": 0.42, "r": 0.22, "hue": 0.55},
        {"x": 0.68, "y": 0.65, "r": 0.16, "hue": 0.85},
        {"x": 0.25, "y": 0.72, "r": 0.12, "hue": 0.12},
    ]

    for orb in orbs:
        ox = orb["x"] + np.random.uniform(-0.04, 0.04)
        oy = orb["y"] + np.random.uniform(-0.04, 0.04)
        orad = orb["r"] * min(w, h)
        odist = np.sqrt((x - ox * w)**2 + (y - oy * h)**2)
        in_orb = odist <= orad
        norm_d = np.clip(odist / orad, 0.0, 1.0)

        # Fresnel glass ring
        fresnel = (norm_d ** 3.5)[..., None]
        col_rgb = np.array(colorsys.hsv_to_rgb(orb["hue"], 0.75, 0.95)) * 255
        glow = fresnel * col_rgb * 1.5

        # Specular glint
        gx = (ox - 0.06) * w
        gy = (oy - 0.06) * h
        gdist = np.sqrt((x - gx)**2 + (y - gy)**2)
        spec = (np.clip(1.0 - gdist / (orad * 0.3), 0.0, 1.0) ** 3.0)[..., None] * np.array([255, 255, 255])

        m = in_orb[..., None].astype(np.float32)
        base = base * (1.0 - m * 0.4) + (glow + spec) * m

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(1.0))


def render_cosmic_nebula_starfield(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 8: Deep Space Galactic Nebula with Swirling Star Dust and Diffraction Spikes."""
    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    base = np.zeros((h, w, 3), dtype=np.float32) + np.array([4, 2, 8])

    # Multi-frequency harmonic swirling nebula clouds
    np.random.seed(seed % (2**31))
    cx = 0.50
    cy = 0.50
    dx = nx - cx
    dy = ny - cy
    angle = np.arctan2(dy, dx)
    r = np.sqrt(dx**2 + dy**2)

    spiral = np.sin(angle * 3.0 + r * 14.0 + (seed % 10)) * 0.5 + 0.5
    cloud_mask = (np.exp(-r / 0.42) * spiral)[..., None]

    c_magenta = np.array([220, 45, 160])
    c_cyan = np.array([45, 175, 245])
    c_purp = np.array([130, 40, 235])

    nebula = c_magenta * cloud_mask * 0.6 + c_cyan * (cloud_mask**2) * 0.8 + c_purp * 0.3 * (1 - r)[..., None]
    base += nebula

    # Starfield with bright focal stars
    for i in range(200):
        sx = np.random.randint(4, w - 4)
        sy = np.random.randint(4, h - 4)
        br = np.random.uniform(100, 255)
        base[sy, sx] += br
        if i < 8: # Bright stars with cross spikes
            for d in range(1, 7):
                base[sy, min(w-1, sx+d)] += br * (1.0 - d/7.0) * 0.7
                base[sy, max(0, sx-d)] += br * (1.0 - d/7.0) * 0.7
                base[min(h-1, sy+d), sx] += br * (1.0 - d/7.0) * 0.7
                base[max(0, sy-d), sx] += br * (1.0 - d/7.0) * 0.7

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))


if __name__ == "__main__":
    w, h = 480, 960
    print("Generating 8 archetype previews...")
    render_celestial_orb(w, h, 101).save(OUTPUT_DIR / "01_celestial_orb.png")
    render_silk_wave_ribbon(w, h, 202).save(OUTPUT_DIR / "02_silk_wave_ribbon.png")
    render_cyber_hexagon_matrix(w, h, 303).save(OUTPUT_DIR / "03_cyber_hexagon_matrix.png")
    render_twilight_mountain_moon(w, h, 404).save(OUTPUT_DIR / "04_twilight_mountain_moon.png")
    render_origami_crystal_facets(w, h, 505).save(OUTPUT_DIR / "05_origami_crystal_facets.png")
    render_vibrant_fluid_highway(w, h, 606).save(OUTPUT_DIR / "06_vibrant_fluid_highway.png")
    render_liquid_glass_orbs(w, h, 707).save(OUTPUT_DIR / "07_liquid_glass_orbs.png")
    render_cosmic_nebula_starfield(w, h, 808).save(OUTPUT_DIR / "08_cosmic_nebula_starfield.png")
    print(f"All 8 previews saved successfully to {OUTPUT_DIR}")
