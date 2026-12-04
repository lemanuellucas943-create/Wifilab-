import pathlib, re, sys

MIN = 24

root = pathlib.Path("android")
targets = list(root.rglob("*.gradle")) + list(root.rglob("gradle.properties"))

changed = []
for f in targets:
    try:
        t = f.read_text()
    except Exception:
        continue
    n = re.sub(r"(minSdkVersion\s*=?\s*)\d+", r"\g<1>%d" % MIN, t)
    n = re.sub(r"(\bminSdk\s+)\d+", r"\g<1>%d" % MIN, n)
    n = re.sub(r"(compileSdkVersion\s*=?\s*)\d+", r"\g<1>34", n)
    n = re.sub(r"(\bcompileSdk\s+)\d+", r"\g<1>34", n)
    if n != t:
        f.write_text(n)
        changed.append(str(f))

print("arquivos ajustados:", changed or "nenhum")

vals = []
for f in targets:
    try:
        t = f.read_text()
    except Exception:
        continue
    vals += re.findall(r"minSdkVersion\s*=?\s*(\d+)", t)
    vals += re.findall(r"\bminSdk\s+(\d+)", t)

print("minSdk encontrados:", vals)
if not vals or min(int(v) for v in vals) < MIN:
    sys.exit("minSdk continua abaixo de %d" % MIN)

gradle = pathlib.Path("android/app/build.gradle")
if not gradle.exists():
    sys.exit("app/build.gradle nao existe — cap add falhou")

s = gradle.read_text()
if "rikka.shizuku" not in s:
    m = re.search(r"dependencies\s*\{", s)
    if not m:
        sys.exit("bloco dependencies nao encontrado")
    deps = ('\n    implementation "dev.rikka.shizuku:api:13.1.5"'
            '\n    implementation "dev.rikka.shizuku:provider:13.1.5"')
    s = s[:m.end()] + deps + s[m.end():]
    gradle.write_text(s)
    print("dependencias injetadas")

pro = pathlib.Path("android/app/proguard-rules.pro")
txt = pro.read_text() if pro.exists() else ""
if "rikka.shizuku" not in txt:
    pro.write_text(txt + "\n-keep class rikka.shizuku.** { *; }\n-keep class moe.shizuku.** { *; }\n")
    print("proguard adicionado")
