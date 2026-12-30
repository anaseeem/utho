#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="$HOME/workspace/tools/android/jdk-17.0.21.1+2"
export ANDROID_HOME="$HOME/workspace/tools/android/sdk"
export GRADLE_USER_HOME="$PWD/.gradle-home"
mkdir -p "$GRADLE_USER_HOME"
echo "sdk.dir=$ANDROID_HOME" > local.properties
python3 - <<'PY'
import os, urllib.parse, pathlib
props = ["android.useAndroidX=true", "kotlin.code.style=official", "org.gradle.daemon=false", "systemProp.http.nonProxyHosts=localhost|127.0.0.1", "systemProp.https.nonProxyHosts=localhost|127.0.0.1"]
proxy = os.environ.get("https_proxy") or os.environ.get("HTTPS_PROXY")
if proxy:
    p = urllib.parse.urlparse(proxy)
    for scheme in ("http", "https"):
        props.append(f"systemProp.{scheme}.proxyHost={p.hostname}")
        props.append(f"systemProp.{scheme}.proxyPort={p.port}")
        if p.username:
            props.append(f"systemProp.{scheme}.proxyUser={urllib.parse.unquote(p.username)}")
        if p.password:
            props.append(f"systemProp.{scheme}.proxyPassword={urllib.parse.unquote(p.password)}")
pathlib.Path(os.environ["GRADLE_USER_HOME"], "gradle.properties").write_text("\n".join(props) + "\n")
PY
"$HOME/workspace/tools/android/gradle-8.11.1/bin/gradle" assembleRelease --console=plain --no-daemon
cp app/build/outputs/apk/release/app-release.apk dist-Utho.apk
ls -lh dist-Utho.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify dist-Utho.apk && echo "signature OK"
"$ANDROID_HOME/build-tools/35.0.0/aapt" dump badging dist-Utho.apk | head -4
