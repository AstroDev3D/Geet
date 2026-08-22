import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()
    
# We will just parse what is there and rewrite if needed.
