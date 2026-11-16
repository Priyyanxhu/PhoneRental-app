import subprocess
from PIL import Image
import io

def check_image(name):
    proc = subprocess.run(["git", "show", f"00a1787:backend/public/images/phones/{name}"], capture_output=True)
    if proc.returncode == 0:
        im = Image.open(io.BytesIO(proc.stdout))
        print(f"{name}: size={im.size}, mode={im.mode}, format={im.format}")
        im.save(f"d:\\Project_01\\backend\\scripts\\sample_{name}")

for test in [
    "phone_vivo_x200.png",
    "phone_oneplus_12.png",
    "phone_iphone16_pro.png",
    "phone_pixel_9pro_xl.png",
    "phone_moto_edge50u.png",
    "phone_xiaomi15pro.png"
]:
    check_image(test)
