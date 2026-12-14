set -e
# Sets up JDK 17 + Gradle 8.9 + Android SDK 34 (+ static aarch64 aapt2) in /tmp/tc for tools/build_apk.sh.
# sdkmanager picks up HTTPS_PROXY from the environment and fails with "407 Proxy Authentication Required"
# in this sandbox, while direct downloads work, so the proxy variables are dropped for it.
mkdir -p /tmp/tc
cd /tmp/tc
curl -sL -o jdk.tgz "https://api.adoptium.net/v3/binary/latest/17/ga/linux/aarch64/jdk/hotspot/normal/eclipse" && mkdir -p jdk && tar xzf jdk.tgz -C jdk --strip-components=1
curl -sL -o gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip && unzip -q gradle.zip
curl -sL -o clt.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip && mkdir -p sdk/cmdline-tools && unzip -q clt.zip -d sdk/cmdline-tools && mv sdk/cmdline-tools/cmdline-tools sdk/cmdline-tools/latest
export JAVA_HOME=/tmp/tc/jdk
yes | env -u HTTPS_PROXY -u HTTP_PROXY -u https_proxy -u http_proxy sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/tmp/tc/sdk "platforms;android-34" "build-tools;34.0.0" "platform-tools" >/dev/null
echo SETUP_OK
cd /tmp/tc && curl -sL -o arm.zip https://github.com/lzhiyong/android-sdk-tools/releases/download/35.0.2/android-sdk-tools-static-aarch64.zip && mkdir -p armtools && unzip -q -o arm.zip -d armtools
