"""a spike, not shipped: builds game_shader_dx9.dll for half-life 2's own engine (source\\spike\\hc_spike_shader.cpp), a
LightmappedGeneric under the stock name, to see whether hl2.exe takes a mod's world shader over its own the way
deathmatch's engine does (digging through half-life's walls hangs on that). it needs valve's 2015 singleplayer tree
only (not hl2dm-sp, which left github) and visual studio. the dll ends up in build\\spike.

    python tools/build/spike_hl2_shader.py
"""

import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))  # tools\, where the halfcraft package is
sys.path.insert(0, str(Path(__file__).resolve().parent))  # tools\build, for setup_sdk
from setup_sdk import setup

from halfcraft import REPO, ToolError, build, commands, sdk

PROJECT = "game_shader_dx9_hcspike"
FILES = (f"{PROJECT}.vpc", "hc_spike_shader.cpp")
ENTRY = f'\r\n$Project "{PROJECT}"\r\n{{\r\n\t"materialsystem\\stdshaders\\{PROJECT}.vpc" [$EPISODIC]\r\n}}\r\n'.encode("ascii")
LIBS = ("tier1", "mathlib")  # valve's vs2013 copies don't link with today's crt (sdk.TREES["hl2"].libs)
DLL = "game_shader_dx9.dll"
OUT = REPO / "build/spike"


def main() -> None:
    tree = sdk.TREES["hl2"]
    setup(tree)
    src = tree.source()
    shaders = src / "materialsystem/stdshaders"
    for name in FILES:
        shutil.copy2(REPO / "source/spike" / name, shaders / name)
    projects = src / "vpc_scripts/projects.vgc"
    if PROJECT.encode("ascii") not in projects.read_bytes():
        projects.write_bytes(projects.read_bytes() + ENTRY)

    vpc = [src / "devtools/bin/vpc.exe", "/episodic", f"+{PROJECT}", *(f"+{lib}" for lib in LIBS), "/f"]
    commands.run(vpc, timeout=build.VPC_SECONDS, what="vpc", cwd=src)
    chain = build.toolchain("Release")
    build.LOGS.mkdir(parents=True, exist_ok=True)
    for lib in LIBS:
        build.msbuild(chain, f"{lib}/{lib}.vcxproj", "Win32", src, "Rebuild")
    made = sorted(shaders.glob(f"{PROJECT}*.vcxproj"))
    if not made:
        raise ToolError(f"vpc wrote no {PROJECT} project in {shaders}")
    build.msbuild(chain, str(made[0].relative_to(src)), "Win32", src)

    built = sorted(tree.path.rglob(DLL), key=lambda path: path.stat().st_mtime)
    if not built:
        raise ToolError(f"the build left no {DLL} in {tree.path}")
    OUT.mkdir(parents=True, exist_ok=True)
    shutil.copy2(built[-1], OUT / DLL)
    print(f"built {OUT / DLL} (from {built[-1]})")


if __name__ == "__main__":
    main()
