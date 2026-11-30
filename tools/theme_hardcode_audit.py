from pathlib import Path
import re
from collections import Counter, defaultdict

root = Path("app/src/main/java/com/cherry/focusgate")
out = Path("reports/theme-hardcode-audit-latest.txt")

files = sorted(root.glob("*.kt"))
files = [p for p in files if p.name != "FocusGateThemeEngine.kt"]

fun_re = re.compile(
    r'^\s*(?:@Composable\s*)?(?:private\s+)?fun\s+([A-Za-z0-9_]+)\s*\(',
    re.M
)

color_re = re.compile(r'Color\(0x[0-9A-Fa-f]{8}\)')

def function_for_line(fun_starts, line_no):
    current = "TOP_LEVEL"
    for start_line, name in fun_starts:
        if start_line <= line_no:
            current = name
        else:
            break
    return current

by_file = Counter()
by_func = Counter()
by_color = Counter()
samples = defaultdict(list)

for p in files:
    text = p.read_text(errors="ignore")
    lines = text.splitlines()

    fun_starts = []
    for m in fun_re.finditer(text):
        line_no = text[:m.start()].count("\n") + 1
        fun_starts.append((line_no, m.group(1)))

    for i, line in enumerate(lines, 1):
        matches = color_re.findall(line)
        if not matches:
            continue

        fn = function_for_line(fun_starts, i)

        for c in matches:
            by_file[p.name] += 1
            by_func[(p.name, fn)] += 1
            by_color[c] += 1

            if len(samples[(p.name, fn)]) < 12:
                samples[(p.name, fn)].append((i, line.strip()))

with out.open("w") as f:
    def w(x=""):
        print(x)
        f.write(x + "\n")

    w("===== THEME HARDCODE DETOX AUDIT LATEST =====")
    w("Excluye FocusGateThemeEngine.kt porque ahí viven los tokens.")
    w()

    w("===== POR ARCHIVO =====")
    for name, count in by_file.most_common():
        w(f"{count:4d}  {name}")

    w()
    w("===== TOP COLORES HARDCODEADOS =====")
    for color, count in by_color.most_common(40):
        w(f"{count:4d}  {color}")

    w()
    w("===== TOP FUNCIONES / COMPONENTES =====")
    for (file, fn), count in by_func.most_common(80):
        w(f"{count:4d}  {file} :: {fn}")

    w()
    w("===== SAMPLES POR ARCHIVO PRIORITARIO =====")
    for wanted in [
        "MainActivity.kt",
        "LoginActivity.kt",
        "ProfileActivity.kt",
        "AccountSecurityActivity.kt",
        "AppRulesActivity.kt",
        "BankingSafeModeActivity.kt",
        "EditProfileActivity.kt",
        "AvatarCropActivity.kt",
        "BlockActivity.kt",
        "FocusGateBrand.kt",
    ]:
        printed_header = False
        for (file, fn), count in by_func.most_common():
            if file != wanted:
                continue

            if not printed_header:
                w()
                w(f"##### {wanted} #####")
                printed_header = True

            w()
            w(f"### {fn} ({count})")
            for line_no, line in samples[(file, fn)]:
                w(f"{line_no:5d}: {line}")

print()
print(f"Reporte completo: {out}")
