import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# Add imports
imports = """import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.LocalBackgroundLayer
import androidx.compose.ui.draw.drawWithContent
"""
text = imports + text

# find NavHost 
navhost_target = """                        NavHost(
                            navController = navController, 
                            startDestination = startDest,
                            modifier = Modifier.fillMaxSize()
                        )"""
                        
navhost_replacement = """                        val backgroundLayer = rememberGraphicsLayer()
                        CompositionLocalProvider(LocalBackgroundLayer provides backgroundLayer) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                NavHost(
                                    navController = navController, 
                                    startDestination = startDest,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            backgroundLayer.record {
                                                this@drawWithContent.drawContent()
                                            }
                                            drawLayer(backgroundLayer)
                                        }
                                )"""

text = text.replace(navhost_target, navhost_replacement)

# We need to close the CompositionLocalProvider and Box at the very end of the main Box
# Let's find the closing of the main Box which is around line 300.
# The end of the Box is right before `val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()`

end_target = """                        }
                    }
                    val showPlayerBottomSheet"""

end_replacement = """                        }
                            } // close CompositionLocalProvider Box
                        } // close CompositionLocalProvider
                    }
                    val showPlayerBottomSheet"""
                    
text = text.replace(end_target, end_replacement)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
    
print("Updated MainActivity.kt")
