from PIL import Image
import numpy as np
import colorsys

def adjust_hsv(src_path, hue_shift=0.0, sat_mult=1.0, val_mult=1.0):
    img = Image.open(src_path).convert("RGB")
    arr = np.array(img, dtype=np.float32) / 255.0
    h, w, _ = arr.shape
    
    # Vectorized RGB to HSV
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
    
    # Only shift colorful pixels (phone body, screen, camera accents)
    # Background has s < 0.08
    color_mask = s > 0.08
    hue[color_mask] = (hue[color_mask] + hue_shift) % 1.0
    s[color_mask] = np.clip(s[color_mask] * sat_mult, 0.0, 1.0)
    v[color_mask] = np.clip(v[color_mask] * val_mult, 0.0, 1.0)
    
    # Vectorized HSV to RGB
    i = np.floor(hue * 6.0).astype(int)
    f = (hue * 6.0) - i
    p = v * (1.0 - s)
    q = v * (1.0 - s * f)
    t = v * (1.0 - s * (1.0 - f))
    
    i = i % 6
    out = np.zeros_like(arr)
    
    m0 = (i == 0)
    m1 = (i == 1)
    m2 = (i == 2)
    m3 = (i == 3)
    m4 = (i == 4)
    m5 = (i == 5)
    
    out[m0] = np.stack([v[m0], t[m0], p[m0]], axis=-1)
    out[m1] = np.stack([q[m1], v[m1], p[m1]], axis=-1)
    out[m2] = np.stack([p[m2], v[m2], t[m2]], axis=-1)
    out[m3] = np.stack([p[m3], q[m3], v[m3]], axis=-1)
    out[m4] = np.stack([t[m4], p[m4], v[m4]], axis=-1)
    out[m5] = np.stack([v[m5], p[m5], q[m5]], axis=-1)
    
    res = Image.fromarray((out * 255.0).astype(np.uint8))
    return res.resize((800, 800), Image.Resampling.LANCZOS)

# Test creating Vivo V70 Sunset Gold from V80
v70 = adjust_hsv(r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016\phone_vivo_v80_1794802571559.jpg", hue_shift=-0.04, sat_mult=1.1, val_mult=1.05)
v70.save(r"d:\Project_01\backend\scripts\test_v70_hsv.png")

# Test creating Vivo V70 Elite Champagne Sand Dune from V80
v70e = adjust_hsv(r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016\phone_vivo_v80_1794802571559.jpg", hue_shift=-0.08, sat_mult=0.55, val_mult=1.1)
v70e.save(r"d:\Project_01\backend\scripts\test_v70e_hsv.png")

# Test creating Vivo S2 FE Fresh Mint from S2
s2fe = adjust_hsv(r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016\phone_vivo_s2_1794802585258.jpg", hue_shift=0.35, sat_mult=1.6, val_mult=0.98)
s2fe.save(r"d:\Project_01\backend\scripts\test_s2fe_hsv.png")

print("HSV test successful!")
