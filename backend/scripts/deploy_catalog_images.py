import os
import shutil
from PIL import Image, ImageOps

DEST_DIRS = [
    r"d:\Project_01\backend\public\images\phones",
    r"d:\Project_01\admin-web\dist\phones",
    r"d:\Project_01\backend\admin-dist\phones",
]

DRAWABLE_DIR = r"d:\Project_01\android\app\src\main\res\drawable"

def process_and_deploy(src_image_path, target_filename, is_brand_fallback=False):
    """
    Takes an input image path (JPEG or PNG), formats it into an 800x800 high-definition
    square product image, and copies it to all required directories.
    """
    if not os.path.exists(src_image_path):
        print(f"[ERROR] Source image not found: {src_image_path}")
        return False

    img = Image.open(src_image_path).convert("RGB")
    w, h = img.size

    # Fit / center-crop to square
    if w != h:
        # If it's landscape (e.g. 1376x768 or 16:9), crop center square based on height
        if w > h:
            crop_size = h
            left = (w - crop_size) // 2
            img = img.crop((left, 0, left + crop_size, h))
        else:
            crop_size = w
            top = (h - crop_size) // 2
            img = img.crop((0, top, w, top + crop_size))

    # Resize with high-quality Lanczos filter to 800x800
    img = img.resize((800, 800), Image.Resampling.LANCZOS)

    # Save to each target directory as PNG
    for dest_dir in DEST_DIRS:
        os.makedirs(dest_dir, exist_ok=True)
        dest_path = os.path.join(dest_dir, target_filename)
        img.save(dest_path, "PNG", optimize=True)
        print(f"[OK] Deployed {target_filename} to {dest_dir}")

    # If it's a primary brand fallback, also update android res drawable
    if is_brand_fallback:
        android_dest = os.path.join(DRAWABLE_DIR, target_filename)
        img.save(android_dest, "PNG", optimize=True)
        print(f"[OK] Deployed brand fallback {target_filename} to {DRAWABLE_DIR}")

    return True

if __name__ == '__main__':
    print("Catalog Image Deployment Helper loaded.")
