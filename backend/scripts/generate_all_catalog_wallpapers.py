"""Generate 100% brand-new, high-definition photorealistic front-view phone catalog photos
with unique, beautiful flagship 8K wallpapers inspired by Samsung S23 Ultra and premium stock wallpapers.

Features:
1. 8 Distinct High-End Archetypes:
   - Celestial 3D Luminous Orb / Planet with Radiant Crescent Rim, Halo Aura & Cosmic Stardust
   - Flowing Silk Waves & Luminescent Ribbons with Shimmering Metallic Gold Trims
   - 3D AMOLED Cyber Hexagon / Honeycomb Matrix with Radiant Neon Underglow
   - Atmospheric Twilight Horizon with Mountain Silhouettes, Starfield & Crescent Moon over Water
   - Architectural Folded Crystal Facets & Origami in Champagne Gold & Titanium
   - Dynamic 3D Flowing Multi-Spectrum Fluid Ribbon Highway
   - Iridescent Liquid Glass Bubbles with Chromatic Dispersion & Specular Glints
   - Deep Galactic Swirling Nebula with Star Clusters & Diffraction Spikes
2. 100% UNIQUE Wallpaper for every single phone:
   - Every model has a deterministic seed derived from brand, model, and filename
   - Colors, angles, ripples, orbits, facets, and particles are uniquely computed
3. Complete catalog coverage (Samsung, Apple, Google, OnePlus, Xiaomi, POCO, Vivo, Oppo, Realme, Motorola, Nothing, iQOO, Asus ROG, Tecno, Infinix, Lava).
4. Multi-threaded rendering using ThreadPoolExecutor for high-speed generation.
"""

from __future__ import annotations

import colorsys
import concurrent.futures
import hashlib
import math
import os
import shutil
import sys
import time
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import numpy as np

ROOT = Path(__file__).resolve().parents[2]
BACKEND_DIR = ROOT / "backend" / "public" / "images" / "phones"
ADMIN_DIR = ROOT / "admin-web" / "public" / "phones"
ADMIN_DIST_DIR = ROOT / "admin-web" / "dist" / "phones"
BACKEND_ADMIN_DIST_DIR = ROOT / "backend" / "admin-dist" / "phones"
BACKEND_PUBLIC_ADMIN_DIST_DIR = ROOT / "backend" / "public" / "admin-dist" / "phones"
ANDROID_DRAWABLE_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable"
CANVAS_SIZE = 1024

PHONE_SPECS = {
    # Generic & Categories
    "category_phone.png": ("Generic", "Smartphone Category", "center_punch", "rounded", (45, 48, 52)),
    "phone_placeholder.png": ("Generic", "Phone Showcase", "center_punch", "rounded", (45, 48, 52)),
    "phone_flip.png": ("Generic", "Flip Smartphone", "center_punch", "flip", (42, 45, 50)),
    "phone_foldable.png": ("Generic", "Foldable Smartphone", "under_display", "foldable", (40, 42, 46)),

    # Apple Brand & Models
    "phone_apple.png": ("Apple", "iPhone Flagship", "dynamic_island", "rounded", (58, 56, 52)),
    "phone_iphone16_promax.png": ("Apple", "iPhone 16 Pro Max", "dynamic_island", "rounded", (62, 58, 52)),
    "phone_iphone16_pro.png": ("Apple", "iPhone 16 Pro", "dynamic_island", "rounded", (48, 50, 54)),
    "phone_iphone16_plus.png": ("Apple", "iPhone 16 Plus", "dynamic_island", "rounded", (38, 55, 75)),
    "phone_iphone16.png": ("Apple", "iPhone 16", "dynamic_island", "rounded", (35, 65, 60)),
    "phone_iphone15_pro.png": ("Apple", "iPhone 15 Pro", "dynamic_island", "rounded", (50, 52, 56)),
    "phone_iphone15.png": ("Apple", "iPhone 15", "dynamic_island", "rounded", (65, 50, 58)),
    "phone_iphone_se4.png": ("Apple", "iPhone SE 4", "notch", "rounded", (52, 54, 58)),

    # Samsung Galaxy Brand & Models
    "phone_samsung.png": ("Samsung", "Galaxy Signature", "center_punch", "sharp", (52, 55, 60)),
    "phone_samsung_s26_ultra.png": ("Samsung", "Galaxy S26 Ultra", "center_punch", "sharp", (50, 54, 62)),
    "phone_samsung_s26_plus.png": ("Samsung", "Galaxy S26+", "center_punch", "rounded", (48, 46, 55)),
    "phone_samsung_s26.png": ("Samsung", "Galaxy S26", "center_punch", "rounded", (44, 52, 50)),
    "phone_samsung_s26_fe.png": ("Samsung", "Galaxy S26 FE", "center_punch", "rounded", (55, 52, 42)),
    "phone_samsung_s25u.png": ("Samsung", "Galaxy S25 Ultra", "center_punch", "sharp", (52, 56, 62)),
    "phone_samsung_s25plus.png": ("Samsung", "Galaxy S25+", "center_punch", "rounded", (46, 52, 60)),
    "phone_samsung_s25.png": ("Samsung", "Galaxy S25", "center_punch", "rounded", (45, 55, 52)),
    "phone_samsung_s24u.png": ("Samsung", "Galaxy S24 Ultra", "center_punch", "sharp", (52, 50, 58)),
    "phone_samsung_s24fe.png": ("Samsung", "Galaxy S24 FE", "center_punch", "rounded", (42, 52, 55)),
    "phone_samsung_z_fold8_ultra.png": ("Samsung", "Galaxy Z Fold8 Ultra", "under_display", "foldable", (42, 44, 48)),
    "phone_samsung_z_fold8.png": ("Samsung", "Galaxy Z Fold8", "under_display", "foldable", (52, 48, 40)),
    "phone_samsung_z_flip8.png": ("Samsung", "Galaxy Z Flip8", "center_punch", "flip", (55, 45, 52)),
    "phone_samsung_zfold6.png": ("Samsung", "Galaxy Z Fold 6", "under_display", "foldable", (44, 46, 50)),
    "phone_samsung_zflip6.png": ("Samsung", "Galaxy Z Flip 6", "center_punch", "flip", (52, 50, 38)),
    "phone_samsung_a57_5g.png": ("Samsung", "Galaxy A57 5G", "center_punch", "rounded", (44, 50, 58)),
    "phone_samsung_a37_5g.png": ("Samsung", "Galaxy A37 5G", "center_punch", "rounded", (48, 45, 55)),
    "phone_samsung_a27_5g.png": ("Samsung", "Galaxy A27 5G", "center_punch", "rounded", (42, 52, 46)),
    "phone_samsung_m47_5g.png": ("Samsung", "Galaxy M47 5G", "center_punch", "rounded", (40, 48, 58)),
    "phone_samsung_f70_pro_5g.png": ("Samsung", "Galaxy F70 Pro 5G", "center_punch", "rounded", (42, 52, 45)),
    "phone_samsung_a55.png": ("Samsung", "Galaxy A55 5G", "center_punch", "rounded", (45, 50, 58)),

    # Google Pixel Brand & Models
    "phone_pixel.png": ("Google", "Pixel Series", "center_punch", "rounded", (46, 48, 52)),
    "phone_google_pixel_11_pro_fold.png": ("Google", "Pixel 11 Pro Fold", "under_display", "foldable", (44, 46, 48)),
    "phone_google_pixel_11_pro_xl.png": ("Google", "Pixel 11 Pro XL", "center_punch", "rounded", (50, 50, 48)),
    "phone_google_pixel_11_pro.png": ("Google", "Pixel 11 Pro", "center_punch", "rounded", (52, 48, 45)),
    "phone_google_pixel_11.png": ("Google", "Pixel 11", "center_punch", "rounded", (45, 52, 48)),
    "phone_google_pixel_10a.png": ("Google", "Pixel 10a", "center_punch", "rounded", (52, 46, 50)),
    "phone_pixel_9pro_fold.png": ("Google", "Pixel 9 Pro Fold", "under_display", "foldable", (44, 45, 48)),
    "phone_pixel_9pro_xl.png": ("Google", "Pixel 9 Pro XL", "center_punch", "rounded", (48, 50, 48)),
    "phone_pixel_9pro.png": ("Google", "Pixel 9 Pro", "center_punch", "rounded", (52, 46, 48)),
    "phone_pixel_9.png": ("Google", "Pixel 9", "center_punch", "rounded", (55, 48, 50)),
    "phone_pixel_8pro.png": ("Google", "Pixel 8 Pro", "center_punch", "rounded", (42, 50, 58)),
    "phone_pixel_8a.png": ("Google", "Pixel 8a", "center_punch", "rounded", (45, 52, 48)),

    # OnePlus Brand & Models
    "phone_oneplus.png": ("OnePlus", "OnePlus Signature", "center_punch", "rounded", (42, 50, 45)),
    "phone_oneplus_13.png": ("OnePlus", "OnePlus 13", "center_punch", "rounded", (44, 52, 46)),
    "phone_oneplus_13r.png": ("OnePlus", "OnePlus 13R", "center_punch", "rounded", (46, 48, 52)),
    "phone_oneplus_13t.png": ("OnePlus", "OnePlus 13T", "center_punch", "rounded", (48, 46, 54)),
    "phone_oneplus_13s.png": ("OnePlus", "OnePlus 13S", "center_punch", "rounded", (52, 44, 48)),
    "phone_oneplus_12.png": ("OnePlus", "OnePlus 12", "center_punch", "rounded", (40, 54, 48)),
    "phone_oneplus_12r.png": ("OnePlus", "OnePlus 12R", "center_punch", "rounded", (45, 48, 54)),
    "phone_oneplus_open.png": ("OnePlus", "OnePlus Open", "under_display", "foldable", (42, 44, 48)),
    "phone_oneplus_nord_ce5.png": ("OnePlus", "OnePlus Nord CE 5", "left_punch", "rounded", (48, 50, 54)),
    "phone_oneplus_nord4.png": ("OnePlus", "OnePlus Nord 4", "center_punch", "rounded", (46, 48, 52)),
    "phone_oneplus_nordce4.png": ("OnePlus", "OnePlus Nord CE 4", "left_punch", "rounded", (44, 50, 52)),

    # Xiaomi Brand & Models
    "phone_xiaomi.png": ("Xiaomi", "Xiaomi Flagship", "center_punch", "rounded", (45, 48, 52)),
    "phone_xiaomi_15_ultra.png": ("Xiaomi", "Xiaomi 15 Ultra", "center_punch", "rounded", (40, 44, 50)),
    "phone_xiaomi_15_pro.png": ("Xiaomi", "Xiaomi 15 Pro", "center_punch", "rounded", (46, 48, 54)),
    "phone_xiaomi_15.png": ("Xiaomi", "Xiaomi 15", "center_punch", "rounded", (48, 50, 52)),
    "phone_xiaomi_14_ultra.png": ("Xiaomi", "Xiaomi 14 Ultra", "center_punch", "rounded", (42, 44, 48)),
    "phone_xiaomi_14_civi.png": ("Xiaomi", "Xiaomi 14 Civi", "dual_center_pill", "rounded", (54, 46, 52)),
    "phone_xiaomi_14.png": ("Xiaomi", "Xiaomi 14", "center_punch", "rounded", (46, 48, 52)),
    "phone_xiaomi_mix_fold4.png": ("Xiaomi", "Xiaomi Mix Fold 4", "under_display", "foldable", (42, 45, 50)),
    "phone_xiaomi_mix_flip.png": ("Xiaomi", "Xiaomi Mix Flip", "center_punch", "flip", (50, 46, 52)),
    "phone_redmi_note14_proplus.png": ("Xiaomi", "Redmi Note 14 Pro+", "center_punch", "rounded", (44, 48, 52)),
    "phone_redmi_note14_pro.png": ("Xiaomi", "Redmi Note 14 Pro", "center_punch", "rounded", (46, 46, 50)),
    "phone_redmi_note13_proplus.png": ("Xiaomi", "Redmi Note 13 Pro+", "center_punch", "rounded", (48, 46, 52)),
    "phone_redmi_note13_pro.png": ("Xiaomi", "Redmi Note 13 Pro", "center_punch", "rounded", (44, 48, 50)),
    "phone_redmi_k80_pro.png": ("Xiaomi", "Redmi K80 Pro", "center_punch", "rounded", (40, 45, 52)),
    "phone_redmi_k80.png": ("Xiaomi", "Redmi K80", "center_punch", "rounded", (44, 46, 50)),

    # POCO Brand & Models
    "phone_poco.png": ("POCO", "POCO Speed Hub", "center_punch", "rounded", (46, 46, 42)),
    "phone_poco_f6pro.png": ("POCO", "POCO F6 Pro", "center_punch", "rounded", (42, 45, 50)),
    "phone_poco_f6.png": ("POCO", "POCO F6", "center_punch", "rounded", (46, 48, 50)),
    "phone_poco_x6pro.png": ("POCO", "POCO X6 Pro", "center_punch", "rounded", (50, 48, 38)),
    "phone_poco_m6pro.png": ("POCO", "POCO M6 Pro", "center_punch", "rounded", (44, 46, 48)),

    # Vivo Brand & Models
    "phone_vivo.png": ("Vivo", "Vivo Flagship Studio", "center_punch", "rounded", (44, 48, 54)),
    "phone_vivo_x300_ultra.png": ("Vivo", "Vivo X300 Ultra", "center_punch", "rounded", (40, 44, 52)),
    "phone_vivo_x300_fe.png": ("Vivo", "Vivo X300 FE", "center_punch", "rounded", (46, 48, 54)),
    "phone_vivo_x200pro.png": ("Vivo", "Vivo X200 Pro", "center_punch", "rounded", (42, 46, 54)),
    "phone_vivo_x200t.png": ("Vivo", "Vivo X200T", "center_punch", "rounded", (45, 48, 52)),
    "phone_vivo_x200.png": ("Vivo", "Vivo X200", "center_punch", "rounded", (46, 48, 52)),
    "phone_vivo_x100pro.png": ("Vivo", "Vivo X100 Pro", "center_punch", "rounded", (42, 45, 52)),
    "phone_vivo_x_fold6.png": ("Vivo", "Vivo X Fold 6", "under_display", "foldable", (42, 44, 48)),
    "phone_vivo_v70_elite.png": ("Vivo", "Vivo V70 Elite", "center_punch", "rounded", (48, 46, 52)),
    "phone_vivo_v70_fe.png": ("Vivo", "Vivo V70 FE", "center_punch", "rounded", (52, 48, 44)),
    "phone_vivo_v70.png": ("Vivo", "Vivo V70", "center_punch", "rounded", (46, 48, 52)),
    "phone_vivo_v80.png": ("Vivo", "Vivo V80", "center_punch", "rounded", (48, 46, 54)),
    "phone_vivo_v40pro.png": ("Vivo", "Vivo V40 Pro", "center_punch", "rounded", (44, 48, 52)),
    "phone_vivo_v40.png": ("Vivo", "Vivo V40", "center_punch", "rounded", (48, 46, 50)),
    "phone_vivo_v30pro.png": ("Vivo", "Vivo V30 Pro", "center_punch", "rounded", (46, 48, 50)),
    "phone_vivo_s2_fe.png": ("Vivo", "Vivo S2 FE", "center_punch", "rounded", (50, 48, 44)),
    "phone_vivo_s2.png": ("Vivo", "Vivo S2", "center_punch", "rounded", (48, 46, 52)),
    "phone_vivo_t5_pro_5g.png": ("Vivo", "Vivo T5 Pro 5G", "center_punch", "rounded", (44, 48, 50)),
    "phone_vivo_t5.png": ("Vivo", "Vivo T5", "center_punch", "rounded", (46, 46, 48)),
    "phone_vivo_t3ultra.png": ("Vivo", "Vivo T3 Ultra", "center_punch", "rounded", (44, 48, 52)),
    "phone_vivo_y200.png": ("Vivo", "Vivo Y200", "center_punch", "rounded", (46, 48, 50)),

    # Oppo Brand & Models
    "phone_oppo.png": ("Oppo", "Oppo Aesthetic", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_find_x9_ultra.png": ("Oppo", "Oppo Find X9 Ultra", "center_punch", "rounded", (42, 46, 52)),
    "phone_oppo_find_x9s.png": ("Oppo", "Oppo Find X9s", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_findx8_pro.png": ("Oppo", "Oppo Find X8 Pro", "center_punch", "rounded", (44, 46, 52)),
    "phone_oppo_findx8.png": ("Oppo", "Oppo Find X8", "center_punch", "rounded", (46, 48, 50)),
    "phone_oppo_findn3flip.png": ("Oppo", "Oppo Find N3 Flip", "center_punch", "flip", (52, 46, 48)),
    "phone_oppo_reno16c_5g.png": ("Oppo", "Oppo Reno 16c 5G", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_reno16_5g.png": ("Oppo", "Oppo Reno 16 5G", "center_punch", "rounded", (48, 46, 52)),
    "phone_oppo_reno15_pro_mini_5g.png": ("Oppo", "Oppo Reno 15 Pro Mini 5G", "center_punch", "rounded", (50, 46, 50)),
    "phone_oppo_reno15_pro_5g.png": ("Oppo", "Oppo Reno 15 Pro 5G", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_reno15c_5g.png": ("Oppo", "Oppo Reno 15c 5G", "center_punch", "rounded", (48, 48, 50)),
    "phone_oppo_reno15_5g.png": ("Oppo", "Oppo Reno 15 5G", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_reno13pro.png": ("Oppo", "Oppo Reno 13 Pro", "center_punch", "rounded", (48, 46, 54)),
    "phone_oppo_reno12pro.png": ("Oppo", "Oppo Reno 12 Pro", "center_punch", "rounded", (46, 48, 52)),
    "phone_oppo_f33_pro_5g.png": ("Oppo", "Oppo F33 Pro 5G", "center_punch", "rounded", (44, 48, 50)),
    "phone_oppo_f33_5g.png": ("Oppo", "Oppo F33 5G", "center_punch", "rounded", (46, 48, 50)),
    "phone_oppo_a6_pro_5g.png": ("Oppo", "Oppo A6 Pro 5G", "center_punch", "rounded", (46, 48, 52)),

    # Realme Brand & Models
    "phone_realme.png": ("Realme", "Realme Flagship", "center_punch", "rounded", (46, 48, 44)),
    "phone_realme_gt7p.png": ("Realme", "Realme GT 7 Pro", "center_punch", "rounded", (50, 46, 40)),
    "phone_realme_gt6.png": ("Realme", "Realme GT 6", "center_punch", "rounded", (46, 48, 52)),
    "phone_realme_gt6t.png": ("Realme", "Realme GT 6T", "center_punch", "rounded", (48, 46, 50)),
    "phone_realme_14proplus.png": ("Realme", "Realme 14 Pro+", "center_punch", "rounded", (52, 46, 44)),
    "phone_realme_14_pro_lite.png": ("Realme", "Realme 14 Pro Lite", "center_punch", "rounded", (46, 48, 52)),
    "phone_realme_14_5g.png": ("Realme", "Realme 14 5G", "center_punch", "rounded", (48, 48, 50)),
    "phone_realme_13proplus.png": ("Realme", "Realme 13 Pro+", "center_punch", "rounded", (52, 48, 42)),
    "phone_realme_12proplus.png": ("Realme", "Realme 12 Pro+", "center_punch", "rounded", (48, 46, 50)),
    "phone_realme_p2pro.png": ("Realme", "Realme P2 Pro", "center_punch", "rounded", (46, 48, 46)),
    "phone_realme_p1pro.png": ("Realme", "Realme P1 Pro", "center_punch", "rounded", (46, 48, 48)),

    # Motorola Brand & Models
    "phone_motorola.png": ("Motorola", "Motorola Edge", "center_punch", "rounded", (52, 45, 40)),
    "phone_motorola_razr_fold.png": ("Motorola", "Motorola Razr Fold", "under_display", "foldable", (45, 42, 48)),
    "phone_moto_razr50u.png": ("Motorola", "Moto Razr 50 Ultra", "center_punch", "flip", (54, 45, 40)),
    "phone_moto_razr50.png": ("Motorola", "Moto Razr 50", "center_punch", "flip", (46, 48, 52)),
    "phone_motorola_signature.png": ("Motorola", "Motorola Signature", "center_punch", "rounded", (52, 46, 40)),
    "phone_moto_edge50u.png": ("Motorola", "Moto Edge 50 Ultra", "center_punch", "rounded", (50, 45, 40)),
    "phone_moto_edge50p.png": ("Motorola", "Moto Edge 50 Pro", "center_punch", "rounded", (48, 44, 52)),
    "phone_motorola_edge_70_max.png": ("Motorola", "Motorola Edge 70 Max", "center_punch", "rounded", (50, 45, 40)),
    "phone_motorola_edge_70_pro_plus.png": ("Motorola", "Motorola Edge 70 Pro+", "center_punch", "rounded", (46, 48, 52)),
    "phone_motorola_edge_70_pro.png": ("Motorola", "Motorola Edge 70 Pro", "center_punch", "rounded", (48, 44, 52)),
    "phone_motorola_edge_70_fusion.png": ("Motorola", "Motorola Edge 70 Fusion", "center_punch", "rounded", (40, 50, 54)),

    # Nothing Brand & Models
    "phone_nothing.png": ("Nothing", "Nothing Studio", "center_punch", "rounded", (48, 50, 54)),
    "phone_nothing_1.png": ("Nothing", "Nothing Phone (1)", "left_punch", "rounded", (48, 50, 52)),
    "phone_nothing_2.png": ("Nothing", "Nothing Phone (2)", "center_punch", "rounded", (46, 48, 50)),
    "phone_nothing_2a.png": ("Nothing", "Nothing Phone (2a)", "center_punch", "rounded", (50, 52, 54)),
    "phone_nothing_2a_plus.png": ("Nothing", "Nothing Phone (2a) Plus", "center_punch", "rounded", (48, 50, 52)),
    "phone_nothing_4a_pro.png": ("Nothing", "Nothing Phone (4a) Pro", "center_punch", "rounded", (46, 48, 52)),
    "phone_nothing_4a.png": ("Nothing", "Nothing Phone (4a)", "center_punch", "rounded", (48, 50, 52)),
    "phone_nothing_4b.png": ("Nothing", "Nothing Phone (4b)", "center_punch", "rounded", (48, 48, 52)),

    # iQOO Brand & Models
    "phone_iqoo.png": ("iQOO", "iQOO Gaming Hub", "center_punch", "rounded", (42, 45, 52)),
    "phone_iqoo_15.png": ("iQOO", "iQOO 15", "center_punch", "rounded", (42, 46, 54)),
    "phone_iqoo_15r.png": ("iQOO", "iQOO 15R", "center_punch", "rounded", (46, 48, 52)),
    "phone_iqoo_13.png": ("iQOO", "iQOO 13", "center_punch", "rounded", (42, 46, 54)),
    "phone_iqoo_neo10.png": ("iQOO", "iQOO Neo 10", "center_punch", "rounded", (54, 45, 38)),
    "phone_iqoo_neo9pro.png": ("iQOO", "iQOO Neo 9 Pro", "center_punch", "rounded", (52, 42, 44)),
    "phone_iqoo_z11_5g.png": ("iQOO", "iQOO Z11 5G", "center_punch", "rounded", (42, 50, 48)),
    "phone_iqoo_z9turbo.png": ("iQOO", "iQOO Z9 Turbo", "center_punch", "rounded", (44, 50, 45)),

    # Asus ROG Brand & Models
    "phone_rog.png": ("Asus ROG", "ROG Gaming Studio", "center_punch", "rounded", (38, 40, 45)),
    "phone_rog_7u.png": ("Asus ROG", "ROG Phone 7 Ultimate", "bezel_cam", "rounded", (48, 50, 52)),
    "phone_rog_8.png": ("Asus ROG", "ROG Phone 8", "center_punch", "rounded", (40, 42, 46)),
    "phone_rog_8pro.png": ("Asus ROG", "ROG Phone 8 Pro", "center_punch", "rounded", (38, 40, 44)),
    "phone_rog_9pro.png": ("Asus ROG", "ROG Phone 9 Pro", "center_punch", "rounded", (38, 40, 45)),

    # Infinix Brand & Models
    "phone_infinix.png": ("Infinix", "Infinix Flagship", "center_punch", "rounded", (45, 46, 50)),
    "phone_infinix_gt_50_pro_5g.png": ("Infinix", "Infinix GT 50 Pro 5G", "center_punch", "rounded", (45, 46, 50)),
    "phone_infinix_note_60_pro_pininfarina.png": ("Infinix", "Infinix Note 60 Pro Pininfarina", "center_punch", "rounded", (52, 46, 40)),
    "phone_infinix_note_60_pro_5g.png": ("Infinix", "Infinix Note 60 Pro 5G", "center_punch", "rounded", (44, 46, 52)),

    # Tecno Brand & Models
    "phone_tecno.png": ("Tecno", "Tecno Phantom Signature", "center_punch", "rounded", (45, 48, 52)),
    "phone_tecno_phantom_v_fold2.png": ("Tecno", "Phantom V Fold2 5G", "under_display", "foldable", (42, 45, 48)),
    "phone_tecno_phantom_v_flip2.png": ("Tecno", "Phantom V Flip2 5G", "center_punch", "flip", (48, 46, 52)),
    "phone_tecno_phantom_v_fold.png": ("Tecno", "Phantom V Fold 5G", "under_display", "foldable", (42, 44, 46)),
    "phone_tecno_phantom_x2_pro.png": ("Tecno", "Phantom X2 Pro 5G", "center_punch", "rounded", (54, 42, 38)),
    "phone_tecno_camon_30_premier.png": ("Tecno", "Camon 30 Premier 5G", "center_punch", "rounded", (48, 50, 54)),
    "phone_tecno_camon_30_pro.png": ("Tecno", "Camon 30 Pro 5G", "center_punch", "rounded", (44, 48, 52)),
    "phone_tecno_camon_30.png": ("Tecno", "Camon 30 5G", "center_punch", "rounded", (42, 50, 46)),
    "phone_tecno_camon_20_pro.png": ("Tecno", "Camon 20 Pro 5G", "center_punch", "rounded", (46, 44, 50)),
    "phone_tecno_pova_6_pro.png": ("Tecno", "Pova 6 Pro 5G", "center_punch", "rounded", (40, 48, 44)),
    "phone_tecno_pova_6_neo.png": ("Tecno", "Pova 6 Neo 5G", "center_punch", "rounded", (48, 50, 52)),
    "phone_tecno_pova_5_pro.png": ("Tecno", "Pova 5 Pro 5G", "center_punch", "rounded", (46, 48, 52)),
    "phone_tecno_spark_20_pro_plus.png": ("Tecno", "Spark 20 Pro+", "center_punch", "rounded", (48, 46, 52)),
    "phone_tecno_spark_20.png": ("Tecno", "Spark 20 5G", "center_punch", "rounded", (44, 46, 48)),
    "phone_tecno_pop_8.png": ("Tecno", "Tecno Pop 8", "center_punch", "rounded", (50, 52, 54)),

    # Lava Brand & Models
    "phone_lava.png": ("Lava", "Lava Agni Flagship", "center_punch", "rounded", (52, 42, 38)),
    "phone_lava_agni_3.png": ("Lava", "LAVA Agni 3 5G", "center_punch", "rounded", (48, 44, 40)),
    "phone_lava_agni_2.png": ("Lava", "LAVA Agni 2 5G", "center_punch", "rounded", (46, 48, 52)),
    "phone_lava_blaze_curve.png": ("Lava", "LAVA Blaze Curve 5G", "center_punch", "rounded", (44, 46, 50)),
    "phone_lava_storm_5g.png": ("Lava", "LAVA Storm 5G", "center_punch", "rounded", (42, 48, 52)),
    "phone_lava_yuva_5g.png": ("Lava", "LAVA Yuva 5G", "center_punch", "rounded", (48, 50, 52)),
}


def render_celestial_orb(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 1: 3D Volumetric Celestial Orb with brilliant crescent rim, halo aura & cosmic stardust."""
    palettes = [
        {"bg": np.array([10, 7, 3]), "dark": np.array([55, 36, 18]), "mid": np.array([195, 142, 60]), "crest": np.array([255, 222, 145]), "rim": np.array([255, 255, 242]), "halo": np.array([230, 185, 100]), "star": np.array([255, 242, 185])},
        {"bg": np.array([6, 3, 11]), "dark": np.array([32, 16, 54]), "mid": np.array([115, 62, 185]), "crest": np.array([210, 168, 255]), "rim": np.array([255, 250, 255]), "halo": np.array([175, 120, 250]), "star": np.array([250, 240, 255])},
        {"bg": np.array([4, 6, 16]), "dark": np.array([18, 30, 65]), "mid": np.array([52, 110, 225]), "crest": np.array([135, 210, 255]), "rim": np.array([248, 254, 255]), "halo": np.array([85, 170, 255]), "star": np.array([225, 245, 255])},
        {"bg": np.array([4, 12, 7]), "dark": np.array([16, 44, 28]), "mid": np.array([45, 132, 88]), "crest": np.array([140, 235, 178]), "rim": np.array([245, 255, 248]), "halo": np.array([90, 205, 145]), "star": np.array([220, 255, 235])},
        {"bg": np.array([14, 5, 5]), "dark": np.array([54, 18, 14]), "mid": np.array([210, 72, 58]), "crest": np.array([255, 168, 120]), "rim": np.array([255, 248, 238]), "halo": np.array([248, 110, 80]), "star": np.array([255, 225, 205])},
        {"bg": np.array([3, 10, 14]), "dark": np.array([12, 38, 52]), "mid": np.array([35, 145, 195]), "crest": np.array([120, 235, 255]), "rim": np.array([240, 255, 255]), "halo": np.array([65, 215, 245]), "star": np.array([205, 250, 255])},
        {"bg": np.array([12, 3, 5]), "dark": np.array([50, 12, 22]), "mid": np.array([190, 40, 75]), "crest": np.array([255, 130, 165]), "rim": np.array([255, 245, 248]), "halo": np.array([235, 80, 125]), "star": np.array([255, 215, 230])},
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
        {"bg_top": np.array([24, 4, 18]), "bg_bot": np.array([4, 2, 8]), "silk": np.array([230, 25, 125]), "trim": np.array([255, 215, 110])},
        {"bg_top": np.array([4, 10, 26]), "bg_bot": np.array([2, 4, 12]), "silk": np.array([30, 130, 245]), "trim": np.array([120, 245, 255])},
        {"bg_top": np.array([4, 22, 14]), "bg_bot": np.array([2, 8, 5]), "silk": np.array([30, 185, 110]), "trim": np.array([255, 225, 120])},
        {"bg_top": np.array([20, 6, 28]), "bg_bot": np.array([6, 2, 12]), "silk": np.array([160, 50, 235]), "trim": np.array([255, 145, 100])},
        {"bg_top": np.array([28, 6, 12]), "bg_bot": np.array([8, 2, 4]), "silk": np.array([215, 45, 80]), "trim": np.array([255, 205, 170])},
    ]
    t = themes[seed % len(themes)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    base = t["bg_top"] * (1.0 - ny[..., None]) + t["bg_bot"] * ny[..., None]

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

    hex_size = 44.0 + (seed % 10) * 2.0
    sqrt3 = math.sqrt(3)

    u = x / hex_size
    v = y / (hex_size * sqrt3 * 0.5)

    fx = 0.48 + ((seed % 7) - 3) * 0.02
    fy = 0.52 + (((seed >> 3) % 7) - 3) * 0.02
    r_focal = np.sqrt((nx - fx)**2 + ((ny - fy) * 1.2)**2)
    glow_falloff = np.exp(-r_focal / 0.38)[..., None]

    gx = (u % 1.0) - 0.5
    gy = (v % 1.0) - 0.5
    d_edge = np.maximum(np.abs(gx) * 0.866 + np.abs(gy) * 0.5, np.abs(gy))

    tile_face = np.clip(1.0 - d_edge / 0.44, 0.0, 1.0)
    tile_light = (gx * -0.4 - gy * 0.6)
    tile_shade = np.clip(0.18 + tile_light * 0.15, 0.08, 0.32)[..., None]

    seam = np.clip(1.0 - np.abs(d_edge - 0.48) / 0.06, 0.0, 1.0) ** 3.0
    seam_glow = seam[..., None] * glow_falloff * glow_col * 2.4

    base = (np.array([22, 24, 28]) * tile_shade * (tile_face[..., None] > 0.05)) + seam_glow
    base += glow_falloff * glow_col * 0.14

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.85))


def render_twilight_mountain_moon(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 4: Cinematic Twilight Crescent Moon & Mountains over Calm Reflective Water."""
    sky_themes = [
        {"top": np.array([6, 5, 14]), "mid": np.array([45, 18, 52]), "bot": np.array([210, 75, 55]), "moon": np.array([255, 235, 215])},
        {"top": np.array([4, 8, 22]), "mid": np.array([24, 38, 75]), "bot": np.array([235, 135, 65]), "moon": np.array([255, 245, 220])},
        {"top": np.array([10, 4, 16]), "mid": np.array([55, 14, 40]), "bot": np.array([245, 95, 90]), "moon": np.array([255, 230, 240])},
    ]
    st = sky_themes[seed % len(sky_themes)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    horizon_y = 0.68
    sky_t = np.clip(ny / horizon_y, 0.0, 1.0)[..., None]
    sky = (st["top"] * (1.0 - sky_t) + st["mid"] * sky_t) * (1.0 - sky_t**2) + st["bot"] * (sky_t**2)

    np.random.seed(seed % (2**31))
    for _ in range(160):
        sx = np.random.randint(4, w - 4)
        sy = np.random.randint(4, int(horizon_y * h * 0.8))
        bright = np.random.uniform(140, 255)
        sky[sy, sx] = np.maximum(sky[sy, sx], bright)
        sky[sy-1:sy+2, sx] = np.maximum(sky[sy-1:sy+2, sx], bright * 0.4)
        sky[sy, sx-1:sx+2] = np.maximum(sky[sy, sx-1:sx+2], bright * 0.4)

    mx = int(w * 0.72)
    my = int(h * 0.38)
    mrad = 34
    mdx = x - mx
    mdy = y - my
    mdist = np.sqrt(mdx**2 + mdy**2)
    inner_mdist = np.sqrt((mdx + 10)**2 + (mdy - 2)**2)
    moon_mask = ((mdist <= mrad) & (inner_mdist >= mrad * 0.86)).astype(np.float32)
    moon_halo = np.exp(-mdist / 45.0)[..., None] * st["moon"] * 0.55
    sky += moon_halo + moon_mask[..., None] * st["moon"] * 1.3

    m1_curve = horizon_y - 0.12 + np.sin(nx * 5.0) * 0.05 + np.sin(nx * 12.0) * 0.02
    ridge1 = (ny >= m1_curve) & (ny <= horizon_y)
    sky[ridge1] = sky[ridge1] * 0.45 + np.array([28, 18, 35]) * 0.55

    m2_curve = horizon_y - 0.06 + np.sin(nx * 4.2 + 1.5) * 0.06 + np.sin(nx * 18.0) * 0.015
    ridge2 = (ny >= m2_curve) & (ny <= horizon_y)
    sky[ridge2] = np.array([12, 10, 18])

    water = ny > horizon_y
    refl_y = np.clip((2 * horizon_y - ny), 0, horizon_y)
    refl_idx = (refl_y * (h - 1)).astype(int)
    ripple = (np.sin(ny * 160.0 + nx * 20.0) * 0.15 + 0.85)[..., None]
    water_col = sky[refl_idx, (x).astype(int)] * 0.45 * ripple + np.array([4, 6, 12]) * 0.55
    sky[water] = water_col[water]

    img = Image.fromarray(np.clip(sky, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))


def render_origami_crystal_facets(w: int, h: int, seed: int) -> Image.Image:
    """Archetype 5: Geometric Origami & Folded Crystal Prisms (Champagne Gold & Titanium)."""
    metal_tones = [
        {"base": np.array([195, 168, 120]), "highlight": np.array([255, 245, 210]), "dark": np.array([48, 40, 28])},
        {"base": np.array([140, 155, 175]), "highlight": np.array([240, 248, 255]), "dark": np.array([25, 32, 42])},
        {"base": np.array([185, 125, 105]), "highlight": np.array([255, 220, 205]), "dark": np.array([52, 28, 22])},
    ]
    m = metal_tones[seed % len(metal_tones)]

    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    base = np.zeros((h, w, 3), dtype=np.float32) + m["dark"] * 0.6

    fx = 0.52 + ((seed % 5) - 2) * 0.04
    fy = 0.48 + (((seed >> 3) % 5) - 2) * 0.04

    for i in range(6):
        ang1 = (i / 6.0) * 2 * np.pi + (seed % 60) / 100.0
        ang2 = ((i + 1) / 6.0) * 2 * np.pi + (seed % 60) / 100.0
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

    base = np.zeros((h, w, 3), dtype=np.float32) + np.array([12, 14, 18])

    freq = 2.0 + (seed % 3) * 0.4
    center_y = 0.52 + np.sin(nx * freq * np.pi + (seed % 628) / 100.0) * 0.28
    d = ny - center_y
    thick = 0.15

    in_ribbon = np.abs(d) <= thick
    u = np.clip(d / thick, -1.0, 1.0)

    c_lime = np.array([140, 235, 45])
    c_gold = np.array([255, 205, 30])
    c_orange = np.array([255, 75, 35])
    c_violet = np.array([150, 40, 220])

    t = (u + 1.0) / 2.0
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

    vol = np.sqrt(np.maximum(0.0, 1.0 - u**2))[..., None]
    ribbon_col = ribbon_col * (0.45 + 0.55 * vol)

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

        fresnel = (norm_d ** 3.5)[..., None]
        col_rgb = np.array(colorsys.hsv_to_rgb(orb["hue"], 0.75, 0.95)) * 255
        glow = fresnel * col_rgb * 1.5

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

    np.random.seed(seed % (2**31))
    cx, cy = 0.50, 0.50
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

    for i in range(200):
        sx = np.random.randint(4, w - 4)
        sy = np.random.randint(4, h - 4)
        br = np.random.uniform(100, 255)
        base[sy, sx] += br
        if i < 8:
            for d in range(1, 7):
                base[sy, min(w-1, sx+d)] += br * (1.0 - d/7.0) * 0.7
                base[sy, max(0, sx-d)] += br * (1.0 - d/7.0) * 0.7
                base[min(h-1, sy+d), sx] += br * (1.0 - d/7.0) * 0.7
                base[max(0, sy-d), sx] += br * (1.0 - d/7.0) * 0.7

    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(0.75))


def render_prismatic_butterfly_wings(w: int, h: int, seed: int) -> Image.Image:
    """Samsung Galaxy Z Fold signature: unfolded iridescent butterfly wings on pure AMOLED black."""
    base = np.zeros((h, w, 3), dtype=np.float32)
    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    h1 = (seed % 360) / 360.0
    h2 = ((seed >> 6) % 360) / 360.0
    c_wing1 = np.array(colorsys.hsv_to_rgb(h1, 0.65, 0.95), dtype=np.float32) * 255
    c_wing2 = np.array(colorsys.hsv_to_rgb(h2, 0.75, 0.95), dtype=np.float32) * 255
    c_wing3 = np.array(colorsys.hsv_to_rgb((h1 + 0.35) % 1.0, 0.60, 0.95), dtype=np.float32) * 255
    ridge_freq = 40.0 + (seed % 10)

    for side in [-1.0, 1.0]:
        wcx = 0.50 + side * 0.22
        wcy = 0.50
        wdx = (nx - wcx) * side
        wdy = (ny - wcy)
        r = np.sqrt(wdx**2 + (wdy * 1.35)**2)
        theta = np.arctan2(wdy, wdx)
        wing_shape = np.sin(theta * 2.0 + 1.25) * 0.5 + 0.5
        wing_mask = np.clip(1.0 - r / (0.32 + 0.16 * wing_shape), 0.0, 1.0) ** 1.8
        wing_mask = wing_mask[..., None]
        ridges = (np.sin(r * ridge_freq - theta * 6.0) * 0.5 + 0.5) ** 4.0
        ridge_glow = ridges[..., None] * wing_mask

        grad = np.clip(nx + ny * 0.5, 0.0, 1.0)[..., None]
        wing_color = c_wing1 * (1.0 - grad) + c_wing2 * (grad * 0.7) + c_wing3 * 0.3
        base += wing_mask * wing_color * 0.88 + ridge_glow * np.array([255, 248, 235]) * 0.95

    amb_dist = np.sqrt((nx - 0.5)**2 + ((ny - 0.5) * 1.2)**2)
    base += np.exp(-amb_dist / 0.35)[..., None] * np.array([18, 14, 28], dtype=np.float32)
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    return img.filter(ImageFilter.GaussianBlur(1.0))


def render_nothing_dot_matrix(w: int, h: int, seed: int) -> Image.Image:
    """Nothing OS: Iconic monochrome dot-matrix with glowing glyph geometry & ruby red accent."""
    base = np.zeros((h, w, 3), dtype=np.float32) + 18.0
    y, x = np.mgrid[0:h, 0:w]
    nx = x / max(w - 1, 1)
    ny = y / max(h - 1, 1)

    grid_step = 16 + (seed % 8)
    dot_mask = ((x % grid_step == 0) & (y % grid_step == 0)).astype(np.float32)
    base += dot_mask[..., None] * (38.0 + (seed % 14))

    cx = 0.46 + ((seed >> 6) % 9) / 100.0
    cy = 0.40 + ((seed >> 10) % 10) / 100.0
    r1 = 0.18 + ((seed >> 14) % 12) / 100.0
    r2 = 0.32 + ((seed >> 18) % 14) / 100.0
    dist = np.sqrt((nx - cx)**2 + (ny - cy)**2)
    ring1 = np.exp(-((dist - r1)**2) / 0.003)[..., None]
    ring2 = np.exp(-((dist - r2)**2) / 0.004)[..., None]
    base += ring1 * 95.0 + ring2 * 65.0

    accent_x = 0.46 + ((seed >> 22) % 9) / 100.0
    accent_y = 0.40 + ((seed >> 26) % 10) / 100.0
    r_dist = np.sqrt((nx - accent_x)**2 + (ny - accent_y)**2)
    r_glow = np.exp(-r_dist / 0.07)[..., None]
    base += r_glow * np.array([235, 30, 30])
    return Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")


def generate_unique_pro_wallpaper(w: int, h: int, brand: str, model_name: str, filename: str) -> Image.Image:
    """Generate 100% unique, beautiful, flagship wallpaper uniquely seeded for every single model."""
    seed_str = f"{brand}:{model_name}:{filename}"
    digest = hashlib.sha256(seed_str.encode("utf-8")).hexdigest()
    seed = int(digest[:14], 16)

    brand_l = brand.lower()
    fn_l = filename.lower()
    mod_l = model_name.lower()
    is_fold = "fold" in fn_l or "fold" in mod_l or "flip" in fn_l or "flip" in mod_l

    if is_fold:
        if "fold" in fn_l or "fold" in mod_l:
            return render_prismatic_butterfly_wings(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed)

    if "nothing" in brand_l:
        return render_nothing_dot_matrix(w, h, seed)

    # Samsung: Galaxy S-Series, Z-Series, A/M/F series
    if "samsung" in brand_l:
        if any(k in fn_l for k in ["s26_ultra", "s25u", "s24u", "s23u", "s24_ultra", "s25.png", "s26.png"]):
            return render_celestial_orb(w, h, seed)
        elif any(k in fn_l for k in ["fe", "plus", "s26_plus", "s25plus"]):
            return render_twilight_mountain_moon(w, h, seed) if (seed % 2 == 0) else render_cosmic_nebula_starfield(w, h, seed)
        else:
            return render_vibrant_fluid_highway(w, h, seed) if (seed % 2 == 0) else render_liquid_glass_orbs(w, h, seed)

    # Apple: Titanium Pro, Fluid Standard, Twilight SE
    if "apple" in brand_l:
        if "pro" in fn_l or "promax" in fn_l:
            return render_origami_crystal_facets(w, h, seed)
        elif "se" in fn_l:
            return render_twilight_mountain_moon(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed)

    # Google Pixel: Twilight Horizon, Fluid Highway, Liquid Glass
    if "google" in brand_l or "pixel" in brand_l:
        if "pro" in fn_l or "xl" in fn_l:
            return render_twilight_mountain_moon(w, h, seed)
        elif "a" in fn_l:
            return render_liquid_glass_orbs(w, h, seed)
        else:
            return render_vibrant_fluid_highway(w, h, seed)

    # OnePlus: Silk Waves with Golden Trims, Cyber Hexagon
    if "oneplus" in brand_l:
        if any(k in fn_l for k in ["13", "12", "open"]):
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_celestial_orb(w, h, seed)
        else:
            return render_cyber_hexagon_matrix(w, h, seed) if (seed % 2 == 0) else render_vibrant_fluid_highway(w, h, seed)

    # Gaming Powerhouses: Asus ROG, iQOO, POCO
    if any(k in brand_l for k in ["rog", "iqoo", "poco"]):
        return render_cyber_hexagon_matrix(w, h, seed)

    # Xiaomi: Celestial Orbs, Origami Facets, Silk Waves
    if "xiaomi" in brand_l:
        if any(k in fn_l for k in ["15", "14", "ultra"]):
            return render_celestial_orb(w, h, seed) if (seed % 2 == 0) else render_origami_crystal_facets(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_liquid_glass_orbs(w, h, seed)

    # Vivo: Twilight Mountain Moon, Silk Waves, Aura Liquid Glass
    if "vivo" in brand_l:
        if "x" in fn_l or "ultra" in fn_l:
            return render_twilight_mountain_moon(w, h, seed) if (seed % 2 == 0) else render_silk_wave_ribbon(w, h, seed)
        else:
            return render_liquid_glass_orbs(w, h, seed) if (seed % 2 == 0) else render_cosmic_nebula_starfield(w, h, seed)

    # Oppo: Origami Crystals, Celestial Orbs, Silk Waves
    if "oppo" in brand_l:
        if "find" in fn_l:
            return render_origami_crystal_facets(w, h, seed) if (seed % 2 == 0) else render_celestial_orb(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_liquid_glass_orbs(w, h, seed)

    # Realme: Cyber Matrix, Fluid Highway, Silk Waves
    if "realme" in brand_l:
        if "gt" in fn_l:
            return render_cyber_hexagon_matrix(w, h, seed) if (seed % 2 == 0) else render_vibrant_fluid_highway(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_cosmic_nebula_starfield(w, h, seed)

    # Motorola: Celestial Orbs, Origami Facets, Silk Waves
    if "motorola" in brand_l:
        if "ultra" in fn_l or "pro" in fn_l:
            return render_celestial_orb(w, h, seed) if (seed % 2 == 0) else render_origami_crystal_facets(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_vibrant_fluid_highway(w, h, seed)

    # Tecno: Origami Champagne, Cyber Matrix, Celestial Orb
    if "tecno" in brand_l:
        if "phantom" in fn_l:
            return render_origami_crystal_facets(w, h, seed) if (seed % 2 == 0) else render_celestial_orb(w, h, seed)
        elif "pova" in fn_l:
            return render_cyber_hexagon_matrix(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed)

    # Infinix: Cyber Matrix, Silk Waves
    if "infinix" in brand_l:
        if "gt" in fn_l:
            return render_cyber_hexagon_matrix(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed) if (seed % 2 == 0) else render_origami_crystal_facets(w, h, seed)

    # Lava: Fiery Celestial Orb, Silk Wave Ribbon
    if "lava" in brand_l:
        if "agni" in fn_l:
            return render_celestial_orb(w, h, seed)
        else:
            return render_silk_wave_ribbon(w, h, seed)

    archetypes = [
        render_celestial_orb,
        render_silk_wave_ribbon,
        render_cyber_hexagon_matrix,
        render_twilight_mountain_moon,
        render_origami_crystal_facets,
        render_vibrant_fluid_highway,
        render_liquid_glass_orbs,
        render_cosmic_nebula_starfield,
    ]
    return archetypes[seed % len(archetypes)](w, h, seed)


def render_phone_image(
    brand: str,
    model_name: str,
    filename: str,
    cam_type: str,
    corner_style: str,
    frame_color: tuple[int, int, int],
    canvas_size: int = CANVAS_SIZE,
) -> Image.Image:
    """Render a complete, photorealistic front-view phone product shot on white background."""
    canvas = Image.new("RGBA", (canvas_size, canvas_size), (255, 255, 255, 255))

    if corner_style == "sharp":
        dev_w, dev_h = 490, 990
        c_rad = 8
        bezel = 14
    elif corner_style == "foldable":
        dev_w, dev_h = 760, 830
        c_rad = 24
        bezel = 16
    elif corner_style == "flip":
        dev_w, dev_h = 450, 1000
        c_rad = 38
        bezel = 16
    else:
        dev_w, dev_h = 475, 980
        c_rad = 46
        bezel = 14

    dev_x = (canvas_size - dev_w) // 2
    dev_y = (canvas_size - dev_h) // 2 - 10

    # Ground contact shadow
    shadow = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    s_draw = ImageDraw.Draw(shadow)
    sh_w = int(dev_w * 0.85)
    sh_h = 24
    sh_y = dev_y + dev_h + 8
    s_draw.ellipse(
        [canvas_size // 2 - sh_w // 2, sh_y - sh_h // 2, canvas_size // 2 + sh_w // 2, sh_y + sh_h // 2],
        fill=(18, 22, 32, 60),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(18))
    canvas.alpha_composite(shadow)

    # Outer metal frame
    device_layer = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    d_draw = ImageDraw.Draw(device_layer)

    d_draw.rounded_rectangle(
        [dev_x, dev_y, dev_x + dev_w, dev_y + dev_h],
        radius=c_rad,
        fill=frame_color + (255,),
        outline=(85, 90, 100, 255),
        width=2,
    )

    screen_x = dev_x + bezel
    screen_y = dev_y + bezel
    screen_w = dev_w - 2 * bezel
    screen_h = dev_h - 2 * bezel
    s_rad = max(4, c_rad - bezel + 2)

    # Screen bezel border
    d_draw.rounded_rectangle(
        [screen_x - 2, screen_y - 2, screen_x + screen_w + 2, screen_y + screen_h + 2],
        radius=s_rad + 2,
        fill=(10, 12, 16, 255),
    )

    # 100% Unique Wallpaper
    wallpaper = generate_unique_pro_wallpaper(screen_w, screen_h, brand, model_name, filename)
    screen_mask = Image.new("L", (screen_w, screen_h), 0)
    m_draw = ImageDraw.Draw(screen_mask)
    m_draw.rounded_rectangle([0, 0, screen_w, screen_h], radius=s_rad, fill=255)
    device_layer.paste(wallpaper.convert("RGBA"), (screen_x, screen_y), screen_mask)

    # Camera Cutout
    cam_draw = ImageDraw.Draw(device_layer)

    if cam_type == "dynamic_island":
        pw, ph = 100, 30
        px = screen_x + (screen_w - pw) // 2
        py = screen_y + 14
        cam_draw.rounded_rectangle([px, py, px + pw, py + ph], radius=15, fill=(0, 0, 0, 255))
        cam_draw.ellipse([px + pw - 24, py + 6, px + pw - 8, py + 22], fill=(8, 12, 24, 255), outline=(25, 35, 60, 255))
        cam_draw.ellipse([px + 12, py + 9, px + 24, py + 21], fill=(12, 12, 16, 255))

    elif cam_type == "notch":
        nw, nh = 130, 26
        nx = screen_x + (screen_w - nw) // 2
        ny = screen_y
        cam_draw.rounded_rectangle([nx, ny, nx + nw, ny + nh], radius=10, fill=(0, 0, 0, 255))
        cam_draw.ellipse([nx + nw // 2 - 6, ny + 8, nx + nw // 2 + 6, ny + 20], fill=(15, 20, 30, 255))

    elif cam_type == "left_punch":
        cx = screen_x + int(screen_w * 0.12)
        cy = screen_y + 20
        cr = 10
        cam_draw.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(0, 0, 0, 255), outline=(20, 25, 35, 255), width=1)
        cam_draw.ellipse([cx - 4, cy - 4, cx + 2, cy + 2], fill=(12, 22, 45, 255))

    elif cam_type == "center_punch":
        cx = screen_x + screen_w // 2
        cy = screen_y + 18
        cr = 9
        cam_draw.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(0, 0, 0, 255), outline=(20, 25, 35, 255), width=1)
        cam_draw.ellipse([cx - 3, cy - 3, cx + 2, cy + 2], fill=(15, 28, 55, 255))

    elif cam_type == "dual_center_pill":
        pw, ph = 46, 20
        px = screen_x + (screen_w - pw) // 2
        py = screen_y + 16
        cam_draw.rounded_rectangle([px, py, px + pw, py + ph], radius=10, fill=(0, 0, 0, 255))
        cam_draw.ellipse([px + 5, py + 4, px + 17, py + 16], fill=(15, 25, 45, 255))
        cam_draw.ellipse([px + pw - 17, py + 4, px + pw - 5, py + 16], fill=(15, 25, 45, 255))

    elif cam_type == "under_display":
        cx = screen_x + int(screen_w * 0.75)
        cy = screen_y + 24
        cr = 6
        cam_draw.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(20, 25, 35, 75))

    elif cam_type == "bezel_cam":
        cx = dev_x + dev_w // 2 + 50
        cy = dev_y + 7
        cr = 5
        cam_draw.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(15, 22, 35, 255))

    if corner_style == "foldable":
        mid_x = screen_x + screen_w // 2
        cam_draw.line([mid_x, screen_y, mid_x, screen_y + screen_h], fill=(0, 0, 0, 45), width=2)

    spk_w = 60
    spk_x = dev_x + (dev_w - spk_w) // 2
    spk_y = dev_y + 4
    cam_draw.rounded_rectangle([spk_x, spk_y, spk_x + spk_w, spk_y + 3], radius=2, fill=(30, 32, 38, 255))

    canvas.alpha_composite(device_layer)
    return canvas.convert("RGB")


def process_one_phone(item: tuple[str, tuple[str, str, str, str, tuple[int, int, int]]]) -> tuple[str, str]:
    filename, (brand, model, cam, corners, color) = item
    img = render_phone_image(brand, model, filename, cam, corners, color)

    out_path = BACKEND_DIR / filename
    img.save(out_path, "PNG", optimize=True)

    for target_dir in [ADMIN_DIR, ADMIN_DIST_DIR, BACKEND_ADMIN_DIST_DIR, BACKEND_PUBLIC_ADMIN_DIST_DIR]:
        shutil.copy2(out_path, target_dir / filename)

    android_drawables = {
        "phone_apple.png", "phone_infinix.png", "phone_iqoo.png", "phone_motorola.png",
        "phone_nothing.png", "phone_oneplus.png", "phone_oppo.png", "phone_pixel.png",
        "phone_poco.png", "phone_realme.png", "phone_rog.png", "phone_samsung.png",
        "phone_vivo.png", "phone_xiaomi.png", "phone_tecno.png", "phone_lava.png"
    }
    if filename in android_drawables:
        shutil.copy2(out_path, ANDROID_DRAWABLE_DIR / filename)

    file_hash = hashlib.sha256(out_path.read_bytes()).hexdigest()
    return filename, file_hash


def main() -> int:
    t0 = time.time()
    total = len(PHONE_SPECS)
    print(f"Beginning photorealistic front photo generation for {total} phones across all brands...")

    for d in [BACKEND_DIR, ADMIN_DIR, ADMIN_DIST_DIR, BACKEND_ADMIN_DIST_DIR, BACKEND_PUBLIC_ADMIN_DIST_DIR, ANDROID_DRAWABLE_DIR]:
        d.mkdir(parents=True, exist_ok=True)

    generated_hashes = set()
    items = sorted(PHONE_SPECS.items())

    # Multi-threaded execution for fast rendering
    completed = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as executor:
        futures = {executor.submit(process_one_phone, item): item[0] for item in items}
        for future in concurrent.futures.as_completed(futures):
            fn, f_hash = future.result()
            generated_hashes.add(f_hash)
            completed += 1
            if completed % 25 == 0 or completed == total:
                print(f"[{completed:03d}/{total}] Generated {fn} (hash: {f_hash[:8]}...)")

    if len(generated_hashes) != total:
        print(f"Warning: expected {total} unique hashes, got {len(generated_hashes)}")
    else:
        print(f"Verified all {total} images are 100% unique in SHA256!")

    print(f"Completed all {total} HD phone catalog images in {time.time()-t0:.1f}s across all directories!")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

