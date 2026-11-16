from PIL import Image
import numpy as np

v80 = Image.open(r"C:\Users\Priya\.gemini\antigravity\brain\90fa59e8-1459-473a-aef7-af58bfb33016\phone_vivo_v80_1794802571559.jpg").convert("RGB")
arr = np.array(v80, dtype=np.float32)
r, g, b = arr[:,:,0], arr[:,:,1], arr[:,:,2]

# Bounding box of the phones: y from 135 to 685, x from 150 to 670
h, w, _ = arr.shape
y_indices, x_indices = np.indices((h, w))
in_phone_box = (y_indices >= 135) & (y_indices <= 685) & (x_indices >= 150) & (x_indices <= 670)

# Inside the phone box, exclude white gaps
not_white = (r < 240) | (g < 240) | (b < 240)
phone_mask = in_phone_box & not_white

arr[:,:,0] = np.where(phone_mask, np.clip(r * 1.05, 0, 255), r)
arr[:,:,1] = np.where(phone_mask, np.clip(g * 0.95 + r * 0.08, 0, 255), g)
arr[:,:,2] = np.where(phone_mask, np.clip(b * 0.65, 0, 255), b)

v70 = Image.fromarray(arr.astype(np.uint8))
v70_sq = v70.resize((800, 800), Image.Resampling.LANCZOS)
v70_sq.save(r"d:\Project_01\backend\scripts\test_v70_perfect.png")
print("Saved test_v70_perfect.png")
