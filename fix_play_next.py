import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Let's use simpler regex or split by line
def replace_func(content, func_name, new_code):
    lines = content.split('\n')
    start_idx = -1
    for i, line in enumerate(lines):
        if line.startswith(f"    fun {func_name}()"):
            start_idx = i
            break
            
    if start_idx == -1: return content
    
    # find matching brace
    brace_count = 0
    end_idx = -1
    for i in range(start_idx, len(lines)):
        if "{" in lines[i]: brace_count += lines[i].count("{")
        if "}" in lines[i]: brace_count -= lines[i].count("}")
        if brace_count == 0 and "}" in lines[i]:
            end_idx = i
            break
            
    if end_idx != -1:
        return '\n'.join(lines[:start_idx]) + '\n' + new_code + '\n' + '\n'.join(lines[end_idx+1:])
    return content

new_play_next = """    fun playNext() {
        val controller = mediaController
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNext()
            controller.play()
        }
    }"""
content = replace_func(content, "playNext", new_play_next)

new_play_prev = """    fun playPrevious() {
        val controller = mediaController
        if (controller != null) {
            if (_progress.value > 0.05f || !controller.hasPreviousMediaItem()) {
                controller.seekTo(0)
                _progress.value = 0f
            } else {
                controller.seekToPrevious()
                controller.play()
            }
        }
    }"""
content = replace_func(content, "playPrevious", new_play_prev)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
