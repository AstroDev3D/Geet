sed -i 's/\\\\[(\\\\d{2}):(\\\\d{2})\\\\.(\\\\d{2,3})\\\\]/\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\]/g' app/src/main/java/com/example/ui/PlayerViews.kt

# The extra } is around line 138-140. I will just search for Spacer(modifier = Modifier.weight(1f)) and remove the } right above it.
sed -i '/Spacer(modifier = Modifier.weight(1f))/ {
    N
}' app/src/main/java/com/example/ui/PlayerViews.kt 
