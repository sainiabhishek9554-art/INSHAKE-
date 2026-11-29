sed -i 's/"app_startup" -> {/"command_center" -> {\
                                        viewModel.setCommandCenterUnlocked(true)\
                                        viewModel.selectTab(2)\
                                        viewModel.voiceManager.speak("Global Command Center unlocked.", "en")\
                                    }\
                                    "hacker_deck" -> {\
                                        viewModel.setHackerDeckUnlocked(true)\
                                        viewModel.selectTab(3)\
                                        viewModel.voiceManager.speak("Hacker Deck operational.", "en")\
                                    }\
                                    "app_startup" -> {/g' app/src/main/java/com/example/MainActivity.kt
