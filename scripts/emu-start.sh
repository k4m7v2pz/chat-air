#!/bin/bash
# 启动 echo-test 安卓模拟器（后台，不依赖 Terminal.app）
#
# 模拟器跑在 launchd 的用户 GUI 会话里（label: local.chat-air.emu），
# 这样既能拿到 Hypervisor 权限，也不会在 Dock / 屏幕上留下终端窗口。
# 实现在 ~/bin/chat-air-emu.sh，plist 在 ~/Library/LaunchAgents/local.chat-air.emu.plist。
# 注意：脚本和 plist 必须放在 ~/Documents 之外，否则 launchd 会因 TCC 拒绝访问。
set -e
LABEL="gui/$(id -u)/local.chat-air.emu"
if ! launchctl print "$LABEL" >/dev/null 2>&1; then
    launchctl bootstrap "gui/$(id -u)" ~/Library/LaunchAgents/local.chat-air.emu.plist
fi
launchctl kickstart -k "$LABEL"

export PATH="$HOME/Library/Android/sdk/platform-tools:$PATH"
adb wait-for-device
for i in $(seq 1 60); do
    [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && { echo "emulator ready"; exit 0; }
    sleep 3
done
echo "emulator boot timeout" >&2
exit 1
