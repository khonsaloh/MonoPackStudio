import os, struct, subprocess, sys, zlib

build_tools = sys.argv[1]
android_jar = sys.argv[2]

os.makedirs("tpl/res/drawable-nodpi", exist_ok=True)
os.makedirs("tpl/res/xml", exist_ok=True)
os.makedirs("tpl/res/values", exist_ok=True)
os.makedirs("tpl/assets", exist_ok=True)
os.makedirs("app/src/main/assets", exist_ok=True)

# Generar PNG minimo valido 1x1 negro
def make_1x1_png():
    raw = b"\x00\x00\x00\x00\xff"
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    ihdr = struct.pack(">IIBBBBB", 1, 1, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b"")

tiny_png = make_1x1_png()
for name in ["ic_launcher.png", "iconback.png", "iconmask.png"]:
    open(f"tpl/res/drawable-nodpi/{name}", "wb").write(tiny_png)

drawables = ["<?xml version=\"1.0\" encoding=\"utf-8\"?>", "<resources>"]
for i in range(250):
    slot = f"ic_slot_{i:03d}"
    open(f"tpl/res/drawable-nodpi/{slot}.png", "wb").write(tiny_png)
    drawables.append(f"    <item drawable=\"{slot}\" />")
drawables.append("</resources>")

open("tpl/res/xml/drawable.xml", "w").write("\n".join(drawables))
open("tpl/res/xml/appfilter.xml", "w").write("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources/>\n")
open("tpl/assets/appfilter.xml", "w").write("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources/>\n")
open("tpl/res/values/strings.xml", "w").write("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n    <string name=\"app_name\">MonoPack Icons</string>\n</resources>\n")

p = chr(46)
ns = f"http://schemas{p}android{p}com/apk/res/android"
open("tpl/AndroidManifest.xml", "w").write(f"""<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="{ns}" package="com.khonsaloh.monopack.generated" android:versionCode="1" android:versionName="1.0">
    <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="35" />
    <application android:label="@string/app_name" android:icon="@drawable/ic_launcher">
        <activity android:name="android.app.Activity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="com.anddoes.launcher.THEME" />
                <category android:name="com.teslacoilsw.launcher.THEME" />
                <category android:name="com.novalauncher.THEME" />
                <category android:name="com.fede.launcher.THEME_ICONPACK" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
            <intent-filter>
                <action android:name="org.adw.launcher.THEMES" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </activity>
    </application>
</manifest>
""")

subprocess.run([f"{build_tools}/aapt2", "compile", "--dir", "tpl/res", "-o", "tpl/res.zip"], check=True)
subprocess.run([
    f"{build_tools}/aapt2", "link",
    "-o", "app/src/main/assets/base_pack.apk",
    "-I", android_jar,
    "-A", "tpl/assets",
    "--manifest", "tpl/AndroidManifest.xml",
    "tpl/res.zip"
], check=True)
print("base_pack.apk generado con 250 slots listos!")
