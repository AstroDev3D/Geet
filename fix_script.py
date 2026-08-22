import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    lines = f.readlines()

new_lines = []
in_add = False
for line in lines:
    if "fun addTracksFromUris" in line:
        in_add = True
        new_lines.append(line)
        new_lines.append("        val appContext = getApplication<android.app.Application>()\n")
        continue
    
    if in_add:
        if "launch(kotlinx.coroutines.Dispatchers.IO)" in line:
            new_lines.append(line)
            continue
            
        line = line.replace("catch (e: Exception)", "catch (e: Throwable)")
        line = line.replace("context.cacheDir", "appContext.cacheDir")
        line = line.replace("context.contentResolver", "appContext.contentResolver")
        line = line.replace("Toast.makeText(context", "Toast.makeText(appContext")
        line = line.replace("retriever.setDataSource(context", "retriever.setDataSource(appContext")
        line = line.replace("extractor.setDataSource(context", "extractor.setDataSource(appContext")
        
        if "playTrack(newTrack)" in line:
            line = "                        launch(kotlinx.coroutines.Dispatchers.Main) {\n                            playTrack(newTrack)\n                        }\n"
    
    if line.strip() == "}":
        if in_add:
            # check if we are exiting the function? 
            # actually let's just let it be.
            pass
            
    new_lines.append(line)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.writelines(new_lines)
