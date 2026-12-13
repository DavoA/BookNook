"""Downloads the book fonts from the google/fonts repository (all OFL-licensed).

File names in google/fonts change between static and variable releases, so each
directory is listed through the GitHub API and the first matching pattern wins.
Output names are normalised to <Family>.ttf, <Family>-Bold.ttf (static only),
<Family>-Italic.ttf. A missing font only prints a warning: the app falls back.
"""
import json
import os
import re
import sys
import urllib.request

OUT = sys.argv[1]
TOKEN = os.environ.get("GITHUB_TOKEN", "")

FONTS = {
    # dir: {output name: [patterns in order of preference]}
    "cormorantgaramond": {
        "CormorantGaramond.ttf": [r"CormorantGaramond\[.*\]\.ttf", r"CormorantGaramond-Medium\.ttf", r"CormorantGaramond-Regular\.ttf"],
        "CormorantGaramond-Bold.ttf": [r"CormorantGaramond-Bold\.ttf"],
        "CormorantGaramond-Italic.ttf": [r"CormorantGaramond-Italic\[.*\]\.ttf", r"CormorantGaramond-MediumItalic\.ttf", r"CormorantGaramond-Italic\.ttf"],
    },
    "ebgaramond": {
        "EBGaramond.ttf": [r"EBGaramond\[.*\]\.ttf", r"EBGaramond-Regular\.ttf"],
        "EBGaramond-Bold.ttf": [r"EBGaramond-Bold\.ttf"],
        "EBGaramond-Italic.ttf": [r"EBGaramond-Italic\[.*\]\.ttf", r"EBGaramond-Italic\.ttf"],
    },
    "oldstandardtt": {
        "OldStandard.ttf": [r"OldStandard.*\[.*\]\.ttf", r"OldStandard-Regular\.ttf", r"OldStandardTT-Regular\.ttf"],
        "OldStandard-Bold.ttf": [r"OldStandard-Bold\.ttf", r"OldStandardTT-Bold\.ttf"],
        "OldStandard-Italic.ttf": [r"OldStandard-Italic.*\.ttf", r"OldStandardTT-Italic\.ttf"],
    },
    "literata": {
        "Literata.ttf": [r"Literata\[.*\]\.ttf", r"Literata-Regular\.ttf"],
        "Literata-Italic.ttf": [r"Literata-Italic\[.*\]\.ttf", r"Literata-Italic\.ttf"],
    },
    "lora": {
        "Lora.ttf": [r"Lora\[.*\]\.ttf", r"Lora-Regular\.ttf"],
        "Lora-Italic.ttf": [r"Lora-Italic\[.*\]\.ttf", r"Lora-Italic\.ttf"],
    },
}


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "booknook-ci"})
    if TOKEN and "api.github.com" in url:
        req.add_header("Authorization", f"Bearer {TOKEN}")
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


os.makedirs(OUT, exist_ok=True)
for directory, outputs in FONTS.items():
    try:
        listing = json.loads(get(f"https://api.github.com/repos/google/fonts/contents/ofl/{directory}"))
    except Exception as e:  # noqa: BLE001
        print(f"::warning::cannot list {directory}: {e}")
        continue
    files = {f["name"]: f["download_url"] for f in listing if f["name"].endswith(".ttf")}
    print(directory, "->", sorted(files))
    for out_name, patterns in outputs.items():
        match = next((n for p in patterns for n in sorted(files) if re.fullmatch(p, n)), None)
        if not match:
            if not out_name.endswith("-Bold.ttf"):
                print(f"::warning::no file for {out_name}")
            continue
        with open(os.path.join(OUT, out_name), "wb") as fh:
            fh.write(get(files[match]))
        print(f"  {out_name} <- {match}")
