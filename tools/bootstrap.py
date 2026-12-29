#!/usr/bin/env python3
"""Download an isolated JDK, Gradle, and Android command-line tools."""
from pathlib import Path
import concurrent.futures, hashlib, json, os, tarfile, urllib.request, zipfile
ROOT=Path(__file__).resolve().parents[1]
TOOLS=ROOT/'.tools'
TOOLS.mkdir(exist_ok=True)
def download(url, path, sha=None):
    if not path.exists():
        print('Downloading',path.name,flush=True)
        urllib.request.urlretrieve(url,path)
    if sha and hashlib.sha256(path.read_bytes()).hexdigest()!=sha:
        raise RuntimeError('Checksum mismatch: '+path.name)
def unzip(src,dst):
    with zipfile.ZipFile(src) as z:
        z.extractall(dst)
        for info in z.infolist():
            mode=info.external_attr>>16
            if mode: (dst/info.filename).chmod(mode & 0o777)
def java():
    if (TOOLS/'jdk/bin/java').exists():return
    req=urllib.request.Request('https://api.github.com/repos/adoptium/temurin21-binaries/releases/latest',headers={'User-Agent':'tv-launcher-build'})
    with urllib.request.urlopen(req,timeout=30) as r: assets=json.load(r)['assets']
    package=next(a for a in assets if a['name'].startswith('OpenJDK21U-jdk_x64_linux_hotspot_') and a['name'].endswith('.tar.gz'))
    checksum=next(a for a in assets if a['name']==package['name']+'.sha256.txt')
    with urllib.request.urlopen(checksum['browser_download_url'],timeout=30) as r: sha=r.read().decode().split()[0]
    path=TOOLS/'jdk21.tar.gz'; download(package['browser_download_url'],path,sha)
    with tarfile.open(path) as t:
        top=t.getnames()[0].split('/')[0]; t.extractall(TOOLS,filter='data')
    (TOOLS/top).rename(TOOLS/'jdk')
def gradle():
    if (TOOLS/'gradle-8.13/bin/gradle').exists():return
    url='https://services.gradle.org/distributions/gradle-8.13-bin.zip'
    with urllib.request.urlopen(url+'.sha256',timeout=30) as r: sha=r.read().decode().strip()
    path=TOOLS/'gradle-8.13-bin.zip';download(url,path,sha);unzip(path,TOOLS)
def sdk():
    dst=TOOLS/'android-sdk/cmdline-tools'
    if (dst/'latest/bin/sdkmanager').exists():return
    path=TOOLS/'commandlinetools-linux.zip'
    download('https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip',path,'4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583')
    dst.mkdir(parents=True,exist_ok=True);unzip(path,dst);(dst/'cmdline-tools').rename(dst/'latest')
if __name__=='__main__':
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as ex:
        for f in [ex.submit(java),ex.submit(gradle),ex.submit(sdk)]: f.result()
    print('Build tools ready.',flush=True)
