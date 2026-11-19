import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

MODEL_TO_IMAGE = {
    "galaxy a27 5g": "phone_samsung_a27_5g.png",
    "galaxy a37 5g": "phone_samsung_a37_5g.png",
    "galaxy a57 5g": "phone_samsung_a57_5g.png",
    "galaxy f70 pro 5g": "phone_samsung_f70_pro_5g.png",
    "galaxy m47 5g": "phone_samsung_m47_5g.png",
    "galaxy s24 fe": "phone_samsung_s24fe.png",
    "galaxy s25": "phone_samsung_s25.png",
    "galaxy s25+": "phone_samsung_s25plus.png",
    "galaxy s25 ultra": "phone_samsung_s25u.png",
    "galaxy s26": "phone_samsung_s26.png",
    "galaxy s26 fe": "phone_samsung_s26_fe.png",
    "galaxy s26+": "phone_samsung_s26_plus.png",
    "galaxy s26 ultra": "phone_samsung_s26_ultra.png",
    "galaxy z flip 6": "phone_samsung_zflip6.png",
    "galaxy z flip8": "phone_samsung_z_flip8.png",
    "galaxy z fold 6": "phone_samsung_zfold6.png",
    "galaxy z fold8": "phone_samsung_z_fold8.png",
    "galaxy z fold8 ultra": "phone_samsung_z_fold8_ultra.png"
}

# 1. Also copy phones/ to project root so that relative paths like "phones/..." work from root
root_phones_dir = ROOT / "phones"
backend_phones_dir = ROOT / "backend" / "public" / "images" / "phones"
root_phones_dir.mkdir(exist_ok=True)
for item in backend_phones_dir.glob("*.png"):
    shutil.copy2(item, root_phones_dir / item.name)
print(f"Synced {len(list(root_phones_dir.glob('*.png')))} phone images to root 'phones/' directory.")

# 2. Update samsung-catalog.html
html_path = ROOT / "samsung-catalog.html"
html_text = html_path.read_text(encoding="utf-8")

def replace_card_img(match):
    article_tag = match.group(1)
    model_name_m = re.search(r'data-model="([^"]+)"', article_tag)
    if not model_name_m:
        return match.group(0)
    
    model_name = model_name_m.group(1).lower().strip()
    image_filename = MODEL_TO_IMAGE.get(model_name)
    if not image_filename:
        print(f"Warning: model '{model_name}' not in mapping!")
        return match.group(0)

    # Clean, ultra-compatible image tag that works in root, admin-dist, web-server, and local file
    new_img = f'<img alt="{model_name_m.group(1)}" class="h-40 w-auto max-h-40 object-contain mx-auto select-none" loading="lazy" src="phones/{image_filename}" onerror="this.onerror=null; this.src=\'backend/public/images/phones/{image_filename}\';"/>'
    
    # Replace the img tag inside this article block
    inner_block = match.group(2)
    updated_inner = re.sub(r'<img[^>]+>', new_img, inner_block, count=1)
    return article_tag + updated_inner

pattern = re.compile(r'(<article class="catalog-card[^>]+>)(.*?)(?=</article>)', re.DOTALL)
updated_html = pattern.sub(replace_card_img, html_text)

# Write to root samsung-catalog.html
html_path.write_text(updated_html, encoding="utf-8")
print(f"Successfully updated {html_path}")

# Sync to all other locations
sync_destinations = [
    ROOT / "admin-web" / "dist" / "samsung-catalog.html",
    ROOT / "admin-web" / "public" / "samsung-catalog.html",
    ROOT / "backend" / "admin-dist" / "samsung-catalog.html",
    ROOT / "backend" / "public" / "admin-dist" / "samsung-catalog.html"
]

for dest in sync_destinations:
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(html_path, dest)
    print(f"Synced to {dest}")

print("All Samsung catalog HTML files updated successfully!")
