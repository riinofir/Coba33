import sys, os
from PIL import Image, ImageDraw
import numpy as np
src, base = sys.argv[1], sys.argv[2]
im = np.asarray(Image.open(src).convert('RGB')).astype(float)
mx = im.max(2); mn = im.min(2); sat = (mx - mn) / np.maximum(mx, 1)
a = np.clip((sat - 0.08) / 0.25, 0, 1)
B = np.array([243, 245, 244.])
a3 = np.maximum(a, 1e-3)[..., None]
c = np.clip((im - (1 - a3) * B) / a3, 0, 255)
logo = Image.fromarray(np.dstack([c, a * 255]).astype(np.uint8), 'RGBA')
logo = logo.crop(logo.getchannel('A').point(lambda v: 255 if v > 40 else 0).getbbox())
def fit(h):
    return logo.resize((round(logo.width * h / logo.height), h), Image.LANCZOS)
for d, m in {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}.items():
    os.makedirs(f'{base}/mipmap-{d}', exist_ok=True)
    fs = round(108 * m)
    fg = Image.new('RGBA', (fs, fs), (0, 0, 0, 0)); l = fit(round(fs * 0.56))
    fg.paste(l, ((fs - l.width) // 2, (fs - l.height) // 2), l)
    fg.save(f'{base}/mipmap-{d}/ic_launcher_foreground.png')
    s = round(48 * m)
    for name, rnd in (('ic_launcher', False), ('ic_launcher_round', True)):
        big = s * 4
        ic = Image.new('RGBA', (big, big), (255, 255, 255, 255)); l = fit(round(big * 0.72))
        ic.paste(l, ((big - l.width) // 2, (big - l.height) // 2), l)
        mask = Image.new('L', (big, big), 0); dr = ImageDraw.Draw(mask)
        if rnd: dr.ellipse((0, 0, big - 1, big - 1), fill=255)
        else: dr.rounded_rectangle((0, 0, big - 1, big - 1), radius=big // 6, fill=255)
        ic.putalpha(mask); ic.resize((s, s), Image.LANCZOS).save(f'{base}/mipmap-{d}/{name}.png')
os.makedirs(f'{base}/mipmap-anydpi-v26', exist_ok=True); os.makedirs(f'{base}/values', exist_ok=True)
x = '<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n <background android:drawable="@color/ic_launcher_background"/>\n <foreground android:drawable="@mipmap/ic_launcher_foreground"/>\n</adaptive-icon>\n'
for n in ('ic_launcher', 'ic_launcher_round'):
    open(f'{base}/mipmap-anydpi-v26/{n}.xml', 'w').write(x)
open(f'{base}/values/ic_launcher_background.xml', 'w').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n <color name="ic_launcher_background">#FFFFFF</color>\n</resources>\n')
