sed -i 's/fun selectTab(tab: Int) {/fun selectTab(tab: Int) {\
        if (tab == 2 \&\& !_isCommandCenterUnlocked.value) {\
            triggerBiometricsForAppLock("command_center")\
            return\
        }\
        if (tab == 3 \&\& !_isHackerDeckUnlocked.value) {\
            triggerBiometricsForAppLock("hacker_deck")\
            return\
        }/' app/src/main/java/com/example/ui/InshakeViewModel.kt
