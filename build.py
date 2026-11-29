#!/usr/bin/env python3
"""Build against a locally installed, unobfuscated Minecraft 26.3 Prism instance.

No Minecraft or third-party binaries are downloaded or included in the result.
PRISM_ROOT and MINECRAFT_INSTANCE may override the default locations.
"""
import os
from pathlib import Path
import shutil
import subprocess
import zipfile

root = Path(__file__).resolve().parent
prism = Path(os.environ.get('PRISM_ROOT', Path.home() / 'Library/Application Support/PrismLauncher'))
jdk = prism / 'java/java-runtime-epsilon/bin'
instance_name = os.environ.get('MINECRAFT_INSTANCE')
instances = [prism/'instances'/instance_name] if instance_name else list((prism/'instances').iterdir())
apis = []
for instance in instances:
    for game in [instance/'minecraft', instance/'.minecraft']:
        apis.extend((game/'mods').glob('fabric-api-*+26.3.jar'))
if not apis:
    raise SystemExit('Install Fabric API for 26.3 in a Prism instance first, or set MINECRAFT_INSTANCE.')
game = prism / 'libraries/com/mojang/minecraft/26.3/minecraft-26.3-client.jar'
if not game.exists():
    raise SystemExit('Minecraft 26.3 client jar not found in PRISM_ROOT/libraries.')
build = root/'build'
deps = build/'deps'
deps.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(apis[0]) as archive:
    for name in archive.namelist():
        if name.endswith('.jar'):
            (deps/Path(name).name).write_bytes(archive.read(name))
classes = build/'classes'
shutil.rmtree(classes, ignore_errors=True)
classes.mkdir(parents=True)
libraries = sorted((prism/'libraries').rglob('*.jar')) + sorted(deps.glob('*.jar'))
cp = os.pathsep.join(map(str,libraries))
sources = sorted((root/'src/main/java').rglob('*.java'))
subprocess.run([str(jdk/'javac'), '--release', '25', '-proc:none', '-cp', cp, '-d', str(classes), *map(str,sources)], check=True)
shutil.copytree(root/'src/main/resources',classes,dirs_exist_ok=True)
dist = root/'dist'
dist.mkdir(exist_ok=True)
jar = dist/'karabiner-proxy-0.2.0+mc26.3.jar'
with zipfile.ZipFile(jar,'w',compression=zipfile.ZIP_DEFLATED) as archive:
    for file in sorted(classes.rglob('*')):
        if file.is_file(): archive.write(file,file.relative_to(classes))
    archive.write(root/'LICENSE','LICENSE')
print('Built',jar.name,jar.stat().st_size,'bytes')
