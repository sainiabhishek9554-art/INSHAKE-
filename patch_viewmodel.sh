sed -i '/private val _isAppLockVerified = MutableStateFlow(false)/i \
    private val _isHackerDeckUnlocked = MutableStateFlow(false)\
    val isHackerDeckUnlocked: StateFlow<Boolean> = _isHackerDeckUnlocked.asStateFlow()\
\
    private val _isCommandCenterUnlocked = MutableStateFlow(false)\
    val isCommandCenterUnlocked: StateFlow<Boolean> = _isCommandCenterUnlocked.asStateFlow()\
' app/src/main/java/com/example/ui/InshakeViewModel.kt
