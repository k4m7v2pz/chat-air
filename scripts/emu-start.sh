#!/bin/bash
# 启动 echo-test 安卓模拟器（必须经 Terminal.app 拿到 Hypervisor 权限，直接跑 emulator 会 HVF denied）
# 数据分区已持久化到 ~/.android/avd/echo-test.avd/userdata-qemu.img，冷启动不再丢已装应用和 prefs
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
exec emulator -avd echo-test -no-window -no-snapshot -gpu swiftshader_indirect -memory 3072 -dns-server 223.5.5.5
