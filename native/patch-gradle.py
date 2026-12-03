import pathlib

gradle = pathlib.Path("android/app/build.gradle")
s = gradle.read_text()

deps = (
    '    implementation "dev.rikka.shizuku:api:13.1.5"\n'
    '    implementation "dev.rikka.shizuku:provider:13.1.5"\n'
)

if "rikka.shizuku" not in s:
    if "dependencies {" not in s:
        raise SystemExit("bloco dependencies { nao encontrado em app/build.gradle")
    s = s.replace("dependencies {", "dependencies {\n" + deps, 1)
    gradle.write_text(s)
    print("dependencias do shizuku injetadas")
else:
    print("dependencias ja presentes")

pro = pathlib.Path("android/app/proguard-rules.pro")
txt = pro.read_text() if pro.exists() else ""
if "rikka.shizuku" not in txt:
    pro.write_text(txt + "\n-keep class rikka.shizuku.** { *; }\n-keep class moe.shizuku.** { *; }\n")
    print("regras proguard adicionadas")

# confere compileSdk
if "compileSdk 33" in s or "compileSdk 32" in s:
    s = s.replace("compileSdk 32", "compileSdk 34").replace("compileSdk 33", "compileSdk 34")
    gradle.write_text(s)
    print("compileSdk elevado para 34")
