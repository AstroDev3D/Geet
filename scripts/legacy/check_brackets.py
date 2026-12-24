with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()
print(text.count('{'), text.count('}'))
