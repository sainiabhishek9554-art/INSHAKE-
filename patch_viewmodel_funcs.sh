sed -i '/fun setAppLockEnabled/i \
    fun setHackerDeckUnlocked(unlocked: Boolean) {\
        _isHackerDeckUnlocked.value = unlocked\
    }\
\
    fun setCommandCenterUnlocked(unlocked: Boolean) {\
        _isCommandCenterUnlocked.value = unlocked\
    }\
' app/src/main/java/com/example/ui/InshakeViewModel.kt
