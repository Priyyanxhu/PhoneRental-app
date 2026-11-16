import os
import shutil
import tempfile
from PIL import Image

BRAIN_DIR = r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016"
TARGET_DIRS = [
    r"d:\Project_01\backend\public\images\phones",
    r"d:\Project_01\admin-web\dist\phones",
    r"d:\Project_01\backend\admin-dist\phones",
]
DRAWABLE_DIR = r"d:\Project_01\android\app\src\main\res\drawable"

GENERATED_MAP = {
    # Vivo
    "phone_vivo_x200t.png": "phone_vivo_x200t_1794802550272.jpg",
    "phone_vivo_x300_fe.png": "vivo_x300_fe_5g_catalog_clean_1794802422915.jpg",
    "phone_vivo_x300_ultra.png": "phone_vivo_x300_ultra_1794802567659.jpg",
    "phone_vivo_x_fold6.png": "phone_vivo_x_fold6_1794802583768.jpg",
    "phone_vivo_v70_fe.png": "phone_vivo_v70_fe_1794802560802.jpg",
    "phone_vivo_v80.png": "phone_vivo_v80_1794802571559.jpg",
    "phone_vivo_s2.png": "phone_vivo_s2_1794802585258.jpg",
    "phone_vivo_x200pro.png": "phone_vivo_x200pro_1794802562133.jpg",
    "phone_vivo_v40pro.png": "phone_vivo_v40pro_1794802580046.jpg",
    "phone_vivo_x100pro.png": "phone_vivo_x100pro_1794802596077.jpg",
    "phone_vivo.png": "phone_vivo_x200pro_1794802562133.jpg",

    # Apple
    "phone_iphone16_promax.png": "phone_iphone16_promax_1794802578601.jpg",
    "phone_iphone16_pro.png": "phone_iphone16_promax_1794802578601.jpg",
    "phone_apple.png": "phone_iphone16_promax_1794802578601.jpg",

    # Samsung
    "phone_samsung_s25u.png": "phone_samsung_s25u_1794802587635.jpg",
    "phone_samsung_s26_ultra.png": "phone_samsung_s25u_1794802587635.jpg",
    "phone_samsung.png": "phone_samsung_s25u_1794802587635.jpg",
}

def process_image(src_path):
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
    return img.resize((800, 800), Image.Resampling.LANCZOS)

for target_name, src_name in GENERATED_MAP.items():
    src_path = os.path.join(BRAIN_DIR, src_name)
    if not os.path.exists(src_path):
        print(f"File not found: {src_path}")
        continue
    processed = process_image(src_path)
    
    # Save to a temp file first
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as tmp:
        tmp_name = tmp.name
    processed.save(tmp_name, "PNG", optimize=True)

    for td in TARGET_DIRS:
        os.makedirs(td, exist_ok=True)
        dest_path = os.path.join(td, target_name)
        try:
            shutil.copyfile(tmp_name, dest_path)
        except Exception as e:
            print(f"Error copying to {dest_path}: {e}")
            
    if target_name in ["phone_vivo.png", "phone_apple.png", "phone_samsung.png"]:
        drawable_dest = os.path.join(DRAWABLE_DIR, target_name)
        try:
            shutil.copyfile(tmp_name, drawable_dest)
        except Exception as e:
            print(f"Error copying to {drawable_dest}: {e}")
            
    try:
        os.remove(tmp_name)
    except:
        pass
        
    print(f"Successfully deployed: {target_name}")

print("Batch deployment finished successfully.")
