import pathlib, re, sys

vars_ = pathlib.Path("android/variables.gradle")
if vars_.exists():
    v = vars_.read_text()
    v = re.sub(r"minSdkVersion\s*=\s*\d+", "minSdkVersion = 23", v)
    v = re.sub(r"compileSdkVersion\s*=\s*\d+", "compileSdkVersion = 34", v)
    v = re.sub(r"targetSdkVersion\s*=\s*\d+", "targetSdkVersion = 34", v)
    vars_.write_text(v)
    print("sdk ajustado: min 23 / compile 34")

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
    s = re.sub(r"compileSdk\s+3[0-3]", "compileSdk 34", s)
    gradle.write_text(s)
    print("dependencias injetadas")

pro = pathlib.Path("android/app/proguard-rules.pro")
txt = pro.read_text() if pro.exists() else ""
if "rikka.shizuku" not in txt:
    pro.write_text(txt + "\n-keep class rikka.shizuku.** { *; }\n-keep class moe.shizuku.** { *; }\n")
    print("proguard adicionado")
