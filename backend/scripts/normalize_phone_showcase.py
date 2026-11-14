import os
import shutil
import math
import hashlib
from PIL import Image, ImageColor, ImageDraw, ImageFilter
import numpy as np

# Distinct background palettes for every phone model
DEVICE_BACKGROUNDS = {
    # Apple Series - Distinct luxury metallic & pastel studio backdrops
    "phone_iphone16_promax": ("#FBF8F3", "#EDE4D3"),  # Desert Titanium Warm Radial
    "phone_iphone16_pro": ("#F5F6F8", "#DFE3E8"),     # Natural Titanium Platinum
    "phone_iphone16_plus": ("#EEF6FC", "#D6E8F7"),    # Ultramarine Blue
    "phone_iphone16": ("#EEF8F5", "#D3ECE4"),         # Teal Fresh Cyan
    "phone_iphone15_pro": ("#EFF2F7", "#D7E1EE"),     # Titanium Blue Slate
    "phone_iphone15": ("#FDF2F5", "#F8D9E1"),         # Rose Pink Pastel
    "phone_iphone_se4": ("#F8F9FA", "#E3E6EB"),       # Starlight Crisp Silver
    "phone_apple": ("#F5F6F8", "#E2E5E9"),            # Apple Cupertino Classic

    # Samsung Series - Futuristic cosmic, violet, emerald & flip tones
    "phone_samsung_s25u": ("#EDF3FC", "#D1E1F7"),     # Cosmic Titanium Silverblue
    "phone_samsung_s25plus": ("#EAF1FB", "#CFE0F8"),  # Icy Blue Sapphire
    "phone_samsung_s25": ("#EEF6F4", "#D5ECE7"),      # Mint Jade Glow
    "phone_samsung_zfold6": ("#F6F3ED", "#E7DFC9"),   # Crafted Black & Gold Luxury
    "phone_samsung_zflip6": ("#FCF9EA", "#F7EEBE"),   # Cyber Yellow & Sunlit Mint
    "phone_samsung_s24u": ("#F4EFF9", "#E1D3F0"),     # Titanium Violet Glow
    "phone_samsung_s24fe": ("#EDF7F6", "#D3ECE9"),    # Seafoam Blue Accent
    "phone_samsung_a55": ("#EEF4FB", "#D4E3F7"),      # Awesome Iceblue Accent
    "phone_samsung": ("#EDF3FC", "#D3E3F8"),          # Samsung Galaxy Blue Signature

    # Google Pixel Series - Minimalist pastel, obsidian & coral tones
    "phone_pixel_9pro_xl": ("#F3F6F2", "#DCE8D9"),    # Hazel & Porcelain Studio
    "phone_pixel_9pro_fold": ("#F4F4F6", "#DFDFE7"),  # Obsidian Dual Aura
    "phone_pixel_9pro": ("#FAF3F4", "#F2DEE3"),       # Rose Quartz Soft Aura
    "phone_pixel_9": ("#FEF3EE", "#FBDFD6"),          # Peony Warm Sunset
    "phone_pixel_8pro": ("#EEF5FC", "#D5E7F9"),       # Bay Blue Google Hue
    "phone_pixel_8a": ("#F1F8F4", "#D6ECE0"),         # Aloe Green Fresh Hue
    "phone_pixel": ("#F3F6F2", "#DDE8DA"),            # Google Ambient Studio

    # OnePlus Series - Emerald, ruby & arctic tones
    "phone_oneplus_12": ("#EEF8F3", "#D2ECE0"),       # Emerald Silk Luxury
    "phone_oneplus12r": ("#EEF4FC", "#D4E4F8"),       # Cool Blue Metallic
    "phone_oneplus13r": ("#F3F4F6", "#DCE0E7"),       # Nebula Noir Gunmetal
    "phone_oneplus_open": ("#FAEEF0", "#F1D3D8"),     # Crimson Shadow Ruby
    "phone_oneplus_nord4": ("#EFF1F5", "#D8DCE5"),    # Mercurial Silver Metallic
    "phone_oneplus_nordce4": ("#EFF8F7", "#D5ECE9"),  # Celadon Marble Aqua
    "phone_oneplus_11r": ("#F4F0F7", "#E2D8EA"),      # Sonic Black & Amethyst
    "phone_oneplus": ("#EEF8F3", "#D4EBE1"),          # OnePlus Racing Emerald

    # Vivo Series - Zeiss optic sapphire, moonlight & sunset tones
    "phone_vivo_x200t": ("#F7F3F9", "#DED3EB"),       # Seaside Lilac Shimmer
    "phone_vivo_x300_fe": ("#F4F6F1", "#D7DFCE"),     # Urban Olive Mist
    "phone_vivo_x300_ultra": ("#EEF8F4", "#CDECE0"),  # Victory Emerald Titanium
    "phone_vivo_x_fold6": ("#EEF7F8", "#CEECF0"),     # Nebula Teal Horizon
    "phone_vivo_v70": ("#FDF8EE", "#F9ECC8"),         # Passion Sunset & Lemon
    "phone_vivo_v70_elite": ("#FAF5EE", "#EBE0CF"),   # Sand Beige Studio
    "phone_vivo_v70_fe": ("#EFF5FA", "#D1E3F5"),      # Monsoon Blue
    "phone_vivo_v80": ("#FDF3EC", "#F9DEC9"),         # Sunrise Anthem
    "phone_vivo_s2": ("#FAF4EC", "#ECE0CB"),          # Regal Bronze Glow
    "phone_vivo_s2_fe": ("#EFF8F4", "#D2ECE0"),       # Stellar Mint Horizon
    "phone_vivo_t5": ("#F1F7F4", "#D7EADB"),          # Silver Green Modern
    "phone_vivo_t5_pro_5g": ("#EEF8FA", "#CCEBF2"),   # Glacier Cyan Frost
    "phone_vivo_x200pro": ("#EDF3FC", "#CEE0FA"),     # Zeiss Optic Sapphire Blue
    "phone_vivo_x200": ("#F4F5F8", "#DDE0E8"),        # Moonlight White Silver
    "phone_vivo_v40pro": ("#EEF9F8", "#CFEDE9"),      # Ganges Turquoise Aqua
    "phone_vivo_v40": ("#FAF1F5", "#F2D8E4"),         # Lotus Purple Pastel
    "phone_vivo_v30pro": ("#F1F8F6", "#D5ECE4"),      # Andaman Blue Ripple
    "phone_vivo_x100pro": ("#FAF3EB", "#F2DFCB"),     # Sunset Orange Leather
    "phone_vivo_t3ultra": ("#EEF4FA", "#D4E3F4"),     # Frost Green Crystal
    "phone_vivo_y200": ("#FAF4ED", "#F3E3D2"),         # Desert Gold Warmth
    "phone_vivo": ("#EDF3FC", "#D1E2FA"),             # Vivo Origin Azure

    # Xiaomi Series - Leica optics, liquid silver & forest green tones
    "phone_xiaomi15pro": ("#F7F5EF", "#ECE7D8"),      # Leica Liquid Silver Titanium
    "phone_xiaomi15": ("#EFF6F2", "#D6EADF"),         # Rock Green Naturalist
    "phone_xiaomi14u": ("#F5F5F7", "#DFDFE3"),        # Photographer Black Leather Studio
    "phone_xiaomi14": ("#F7EFF5", "#EDD5E6"),         # Jade Pink Compact Hue
    "phone_xiaomi14civi": ("#F0F8F4", "#D5EDE0"),     # Cruise Blue Dual Texture
    "phone_redmi_note": ("#EEF6FB", "#D4E7F7"),       # Arctic White Frosted
    "phone_poco_f6pro": ("#F2F3F6", "#DBDEE7"),       # Moonlight Cyber White
    "phone_poco_f6": ("#FDF5EE", "#F9E4D3"),          # Titanium Bronze Cyber
    "phone_poco_x6pro": ("#FCF8EB", "#F7EDC6"),       # Poco Racing Yellow
    "phone_poco_m6pro": ("#EEF4FA", "#D4E4F5"),       # Orion Blue Deep Hue
    "phone_xiaomi": ("#F7F5EF", "#ECE7D8"),           # Xiaomi Classic Studio

    # Motorola Series - Pantone wood, peach fuzz & leather tones
    "phone_moto_razr50u": ("#FDF3EE", "#F8E0D4"),     # Pantone Peach Fuzz & Navy
    "phone_moto_razr50": ("#F2F5F8", "#DDE3EB"),      # Koala Grey Vegan Leather
    "phone_moto_edge50u": ("#F8F4EE", "#EBDFC9"),     # Nordic Real Wood Texture
    "phone_moto_edge50p": ("#F5F1F8", "#E4D9EE"),     # Luxe Lavender Velvet
    "phone_motorola": ("#FDF3EE", "#F8E0D4"),         # Motorola Lifestyle Studio

    # Nothing Series - Cyberpunk monochrome & glyph backlight
    "phone_nothing_2": ("#F0F2F5", "#D8DCE3"),        # Glyph Dark Grey Backlight
    "phone_nothing_2a": ("#F9FAFB", "#E5E7EB"),       # Transparent Milk Minimalist
    "phone_nothing_2a_plus": ("#EFF1F5", "#D5DAE3"),  # Metallic Grey Matrix
    "phone_nothing_1": ("#F4F5F7", "#DFE2E8"),        # Glyph Iconic Original
    "phone_nothing": ("#F0F2F5", "#D8DCE3"),          # Nothing Tech Studio

    # iQOO Series - Gaming electric, carbon & track tones
    "phone_iqoo_13": ("#F3F5F8", "#DCE1EC"),          # Legend White Track BMW
    "phone_iqoo_neo10": ("#FDF2ED", "#F9DED0"),       # Rally Orange Energetic
    "phone_iqoo_neo9pro": ("#FDF1F0", "#F8DDD9"),     # Fiery Red & White Split
    "phone_iqoo_z9turbo": ("#EDF7F7", "#CFECEB"),     # Starry Night Aqua
    "phone_iqoo": ("#F3F5F8", "#DCE1EC"),             # iQOO Monster Speed Studio

    # Realme Series - Mars copper, emerald & racing mirror tones
    "phone_realme_gt7p": ("#FDF3ED", "#F9E0D0"),      # Mars Exploration Copper
    "phone_realme_gt6": ("#F0F3F7", "#D7DEE8"),       # Fluid Silver Mirror
    "phone_realme_gt6t": ("#EEF7F5", "#D2ECE6"),      # Razor Green Cyber
    "phone_realme_14proplus": ("#FAF3EC", "#F2DFC9"), # Monet Gold Impression
    "phone_realme": ("#FDF3ED", "#F9E0D0"),           # Realme Dare To Leap Horizon

    # Oppo Series - Hasselblad cosmos, pearl & ripple glow
    "phone_oppo_reno15_pro_5g": ("#FAF3EE", "#ECDDD0"), # Cocoa Sunset Silk
    "phone_oppo_reno15_pro_mini_5g": ("#EEF4FB", "#D1E1F7"), # Twilight Blue Frost
    "phone_oppo_reno15_5g": ("#EFF6FA", "#D0E5F5"),     # Aurora Oceanic Glow
    "phone_oppo_reno15c_5g": ("#FDF2F5", "#F8D5E0"),    # Afterglow Rose Silk
    "phone_oppo_find_x9s": ("#F6F2F9", "#DFD2EC"),      # Lavender Sky Pastel
    "phone_oppo_find_x9_ultra": ("#FAF3EE", "#E8D5C2"), # Tundra Canyon Earth
    "phone_oppo_reno16_5g": ("#F5EEF8", "#DAC7E4"),     # Stellar Purple Twilight
    "phone_oppo_reno16c_5g": ("#F3EEF9", "#D8C8EC"),    # Starry Violet Radiance
    "phone_oppo_f33_pro_5g": ("#EFF7F4", "#D0ECE1"),    # Misty Forest Jade
    "phone_oppo_f33_5g": ("#F1F7F4", "#D5EBDD"),        # Pearl Green Spring
    "phone_oppo_a6_pro_5g": ("#F8F3EC", "#E7DBC7"),     # Cappuccino Gold Studio
    "phone_oppo_findx8_pro": ("#F6F5F8", "#E0DFE8"),  # Hoshino Black & Pearl Cosmos
    "phone_oppo_findx8": ("#EEF6F8", "#D4E9EE"),      # Wind Chaser Blue
    "phone_oppo_findn3flip": ("#FAF1F5", "#F1D7E4"),  # Sleek Gold Mirror Flip
    "phone_oppo_reno13pro": ("#F5F1F8", "#E3D7EC"),   # Butterfly Purple Ribbon
    "phone_oppo_reno12pro": ("#EEF5FB", "#D4E6F6"),   # Sunset Gold & Space Brown
    "phone_oppo": ("#F6F5F8", "#E0DFE8"),             # Oppo Aesthetics Studio

    # Asus ROG Series - Cyber mecha dark matrix
    "phone_rog_9pro": ("#F1F3F6", "#D9DEE7"),         # Anime Vision Matrix Slate
    "phone_rog_8pro": ("#F2F4F7", "#DAE0EA"),         # Phantom Black Mecha
    "phone_rog_8": ("#F4F2F7", "#DDD8E8"),            # Rebel Grey Cyber
    "phone_rog_7u": ("#F8F9FA", "#E1E5EA"),           # Storm White AeroActive
    "phone_rog": ("#F1F3F6", "#D9DEE7"),              # ROG Republic of Gamers Hub

    # Form factors & categories
    "phone_foldable": ("#F5F3ED", "#E5DDCB"),         # Foldable Form Factor Premium
    "phone_flip": ("#FCF9EA", "#F7EDBF"),             # Flip Pocket Studio
    "category_phone": ("#F8F9FA", "#E3E7ED"),         # General Smartphone Hub
}

def get_colors_for_file(base_name):
    clean = base_name.replace('.png', '').lower()
    if clean in DEVICE_BACKGROUNDS:
        return DEVICE_BACKGROUNDS[clean]
    
    # Procedural distinct palette based on hash
    h = int(hashlib.md5(clean.encode()).hexdigest()[:6], 16)
    hue = h % 360
    # Soft pastel lightness 95% -> 85%
    import colorsys
    c1_rgb = colorsys.hsv_to_rgb(hue / 360.0, 0.06, 0.98)
    c2_rgb = colorsys.hsv_to_rgb(hue / 360.0, 0.15, 0.90)
    c1_hex = "#{:02x}{:02x}{:02x}".format(int(c1_rgb[0]*255), int(c1_rgb[1]*255), int(c1_rgb[2]*255))
    c2_hex = "#{:02x}{:02x}{:02x}".format(int(c2_rgb[0]*255), int(c2_rgb[1]*255), int(c2_rgb[2]*255))
    return (c1_hex, c2_hex)

def create_studio_backdrop(width, height, c1_hex, c2_hex):
    c1 = ImageColor.getrgb(c1_hex)
    c2 = ImageColor.getrgb(c2_hex)
    
    res = 120
    base = Image.new('RGB', (res, res))
    pixels = base.load()
    cx, cy = res / 2, res * 0.44
    max_dist = math.sqrt(cx**2 + cy**2)
    
    for y in range(res):
        for x in range(res):
            dist = math.sqrt((x - cx)**2 + (y - cy)**2)
            t = min(1.0, (dist / (max_dist * 0.88))**1.3)
            r = int(c1[0] * (1 - t) + c2[0] * t)
            g = int(c1[1] * (1 - t) + c2[1] * t)
            b = int(c1[2] * (1 - t) + c2[2] * t)
            pixels[x, y] = (r, g, b)
            
    return base.resize((width, height), Image.Resampling.BICUBIC).convert('RGBA')

def extract_phone_device(im):
    if im.mode == 'RGBA':
        bbox = im.getbbox()
        if bbox:
            return im.crop(bbox)
        return im
        
    rgb = im.convert('RGB')
    w, h = im.size
    bg_color = rgb.getpixel((4, 4))
    arr = np.array(rgb)
    diff = np.sqrt(np.sum((arr.astype(float) - np.array(bg_color).astype(float))**2, axis=2))
    mask = diff > 16
    
    y_indices, x_indices = np.where(mask)
    if len(x_indices) > 0 and len(y_indices) > 0:
        x0, x1 = x_indices.min(), x_indices.max()
        y0, y1 = y_indices.min(), y_indices.max()
        cropped = rgb.crop((x0, y0, x1+1, y1+1))
        alpha_mask = Image.fromarray((mask[y0:y1+1, x0:x1+1] * 255).astype(np.uint8))
        cropped.putalpha(alpha_mask)
        return cropped
        
    return im.convert('RGBA')

def process_all_images():
    src_dir = r"backend/public/images/phones"
    backup_dir = r"backend/public/images/phones_raw_backup"
    
    os.makedirs(backup_dir, exist_ok=True)
    
    files = [f for f in os.listdir(src_dir) if f.endswith('.png')]
    print(f"Found {len(files)} phone images to standardize & showcase...")
    
    target_canvas = 800
    target_phone_height = 650
    
    processed = 0
    for fname in sorted(files):
        src_path = os.path.join(src_dir, fname)
        backup_path = os.path.join(backup_dir, fname)
        
        # Backup original once
        if not os.path.exists(backup_path):
            shutil.copy2(src_path, backup_path)
            
        im = Image.open(backup_path)
        phone = extract_phone_device(im)
        
        pw, ph = phone.size
        # Standardize scale: ensure visual height is exactly target_phone_height
        scale = target_phone_height / ph
        # Ensure it doesn't overflow horizontal canvas boundary
        if pw * scale > (target_canvas * 0.84):
            scale = (target_canvas * 0.84) / pw
            
        new_w = max(10, int(pw * scale))
        new_h = max(10, int(ph * scale))
        phone_resized = phone.resize((new_w, new_h), Image.Resampling.LANCZOS)
        
        # Distinct palette for this device
        c1, c2 = get_colors_for_file(fname)
        canvas = create_studio_backdrop(target_canvas, target_canvas, c1, c2)
        
        # Soft realistic ground shadow
        shadow = Image.new('RGBA', (target_canvas, target_canvas), (0, 0, 0, 0))
        s_draw = ImageDraw.Draw(shadow)
        cx = target_canvas // 2
        by = (target_canvas + new_h) // 2
        sw = int(new_w * 0.72)
        sh = int(new_h * 0.045)
        s_draw.ellipse([cx - sw//2, by - sh//2, cx + sw//2, by + sh//2], fill=(20, 25, 40, 48))
        shadow = shadow.filter(ImageFilter.GaussianBlur(radius=16))
        canvas = Image.alpha_composite(canvas, shadow)
        
        # Paste phone device centered on canvas
        px = (target_canvas - new_w) // 2
        py = (target_canvas - new_h) // 2
        canvas.paste(phone_resized, (px, py), phone_resized)
        
        # Save back to src_dir
        canvas.save(src_path, format="PNG", optimize=True)
        processed += 1
        print(f"[{processed}/{len(files)}] {fname} -> 800x800 with distinct backdrop ({c1}->{c2})")
        
    print(f"\nAll {processed} images standardized to 800x800 with custom studio backdrops & uniform 650px height!")

if __name__ == "__main__":
    process_all_images()

