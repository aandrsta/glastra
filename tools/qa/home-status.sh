#!/system/bin/sh
# Run with adb shell sh on an unlocked Galaxy A15 in portrait, with Glastra
# foreground and "Bilah ala iPhone" enabled. Never dump notification content.
set -eu

check_home() {
    state=$(dumpsys window | grep -E 'mCurrentFocus=|mTopIsFullscreen=|InsetsSource id=.*type=statusBars frame=')
    echo "$state" | grep -q 'mCurrentFocus=.*com.dimsseung.glastra/.*HomeActivity' ||
        { echo "Glastra does not have focus"; exit 1; }
    echo "$state" | grep -q 'mTopIsFullscreen=false' ||
        { echo "Home requested fullscreen"; exit 1; }
    echo "$state" | grep -q 'type=statusBars frame=.*visible=true' ||
        { echo "System status bar is hidden"; exit 1; }
    if dumpsys window windows | grep -q 'Window #[0-9]* Window{.*Glastra Global}:'; then
        echo "Global overlay is still attached on Home"
        exit 1
    fi
}

check_home
for x in 140 960; do
    input swipe "$x" 1 "$x" 1450 425
    sleep 1
    if ! dumpsys window | grep 'mCurrentFocus=.*NotificationShade' >/dev/null; then
        echo "System UI did not take focus at x=$x"
        exit 1
    fi
    cmd statusbar collapse
    # Exceed the old 2400 ms retraction timeout.
    sleep 3
    check_home
done
echo "PASS: Home kept the system status bar visible after both pulls"
