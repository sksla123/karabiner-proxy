#!/usr/bin/env python3
import os
from pathlib import Path
import subprocess

root = Path(__file__).resolve().parent
prism = Path(os.environ.get('PRISM_ROOT', Path.home() / 'Library/Application Support/PrismLauncher'))
jdk = prism / 'java/java-runtime-epsilon/bin'
classes = root / 'build/test-classes'
classes.mkdir(parents=True, exist_ok=True)
sources = [root / 'src/main/java/dev/local/karabinerproxy' / n for n in ['StateSnapshot.java', 'KarabinerBridge.java', 'ProxySettings.java']]
sources += list((root / 'src/test/java').rglob('*.java'))
subprocess.run([str(jdk/'javac'), '--release', '25', '-d', str(classes), *map(str,sources)], check=True)
subprocess.run([str(jdk/'java'), '-ea', '-cp', str(classes), 'dev.local.karabinerproxy.BridgeTest'], check=True)
