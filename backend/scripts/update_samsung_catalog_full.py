import json
import re
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

# 1. Update backend/src/config/catalogPhonesData.json
catalog_path = ROOT / "backend" / "src" / "config" / "catalogPhonesData.json"
catalog_data = json.load(open(catalog_path, encoding="utf-8"))

existing_ids = {d.get("id") for d in catalog_data}

new_entries = [
    {
        "id": "samsung-galaxy-z-fold7",
        "brand": "Samsung",
        "model": "Galaxy Z Fold 7",
        "category": "flagship",
        "display_name": "Samsung Galaxy Z Fold 7",
        "basePricePerDay": 299,
        "baseMonthlyRent": 4899,
        "securityDeposit": 9999,
        "retailPrice": 164999,
        "imageUrl": "/images/phones/phone_samsung_z_fold7.png",
        "fullImageUrl": "/images/phones/phone_samsung_z_fold7.png",
        "images": ["/images/phones/phone_samsung_z_fold7.png"],
        "imageFileName": "phone_samsung_z_fold7.png",
        "ramOptions": ["12 GB", "16 GB"],
        "storageOptions": ["256 GB", "512 GB", "1 TB"],
        "colorOptions": ["Crafted Black", "Shadow Silver", "Navy"],
        "specs": {
            "ram": "12 GB / 16 GB LPDDR5X",
            "storage": "256 GB / 512 GB / 1 TB UFS 4.0",
            "battery": "4400 mAh Dual Battery",
            "display": "7.6\" Dynamic AMOLED 2X 120Hz Foldable",
            "ramOptions": ["12 GB", "16 GB"],
            "storageOptions": ["256 GB", "512 GB", "1 TB"],
            "colorOptions": ["Crafted Black", "Shadow Silver", "Navy"],
            "baseMonthlyRent": 4899,
            "securityDeposit": 9999
        },
        "launch_year": 2025,
        "launchYear": 2025,
        "isActive": True,
        "description": "Next-generation ultra-slim foldable flagship with Snapdragon 8 Elite, titanium hinge and immersive 7.6\" display."
    },
    {
        "id": "samsung-galaxy-z-flip7",
        "brand": "Samsung",
        "model": "Galaxy Z Flip 7 5G",
        "category": "flagship",
        "display_name": "Samsung Galaxy Z Flip 7 5G",
        "basePricePerDay": 219,
        "baseMonthlyRent": 3499,
        "securityDeposit": 6999,
        "retailPrice": 109999,
        "imageUrl": "/images/phones/phone_samsung_z_flip7.png",
        "fullImageUrl": "/images/phones/phone_samsung_z_flip7.png",
        "images": ["/images/phones/phone_samsung_z_flip7.png"],
        "imageFileName": "phone_samsung_z_flip7.png",
        "ramOptions": ["8 GB", "12 GB"],
        "storageOptions": ["256 GB", "512 GB"],
        "colorOptions": ["Lavender Pink", "Mint", "Silver Shadow", "Yellow"],
        "specs": {
            "ram": "8 GB / 12 GB",
            "storage": "256 GB / 512 GB",
            "battery": "4000 mAh",
            "display": "6.7\" Dynamic AMOLED 2X + 3.4\" FlexWindow",
            "ramOptions": ["8 GB", "12 GB"],
            "storageOptions": ["256 GB", "512 GB"],
            "colorOptions": ["Lavender Pink", "Mint", "Silver Shadow", "Yellow"],
            "baseMonthlyRent": 3499,
            "securityDeposit": 6999
        },
        "launch_year": 2025,
        "launchYear": 2025,
        "isActive": True,
        "description": "Pocket-sized iconic flip phone with large FlexWindow, flagship cameras, and zero-gap flex hinge."
    }
]

for entry in new_entries:
    if entry["id"] not in existing_ids:
        catalog_data.append(entry)
        print(f"Added {entry['model']} to catalogPhonesData.json")

# Ensure all 6 target models in catalog have correct images
for d in catalog_data:
    m = (d.get("model") or "").lower()
    if m == "galaxy s26 ultra" or m == "galaxy s26 ultra 5g":
        d["imageUrl"] = "/images/phones/phone_samsung_s26_ultra.png"
        d["imageFileName"] = "phone_samsung_s26_ultra.png"
    elif m == "galaxy s26+":
        d["imageUrl"] = "/images/phones/phone_samsung_s26_plus.png"
        d["imageFileName"] = "phone_samsung_s26_plus.png"
    elif m == "galaxy s26":
        d["imageUrl"] = "/images/phones/phone_samsung_s26.png"
        d["imageFileName"] = "phone_samsung_s26.png"
    elif m == "galaxy s25 ultra":
        d["imageUrl"] = "/images/phones/phone_samsung_s25u.png"
        d["imageFileName"] = "phone_samsung_s25u.png"

with open(catalog_path, "w", encoding="utf-8") as f:
    json.dump(catalog_data, f, indent=2, ensure_ascii=False)
print("Updated catalogPhonesData.json successfully.")

# 2. Re-order and update samsung-catalog.html
html_path = ROOT / "samsung-catalog.html"
html_content = html_path.read_text(encoding="utf-8")

# Define the ordered list of Samsung models with their series and image filenames:
# Top 6 matching the user's uploaded image exactly:
ordered_models = [
    ("Galaxy S26 Ultra 5G", "galaxy s26 ultra 5g", "s-series", "phone_samsung_s26_ultra.png"),
    ("Galaxy S26+", "galaxy s26+", "s-series", "phone_samsung_s26_plus.png"),
    ("Galaxy S26", "galaxy s26", "s-series", "phone_samsung_s26.png"),
    ("Galaxy Z Fold 7", "galaxy z fold 7", "z-series", "phone_samsung_z_fold7.png"),
    ("Galaxy Z Flip 7 5G", "galaxy z flip 7 5g", "z-series", "phone_samsung_z_flip7.png"),
    ("Galaxy S25 Ultra", "galaxy s25 ultra", "s-series", "phone_samsung_s25u.png"),
    # Following models
    ("Galaxy S25+", "galaxy s25+", "s-series", "phone_samsung_s25plus.png"),
    ("Galaxy S25", "galaxy s25", "s-series", "phone_samsung_s25.png"),
    ("Galaxy S26 FE", "galaxy s26 fe", "s-series", "phone_samsung_s26_fe.png"),
    ("Galaxy S24 FE", "galaxy s24 fe", "s-series", "phone_samsung_s24fe.png"),
    ("Galaxy Z Fold8", "galaxy z fold8", "z-series", "phone_samsung_z_fold8.png"),
    ("Galaxy Z Flip8", "galaxy z flip8", "z-series", "phone_samsung_z_flip8.png"),
    ("Galaxy Z Fold 6", "galaxy z fold 6", "z-series", "phone_samsung_zfold6.png"),
    ("Galaxy Z Flip 6", "galaxy z flip 6", "z-series", "phone_samsung_zflip6.png"),
    ("Galaxy Z Fold8 Ultra", "galaxy z fold8 ultra", "z-series", "phone_samsung_z_fold8_ultra.png"),
    ("Galaxy A57 5G", "galaxy a57 5g", "a-series", "phone_samsung_a57_5g.png"),
    ("Galaxy A37 5G", "galaxy a37 5g", "a-series", "phone_samsung_a37_5g.png"),
    ("Galaxy A27 5G", "galaxy a27 5g", "a-series", "phone_samsung_a27_5g.png"),
    ("Galaxy F70 Pro 5G", "galaxy f70 pro 5g", "fm-series", "phone_samsung_f70_pro_5g.png"),
    ("Galaxy M47 5G", "galaxy m47 5g", "fm-series", "phone_samsung_m47_5g.png"),
]

cards_html = []
for idx, (title, data_model, series, img_name) in enumerate(ordered_models, start=1):
    card = f"""<!-- {idx}. {title} -->
<article class="catalog-card bg-white rounded-2xl p-3.5 border border-slate-100 flex flex-col items-center justify-between min-h-[220px] shadow-sm active:scale-[0.98] transition-all cursor-pointer" data-model="{data_model}" data-series="{series}">
<div class="h-40 w-full flex items-center justify-center mb-2 overflow-hidden">
<img alt="{title}" class="h-40 w-auto max-h-40 object-contain mx-auto select-none" loading="lazy" src="phones/{img_name}" onerror="this.onerror=null; this.src='backend/public/images/phones/{img_name}';"/>
</div>
<h2 class="font-medium text-sm text-slate-800 text-center tracking-tight leading-snug">{title}</h2>
</article>"""
    cards_html.append(card)

grid_content = "\n".join(cards_html)

# Replace the section inside <section id="samsung-grid"...> ... </section>
grid_regex = re.compile(r'(<section[^>]+id="samsung-grid"[^>]*>).*?(</section>)', re.DOTALL)
new_section = f'\\1\n{grid_content}\n\\2'
updated_html = grid_regex.sub(new_section, html_content)

# Update All count tab
updated_html = re.sub(r'All \(\d+\)', f'All ({len(ordered_models)})', updated_html)

html_path.write_text(updated_html, encoding="utf-8")
print(f"Updated {html_path} with {len(ordered_models)} Samsung models in exact layout order.")

# Sync to destinations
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

print("All files updated and synchronized successfully!")

