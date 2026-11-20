import os
import shutil
from pathlib import Path
from collections import deque
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
INPUT_IMAGE = Path(r"C:\Users\Priya\.gemini\antigravity\brain\d40eab23-6862-425a-b92d-3aafdc0bb534\.user_uploaded\media_1795165919091_77de3e70.jpg")

print(f"Reading source image from: {INPUT_IMAGE}")
src = Image.open(INPUT_IMAGE)
arr = np.array(src)

# Precise inner bounds for the 6 cards
configs = [
    {
        "key": "s26_ultra",
        "name": "Galaxy S26 Ultra 5G",
        "filenames": ["phone_samsung_s26_ultra.png"],
        "search_box": (100, 35, 300, 280),
    },
    {
        "key": "s26_plus",
        "name": "Galaxy S26+",
        "filenames": ["phone_samsung_s26_plus.png"],
        "search_box": (450, 35, 680, 280),
    },
    {
        "key": "s26",
        "name": "Galaxy S26",
        "filenames": ["phone_samsung_s26.png"],
        "search_box": (100, 365, 300, 615),
    },
    {
        "key": "z_fold7",
        "name": "Galaxy Z Fold 7",
        "filenames": ["phone_samsung_z_fold7.png", "phone_samsung_zfold6.png", "phone_samsung_z_fold8.png"],
        "search_box": (450, 385, 680, 615),
    },
    {
        "key": "z_flip7",
        "name": "Galaxy Z Flip 7 5G",
        "filenames": ["phone_samsung_z_flip7.png", "phone_samsung_zflip6.png", "phone_samsung_z_flip8.png"],
        "search_box": (100, 710, 300, 955),
    },
    {
        "key": "s25_ultra",
        "name": "Galaxy S25 Ultra",
        "filenames": ["phone_samsung_s25u.png"],
        "search_box": (450, 710, 680, 955),
    },
]

# Output directory for freshly generated 1024x1024 phone images
OUT_TEMP = ROOT / "backend" / "scripts" / "extracted_samsung_phones"
OUT_TEMP.mkdir(parents=True, exist_ok=True)

generated_files = {}

for item in configs:
    key = item["key"]
    name = item["name"]
    x1, y1, x2, y2 = item["search_box"]
    
    sub = arr[y1:y2, x1:x2]
    # Pixels belonging to the phone are non-white (card background is >= 242)
    mask = np.any(sub < 240, axis=2)
    rows = np.where(mask.any(axis=1))[0]
    cols = np.where(mask.any(axis=0))[0]
    
    # 2px outer padding for clean bezel
    py1 = max(0, y1 + rows[0] - 2)
    py2 = min(arr.shape[0], y1 + rows[-1] + 3)
    px1 = max(0, x1 + cols[0] - 2)
    px2 = min(arr.shape[1], x1 + cols[-1] + 3)
    
    crop = arr[py1:py2, px1:px2].copy()
    ch, cw, _ = crop.shape
    
    # Flood-fill from borders to make outer background pure 255 (remove JPEG compression noise)
    bg_mask = np.all(crop >= 240, axis=2)
    visited = np.zeros((ch, cw), dtype=bool)
    q = deque()
    
    for r in range(ch):
        if bg_mask[r, 0]: q.append((r, 0)); visited[r, 0] = True
        if bg_mask[r, cw-1]: q.append((r, cw-1)); visited[r, cw-1] = True
    for c in range(cw):
        if bg_mask[0, c] and not visited[0, c]: q.append((0, c)); visited[0, c] = True
        if bg_mask[ch-1, c] and not visited[ch-1, c]: q.append((ch-1, c)); visited[ch-1, c] = True
        
    while q:
        r, c = q.popleft()
        for dr, dc in [(-1,0), (1,0), (0,-1), (0,1)]:
            nr, nc = r + dr, c + dc
            if 0 <= nr < ch and 0 <= nc < cw:
                if not visited[nr, nc] and bg_mask[nr, nc]:
                    visited[nr, nc] = True
                    q.append((nr, nc))
                    
    crop[visited] = 255
    c_img = Image.fromarray(crop)
    
    # Scale to 1024x1024 canvas with max dimension = 950px
    scale = min(950.0 / cw, 950.0 / ch)
    new_w = int(round(cw * scale))
    new_h = int(round(ch * scale))
    resized = c_img.resize((new_w, new_h), Image.Resampling.LANCZOS)
    
    canvas = Image.new("RGB", (1024, 1024), (255, 255, 255))
    paste_x = (1024 - new_w) // 2
    paste_y = (1024 - new_h) // 2
    canvas.paste(resized, (paste_x, paste_y))
    
    primary_fname = item["filenames"][0]
    out_path = OUT_TEMP / primary_fname
    canvas.save(out_path, format="PNG", optimize=True)
    print(f"Generated {out_path.name} for {name} ({new_w}x{new_h})")
    
    # Store for deployment
    generated_files[key] = {
        "primary_path": out_path,
        "filenames": item["filenames"],
        "name": name
    }

# Sync to all target directories
DEST_DIRS = [
    ROOT / "phones",
    ROOT / "backend" / "public" / "images" / "phones",
    ROOT / "admin-web" / "public" / "phones",
    ROOT / "admin-web" / "dist" / "phones",
    ROOT / "backend" / "admin-dist" / "phones",
    ROOT / "backend" / "public" / "admin-dist" / "phones",
]

for d in DEST_DIRS:
    d.mkdir(parents=True, exist_ok=True)
    for key, data in generated_files.items():
        primary = data["primary_path"]
        for fname in data["filenames"]:
            target = d / fname
            shutil.copy2(primary, target)
    print(f"Synced {len(generated_files)} models to {d}")

print("All phone images successfully extracted and deployed!")

