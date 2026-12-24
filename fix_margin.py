with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

text = text.replace("val navBottomMargin = 12.dp + sysBottom", "val navBottomMargin = sysBottom")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
