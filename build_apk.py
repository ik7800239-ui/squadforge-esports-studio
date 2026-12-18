#!/usr/bin/env python3
"""Build & Sign SquadForge Esports Studio APK cleanly without Gradle."""
import math
import pathlib
import shutil
import struct
import subprocess
import zlib

ROOT = pathlib.Path(__file__).resolve().parent
TOOLCHAIN = pathlib.Path("/home/israil/.gemini/antigravity-ide/brain/050fee38-3351-4744-ac73-eaa896854b6c/scratch/toolchain")
ANDROID_JAR = TOOLCHAIN / "android-25.jar"
R8_JAR = TOOLCHAIN / "r8.jar"
ECJ_CP = "/usr/share/java/eclipse-jdt-core-compiler-batch.jar:/usr/share/java/eclipse-jdt-core.jar"
LIBS_DIR = ROOT / "libs"
BUILD = ROOT / "build"
OUT_DIR = ROOT / "out"
APK_NAME = "SquadForge-Esports-v1.1.0.apk"
KEYSTORE = ROOT / "squadforge-release.jks"


def write_png_rgba(path: pathlib.Path, w: int, h: int, px_fn) -> None:
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = px_fn(x, y, w, h)
            raw.extend((r, g, b, a))

    def chunk(tag: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), 9)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def squadforge_shield_px(x: int, y: int, w: int, h: int):
    nx = (x - w / 2.0) / (w / 2.0)
    ny = (y - h / 2.0) / (h / 2.0)
    ax, ay = abs(nx), abs(ny)
    corner = max(ax - 0.56, 0.0) ** 2 + max(ay - 0.56, 0.0) ** 2
    if ax > 0.92 or ay > 0.92 or corner > 0.36 ** 2:
        return (0, 0, 0, 0)

    # Shield diamond + crimson-gold crown icon
    dist = math.hypot(nx, ny)
    shield_d = ax * 0.85 + (ny + 0.15) * 0.55 if ny > -0.1 else ax * 0.85 - (ny + 0.1) * 0.35
    if 0.60 <= dist <= 0.71:
        return (0, 229, 255, 255)  # Cyan neon halo
    if abs(nx) < 0.42 and -0.45 < ny < 0.48 and (abs(nx) * 1.1 + max(0.0, ny) * 0.9) < 0.62:
        if -0.22 < ny < 0.05 and abs(nx) < 0.25 and abs(abs(nx) - abs(ny)) < 0.11:
            return (255, 213, 79, 255)  # Gold crest emblem
        if 0.12 <= dist <= 0.34:
            return (255, 23, 68, 255)  # Crimson core
        return (26, 31, 51, 255)
    shade = max(6, min(28, int(20 - dist * 12)))
    return (shade, shade + 2, shade + 12, 255)


def run(cmd):
    print("+", " ".join(str(c) for c in cmd), flush=True)
    r = subprocess.run([str(c) for c in cmd], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    if r.stdout:
        print(r.stdout.strip(), flush=True)
    if r.returncode != 0:
        raise RuntimeError(f"Command failed ({r.returncode})")


def main() -> int:
    if BUILD.exists():
        shutil.rmtree(BUILD)
    for sub in ("gen", "obj", "dex"):
        (BUILD / sub).mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    for dens, sz in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144)):
        write_png_rgba(ROOT / "res" / f"mipmap-{dens}" / "ic_launcher.png", sz, sz, squadforge_shield_px)

    if not KEYSTORE.is_file():
        run([
            "keytool", "-genkeypair", "-v",
            "-keystore", KEYSTORE,
            "-alias", "squadforge",
            "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
            "-storepass", "squadforge2026", "-keypass", "squadforge2026",
            "-dname", "CN=SquadForge, OU=Israil, O=MarkLVII, L=IN, C=IN",
        ])

    run([
        "aapt", "package", "-f", "-m",
        "-J", BUILD / "gen",
        "-M", ROOT / "AndroidManifest.xml",
        "-S", ROOT / "res",
        "-I", ANDROID_JAR,
        "--extra-packages", "com.ironsource.sdk.mediation",
    ])

    java_files = []
    for base in (ROOT / "src", BUILD / "gen"):
        java_files.extend(sorted(str(p) for p in base.rglob("*.java")))
    assert java_files, "No Java source files found!"

    cp_jars = sorted(str(p) for p in LIBS_DIR.rglob("*.jar"))
    cp = ":".join([str(ANDROID_JAR), *cp_jars])
    run([
        "java", "-cp", ECJ_CP,
        "org.eclipse.jdt.internal.compiler.batch.Main",
        "-1.8", "-nowarn", "-cp", cp, "-d", BUILD / "obj", *java_files,
    ])

    class_files = sorted(str(p) for p in (BUILD / "obj").rglob("*.class"))
    run([
        "java", "-cp", R8_JAR, "com.android.tools.r8.D8",
        "--min-api", "24", "--lib", ANDROID_JAR,
        "--output", BUILD / "dex",
        *class_files,
    ])

    lp_dex = LIBS_DIR / "levelplay" / "classes2.dex"
    dex_names = ["classes.dex"]
    if lp_dex.is_file():
        shutil.copy2(lp_dex, BUILD / "dex" / "classes2.dex")
        dex_names.append("classes2.dex")

    unsigned_apk = BUILD / "unsigned.apk"
    aligned_apk = BUILD / "aligned.apk"
    out_apk = OUT_DIR / APK_NAME

    pkg_cmd = [
        "aapt", "package", "-f",
        "-M", ROOT / "AndroidManifest.xml",
        "-S", ROOT / "res",
        "-I", ANDROID_JAR,
    ]
    if (ROOT / "assets").is_dir():
        pkg_cmd.extend(["-A", ROOT / "assets"])
    pkg_cmd.extend(["-F", unsigned_apk])
    run(pkg_cmd)
    r = subprocess.run(["aapt", "add", str(unsigned_apk), *dex_names], cwd=str(BUILD / "dex"), capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError(r.stdout + r.stderr)

    run(["zipalign", "-f", "-p", "4", unsigned_apk, aligned_apk])
    run([
        "apksigner", "sign",
        "--ks", KEYSTORE,
        "--ks-key-alias", "squadforge",
        "--ks-pass", "pass:squadforge2026",
        "--key-pass", "pass:squadforge2026",
        "--out", out_apk,
        aligned_apk,
    ])
    run(["apksigner", "verify", "--verbose", out_apk])
    print(f"BUILT_APK_OK: {out_apk} ({out_apk.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
