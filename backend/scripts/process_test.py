from PIL import Image

src_path = r'C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016\vivo_x300_fe_5g_catalog_clean_1794802422915.jpg'
img = Image.open(src_path)
w, h = img.size

# The phones are in the center, width 1376, height 768
# Let's crop to square or fit into square
# If we crop x from (1376-768)//2 to (1376+768)//2:
crop_w = int(h * 1.0) # 768x768
left = (w - crop_w) // 2
box = (left, 0, left + crop_w, h)
sq = img.crop(box)
sq = sq.resize((800, 800), Image.Resampling.LANCZOS)
sq.save(r'd:\Project_01\backend\scripts\test_sq_vivo_x300_fe.png')
print("Saved test_sq_vivo_x300_fe.png")
