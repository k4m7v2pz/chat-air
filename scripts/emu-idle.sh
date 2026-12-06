#!/bin/bash
# 模拟器寿命看门狗（硬 TTL，不做闲置判定）
#
# 安装在 ~/bin/chat-air-emu-idle.sh，由 LaunchAgent 每 10 分钟拉起一次：
#   ~/Library/LaunchAgents/local.chat-air.emu-idle.plist  (StartInterval=600, 无 KeepAlive)
# 安装：
#   cp scripts/emu-idle.sh ~/bin/chat-air-emu-idle.sh && chmod +x ~/bin/chat-air-emu-idle.sh
#   launchctl bootstrap gui/$(id -u) ~/Library/LaunchAgents/local.chat-air.emu-idle.plist
# 为什么不做"闲置判定"：检测人是否在用的信号不可靠，误杀的代价高于多跑几小时。
# 不能用 lsof 看 5555 连接做保护——adb server 那条常驻 ESTABLISHED，会导致永不关机。
set -u
TTL_H="${TTL_H:-3}"          # 小时，可按需调；建议不要低于 1
DEV="${SIM_DEV:-emulator-5554}"
export PATH="$HOME/Library/Android/sdk/platform-tools:/usr/bin:/bin:/usr/sbin:/sbin"

adb devices | awk '{print $1}' | grep -qx "$DEV" || exit 0

PID=$(pgrep -f "qemu-system.*-avd echo-test" | head -1)
[ -z "${PID:-}" ] && exit 0

# BSD ps 只有 etime，没有 etimes
E=$(ps -o etime= -p "$PID" | tr -d ' ')
D=0; H=0; M=0; S=0
case "$E" in *-*) D=${E%%-*}; E=${E#*-} ;; esac
IFS=: read -r a b c <<< "$E"
if [ -z "${c:-}" ]; then M=$a; S=$b; else H=$a; M=$b; S=$c; fi
AGE=$(( D*86400 + H*3600 + M*60 + S ))

[ "$AGE" -lt $(( TTL_H*3600 )) ] && exit 0

# 保护：正在有人跑 adb 命令（shell / exec-out / 装机 / 抓日志）就跳过这轮。
# 注意不能用 lsof 看 5555 连接——adb server 那条是常驻的，永远 ESTABLISHED，会导致永不关机。
BUSY=$(pgrep -f "adb .*(shell|exec-out|install|uninstall|push|pull|logcat|screencap|uiautomator)" | head -1)
if [ -n "${BUSY:-}" ]; then
    echo "$(date +%F' '%T) 已超 ${TTL_H}h 但有 adb 命令在跑（pid $BUSY），跳过"
    exit 0
fi

echo "$(date +%F' '%T) 已运行 ${AGE}s (≥ ${TTL_H}h)，关机"
adb -s "$DEV" emu kill >/dev/null 2>&1