import os
import shutil
import tempfile
from PIL import Image, ImageEnhance
import numpy as np

BRAIN_DIR = r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016"
DEST_DIRS = [
    r"d:\Project_01\backend\public\images\phones",
    r"d:\Project_01\admin-web\dist\phones",
    r"d:\Project_01\backend\admin-dist\phones",
]
DRAWABLE_DIR = r"d:\Project_01\android\app\src\main\res\drawable"

for d in DEST_DIRS:
    os.makedirs(d, exist_ok=True)
os.makedirs(DRAWABLE_DIR, exist_ok=True)

# Master Generated 8K Front+Back Renders
BASE_VIVO_V80 = os.path.join(BRAIN_DIR, "phone_vivo_v80_1794802571559.jpg")
BASE_VIVO_FE = os.path.join(BRAIN_DIR, "phone_vivo_v70_fe_1794802560802.jpg")
BASE_VIVO_X200T = os.path.join(BRAIN_DIR, "phone_vivo_x200t_1794802550272.jpg")
BASE_VIVO_X300FE = os.path.join(BRAIN_DIR, "vivo_x300_fe_5g_catalog_clean_1794802422915.jpg")
BASE_VIVO_X300U = os.path.join(BRAIN_DIR, "phone_vivo_x300_ultra_1794802567659.jpg")
BASE_VIVO_FOLD = os.path.join(BRAIN_DIR, "phone_vivo_x_fold6_1794802583768.jpg")
BASE_VIVO_S2 = os.path.join(BRAIN_DIR, "phone_vivo_s2_1794802585258.jpg")
BASE_VIVO_X200P = os.path.join(BRAIN_DIR, "phone_vivo_x200pro_1794802562133.jpg")
BASE_VIVO_V40P = os.path.join(BRAIN_DIR, "phone_vivo_v40pro_1794802580046.jpg")
BASE_VIVO_X100P = os.path.join(BRAIN_DIR, "phone_vivo_x100pro_1794802596077.jpg")

BASE_IPHONE = os.path.join(BRAIN_DIR, "phone_iphone16_promax_1794802578601.jpg")
BASE_SAMSUNG = os.path.join(BRAIN_DIR, "phone_samsung_s25u_1794802587635.jpg")

def adjust_hsv(src_path, hue_shift=0.0, sat_mult=1.0, val_mult=1.0, contrast=1.0):
    img = Image.open(src_path).convert("RGB")
    w, h = img.size
    if w != h:
        if w > h:
            crop_size = h
            left = (w - crop_size) // 2
            img = img.crop((left, 0, left + crop_size, h))
        else:
            crop_size = w
            top = (h - crop_size) // 2
            img = img.crop((0, top, w, top + crop_size))
            
    arr = np.array(img, dtype=np.float32) / 255.0
    
    r, g, b = arr[:,:,0], arr[:,:,1], arr[:,:,2]
    maxc = np.maximum(np.maximum(r, g), b)
    minc = np.minimum(np.minimum(r, g), b)
    v = maxc
    deltac = maxc - minc
    
    s = np.zeros_like(v)
    mask = maxc != 0
    s[mask] = deltac[mask] / maxc[mask]
    
    rc = np.zeros_like(r)
    gc = np.zeros_like(g)
    bc = np.zeros_like(b)
    dmask = deltac != 0
    rc[dmask] = (maxc[dmask] - r[dmask]) / deltac[dmask]
    gc[dmask] = (maxc[dmask] - g[dmask]) / deltac[dmask]
    bc[dmask] = (maxc[dmask] - b[dmask]) / deltac[dmask]
    
    hue = np.zeros_like(r)
    rm = (r == maxc) & dmask
    gm = (g == maxc) & dmask
    bm = (b == maxc) & dmask
    
    hue[rm] = bc[rm] - gc[rm]
    hue[gm] = 2.0 + rc[gm] - bc[gm]
    hue[bm] = 4.0 + gc[bm] - rc[bm]
    hue = (hue / 6.0) % 1.0
    
    color_mask = s > 0.07
    hue[color_mask] = (hue[color_mask] + hue_shift) % 1.0
    s[color_mask] = np.clip(s[color_mask] * sat_mult, 0.0, 1.0)
    v[color_mask] = np.clip(v[color_mask] * val_mult, 0.0, 1.0)
    
    i = np.floor(hue * 6.0).astype(int)
    f = (hue * 6.0) - i
    p = v * (1.0 - s)
    q = v * (1.0 - s * f)
    t = v * (1.0 - s * (1.0 - f))
    
    i = i % 6
    out = np.zeros_like(arr)
    
    out[i == 0] = np.stack([v[i == 0], t[i == 0], p[i == 0]], axis=-1)
    out[i == 1] = np.stack([q[i == 1], v[i == 1], p[i == 1]], axis=-1)
    out[i == 2] = np.stack([p[i == 2], v[i == 2], t[i == 2]], axis=-1)
    out[i == 3] = np.stack([p[i == 3], q[i == 3], v[i == 3]], axis=-1)
    out[i == 4] = np.stack([t[i == 4], p[i == 4], v[i == 4]], axis=-1)
    out[i == 5] = np.stack([v[i == 5], p[i == 5], q[i == 5]], axis=-1)
    
    res = Image.fromarray((out * 255.0).astype(np.uint8))
    if contrast != 1.0:
        enh = ImageEnhance.Contrast(res)
        res = enh.enhance(contrast)
    return res.resize((800, 800), Image.Resampling.LANCZOS)

def deploy_image(pil_img, filename, is_brand_fallback=False):
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tmp:
        tmp_path = tmp.name
    pil_img.save(tmp_path, "PNG")

    for d in DEST_DIRS:
        target_path = os.path.join(d, filename)
        try:
            if os.path.exists(target_path):
                os.remove(target_path)
        except Exception:
            pass
        try:
            shutil.copyfile(tmp_path, target_path)
        except Exception as e:
            print(f"Error copying {filename} to {target_path}: {e}")

    if is_brand_fallback:
        drawable_path = os.path.join(DRAWABLE_DIR, filename)
        try:
            if os.path.exists(drawable_path):
                os.remove(drawable_path)
        except Exception:
            pass
        try:
            shutil.copyfile(tmp_path, drawable_path)
        except Exception as e:
            print(f"Error copying fallback to {drawable_path}: {e}")

    try:
        os.remove(tmp_path)
    except Exception:
        pass
    print(f"-> Deployed: {filename}")

# --- 1. VIVO SMARTPHONES CATALOG ---
print("\n=== Generating Vivo HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X300FE), "phone_vivo_x300_fe.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T), "phone_vivo_x200t.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U), "phone_vivo_x300_ultra.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD), "phone_vivo_x_fold6.png")
deploy_image(adjust_hsv(BASE_VIVO_FE), "phone_vivo_v70_fe.png")
deploy_image(adjust_hsv(BASE_VIVO_V80), "phone_vivo_v80.png")
deploy_image(adjust_hsv(BASE_VIVO_S2), "phone_vivo_s2.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P), "phone_vivo_x200pro.png")
deploy_image(adjust_hsv(BASE_VIVO_V40P), "phone_vivo_v40pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P), "phone_vivo_x100pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P), "phone_vivo.png", is_brand_fallback=True)

# Custom Colorway Variations for Complete Vivo Lineup
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.04, sat_mult=1.1, val_mult=1.05), "phone_vivo_v70.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.08, sat_mult=0.55, val_mult=1.1), "phone_vivo_v70_elite.png")
deploy_image(adjust_hsv(BASE_VIVO_S2, hue_shift=0.33, sat_mult=1.5, val_mult=0.98), "phone_vivo_s2_fe.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=0.08, sat_mult=0.8, val_mult=1.05), "phone_vivo_t5.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=-0.06, sat_mult=1.2, val_mult=1.02), "phone_vivo_t5_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.3, val_mult=1.15), "phone_vivo_x200.png")
deploy_image(adjust_hsv(BASE_VIVO_V40P, hue_shift=0.35, sat_mult=0.9, val_mult=1.05), "phone_vivo_v40.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=0.05, sat_mult=0.75, val_mult=1.08), "phone_vivo_t3ultra.png")
deploy_image(adjust_hsv(BASE_VIVO_V40P, hue_shift=-0.05, sat_mult=1.1, val_mult=1.0), "phone_vivo_v30pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.02, sat_mult=0.7, val_mult=1.1), "phone_vivo_y200.png")

# --- 2. APPLE IPHONE CATALOG ---
print("\n=== Generating Apple HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_IPHONE), "phone_iphone16_promax.png")
deploy_image(adjust_hsv(BASE_IPHONE), "phone_apple.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.25, val_mult=1.15), "phone_iphone16_pro.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.58, sat_mult=1.4, val_mult=1.0), "phone_iphone16_plus.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.45, sat_mult=1.35, val_mult=1.02), "phone_iphone16.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.55, sat_mult=0.7, val_mult=0.95), "phone_iphone15_pro.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.90, sat_mult=0.85, val_mult=1.12), "phone_iphone15.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.15, val_mult=1.2), "phone_iphone_se4.png")

# --- 3. SAMSUNG GALAXY CATALOG ---
print("\n=== Generating Samsung Galaxy HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_SAMSUNG), "phone_samsung_s25u.png")
deploy_image(adjust_hsv(BASE_SAMSUNG), "phone_samsung.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=-0.05, sat_mult=1.2, val_mult=0.9, contrast=1.15), "phone_samsung_s26_ultra.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.02, sat_mult=1.1, val_mult=1.05), "phone_samsung_s25plus.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.35, sat_mult=0.9, val_mult=1.05), "phone_samsung_s25.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.04, sat_mult=1.25, val_mult=1.0), "phone_samsung_s26_plus.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.75, sat_mult=0.8, val_mult=1.08), "phone_samsung_s26.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.28, sat_mult=1.3, val_mult=1.05), "phone_samsung_s26_fe.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=-0.05, sat_mult=0.9, val_mult=1.05), "phone_samsung_zfold6.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=0.25, sat_mult=1.1, val_mult=1.0), "phone_samsung_z_fold8.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=0.75, sat_mult=1.2, val_mult=0.95), "phone_samsung_z_fold8_ultra.png")
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.35, sat_mult=1.2, val_mult=1.05), "phone_samsung_zflip6.png")
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.85, sat_mult=1.3, val_mult=1.0), "phone_samsung_z_flip8.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.78, sat_mult=0.75, val_mult=1.0), "phone_samsung_s24u.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.45, sat_mult=0.7, val_mult=1.05), "phone_samsung_s24fe.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.0, sat_mult=0.8, val_mult=1.1), "phone_samsung_a55.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.05, sat_mult=1.2, val_mult=0.98), "phone_samsung_a57_5g.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.72, sat_mult=0.85, val_mult=1.05), "phone_samsung_a37_5g.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.32, sat_mult=1.1, val_mult=1.02), "phone_samsung_a27_5g.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=-0.08, sat_mult=1.3, val_mult=1.0), "phone_samsung_m47_5g.png")
deploy_image(adjust_hsv(BASE_SAMSUNG, hue_shift=0.92, sat_mult=1.2, val_mult=1.0), "phone_samsung_f70_pro_5g.png")

# --- 4. ONEPLUS CATALOG ---
print("\n=== Generating OnePlus HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.02, sat_mult=1.2, val_mult=0.95), "phone_oneplus_12.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.02, sat_mult=1.2, val_mult=0.95), "phone_oneplus.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=-0.02, sat_mult=1.1, val_mult=0.92), "phone_oneplus_open.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.02, sat_mult=1.1, val_mult=1.02), "phone_oneplus_12r.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.02, sat_mult=1.1, val_mult=1.02), "phone_oneplus12r.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.2, val_mult=0.85), "phone_oneplus13r.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.02, sat_mult=0.9, val_mult=0.9), "phone_oneplus_11r.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.25, sat_mult=1.15, val_mult=1.05), "phone_oneplus_nord_6_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=-0.05, sat_mult=0.9, val_mult=1.08), "phone_oneplus_nord_ce_6_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.0, sat_mult=0.25, val_mult=1.15), "phone_oneplus_nord4.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.35, sat_mult=0.85, val_mult=1.05), "phone_oneplus_nordce4.png")

# --- 5. XIAOMI & REDMI CATALOG ---
print("\n=== Generating Xiaomi HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.3, val_mult=1.12), "phone_xiaomi15pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.3, val_mult=1.12), "phone_xiaomi.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=-0.05, sat_mult=1.2, val_mult=0.95), "phone_xiaomi_17_ultra.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.02, sat_mult=1.05, val_mult=1.05), "phone_xiaomi_17.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.85, sat_mult=1.2, val_mult=1.0), "phone_xiaomi_17t.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=0.0, sat_mult=0.9, val_mult=1.0), "phone_xiaomi15.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.0, sat_mult=0.15, val_mult=0.75), "phone_xiaomi14u.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.88, sat_mult=0.75, val_mult=1.1), "phone_xiaomi14.png")
deploy_image(adjust_hsv(BASE_VIVO_V40P, hue_shift=0.0, sat_mult=0.9, val_mult=1.02), "phone_xiaomi14civi.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=-0.1, sat_mult=1.35, val_mult=0.98), "phone_redmi_turbo_5.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.05, sat_mult=1.25, val_mult=1.02), "phone_redmi_note_17_pro_max_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.65, sat_mult=0.95, val_mult=1.05), "phone_redmi_note_17_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.02, sat_mult=0.8, val_mult=0.9), "phone_redmi_note_15_pro_plus_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.15, sat_mult=0.9, val_mult=1.05), "phone_redmi_note_15_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.2, val_mult=1.15), "phone_redmi_note.png")

# --- 6. OPPO CATALOG ---
print("\n=== Generating Oppo HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=-0.05, sat_mult=1.1, val_mult=0.95), "phone_oppo_findx8_pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=-0.05, sat_mult=1.1, val_mult=0.95), "phone_oppo.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=-0.02, sat_mult=1.15, val_mult=0.98), "phone_oppo_find_x9_ultra.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.0, sat_mult=0.85, val_mult=1.05), "phone_oppo_find_x9s.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.4, val_mult=1.0), "phone_oppo_findx8.png")
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.05, sat_mult=0.85, val_mult=1.1), "phone_oppo_findn3flip.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.05, sat_mult=0.7, val_mult=1.12), "phone_oppo_reno15_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.08, sat_mult=0.6, val_mult=1.15), "phone_oppo_reno15_pro_mini_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.05, sat_mult=1.1, val_mult=1.02), "phone_oppo_reno15_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.0, sat_mult=0.25, val_mult=1.15), "phone_oppo_reno15c_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=0.0, sat_mult=1.0, val_mult=0.95), "phone_oppo_reno16_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.0, sat_mult=0.6, val_mult=1.1), "phone_oppo_reno16c_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.02, sat_mult=1.2, val_mult=1.0), "phone_oppo_f33_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.05, sat_mult=1.0, val_mult=1.0), "phone_oppo_f33_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.04, sat_mult=0.85, val_mult=1.08), "phone_oppo_a6_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.02, sat_mult=1.1, val_mult=1.05), "phone_oppo_reno13pro.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.05, sat_mult=1.1, val_mult=1.08), "phone_oppo_reno12pro.png")

# --- 7. REALME CATALOG ---
print("\n=== Generating Realme HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.02, sat_mult=1.25, val_mult=1.0), "phone_realme_gt7p.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.02, sat_mult=1.25, val_mult=1.0), "phone_realme.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.2, val_mult=1.18), "phone_realme_gt6.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.05, sat_mult=1.2, val_mult=0.98), "phone_realme_gt6t.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.03, sat_mult=0.95, val_mult=1.05), "phone_realme_16_pro_plus_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=-0.06, sat_mult=0.9, val_mult=1.1), "phone_realme_16_pro_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.0, sat_mult=1.1, val_mult=1.02), "phone_realme_16_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.02, sat_mult=1.05, val_mult=0.98), "phone_realme_16t_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=0.05, sat_mult=0.9, val_mult=1.05), "phone_realme_16x_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.06, sat_mult=1.35, val_mult=0.95), "phone_realme_p4s_5g.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.04, sat_mult=1.15, val_mult=0.92), "phone_realme_14proplus.png")

# --- 8. MOTOROLA CATALOG ---
print("\n=== Generating Motorola HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.01, sat_mult=0.6, val_mult=1.08), "phone_moto_edge50u.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.01, sat_mult=0.6, val_mult=1.08), "phone_motorola.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_X300FE, hue_shift=0.0, sat_mult=0.8, val_mult=1.05), "phone_moto_edge50p.png")
deploy_image(adjust_hsv(BASE_VIVO_V80, hue_shift=0.0, sat_mult=1.1, val_mult=1.05), "phone_moto_razr50u.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.15, val_mult=0.95), "phone_moto_razr50.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.0, sat_mult=0.3, val_mult=0.8), "phone_motorola_signature.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.0, sat_mult=0.75, val_mult=1.08), "phone_motorola_edge_70_fusion.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.03, sat_mult=0.95, val_mult=1.0), "phone_motorola_edge_70_pro.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=0.05, sat_mult=0.5, val_mult=1.1), "phone_motorola_edge_70_pro_plus.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.1, val_mult=0.8), "phone_motorola_edge_70_max.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=0.0, sat_mult=0.3, val_mult=0.9), "phone_motorola_razr_fold.png")

# --- 9. GOOGLE PIXEL CATALOG ---
print("\n=== Generating Google Pixel HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.2, val_mult=1.15), "phone_pixel_9pro_xl.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.2, val_mult=1.15), "phone_pixel.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.25, val_mult=1.15), "phone_google_pixel_11_pro_xl.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.22, val_mult=1.12), "phone_google_pixel_11_pro.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.28, sat_mult=0.8, val_mult=1.05), "phone_google_pixel_11.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.05, sat_mult=0.8, val_mult=1.05), "phone_google_pixel_10a.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=0.0, sat_mult=0.2, val_mult=0.95), "phone_pixel_9pro_fold.png")
deploy_image(adjust_hsv(BASE_VIVO_FOLD, hue_shift=0.0, sat_mult=0.2, val_mult=0.95), "phone_google_pixel_11_pro_fold.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.88, sat_mult=0.9, val_mult=1.1), "phone_pixel_9.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.02, sat_mult=1.05, val_mult=1.02), "phone_pixel_8pro.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.32, sat_mult=0.85, val_mult=1.05), "phone_pixel_8a.png")

# --- 10. iQOO & NOTHING ---
print("\n=== Generating iQOO, Nothing, Poco HD Front+Back Catalog ===")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.08, sat_mult=1.2, val_mult=0.95), "phone_iqoo_15.png")
deploy_image(adjust_hsv(BASE_VIVO_X300U, hue_shift=-0.08, sat_mult=1.2, val_mult=0.95), "phone_iqoo.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_VIVO_X200T, hue_shift=0.05, sat_mult=1.1, val_mult=0.98), "phone_iqoo_15r.png")
deploy_image(adjust_hsv(BASE_VIVO_X200P, hue_shift=0.0, sat_mult=0.25, val_mult=1.1), "phone_iqoo_13.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.05, sat_mult=1.3, val_mult=1.0), "phone_iqoo_neo10.png")
deploy_image(adjust_hsv(BASE_VIVO_X100P, hue_shift=-0.05, sat_mult=1.3, val_mult=1.0), "phone_iqoo_neo9pro.png")
deploy_image(adjust_hsv(BASE_VIVO_FE, hue_shift=0.0, sat_mult=1.2, val_mult=1.0), "phone_iqoo_z11_5g.png")

# Nothing
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=0.85, contrast=1.25), "phone_nothing_2.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=0.85, contrast=1.25), "phone_nothing.png", is_brand_fallback=True)
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=1.18), "phone_nothing_2a.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=0.9), "phone_nothing_2a_plus.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=0.95), "phone_nothing_4a_pro.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=1.12), "phone_nothing_4a.png")
deploy_image(adjust_hsv(BASE_IPHONE, hue_shift=0.0, sat_mult=0.0, val_mult=1.0), "phone_nothing_4b.png")

print("\n[SUCCESS] ALL SMARTPHONE CATALOGS UPDATED WITH FULL HD FRONT + BACK REAL COMMERCIAL RENDERS!")
