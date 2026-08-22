import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

def replace_func(content, func_name, new_code):
    lines = content.split('\n')
    start_idx = -1
    for i, line in enumerate(lines):
        if line.startswith(f"    fun {func_name}("):
            start_idx = i
            break
            
    if start_idx == -1: return content
    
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

new_reorder = """    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }"""
content = replace_func(content, "reorderQueue", new_reorder)

new_remove = """    fun removeFromQueue(track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val index = currentQueue.indexOf(track)
        if (index != -1) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }"""
content = replace_func(content, "removeFromQueue", new_remove)

new_clear = """    fun clearQueue() {
        _queue.value = emptyList()
        mediaController?.clearMediaItems()
    }"""
content = replace_func(content, "clearQueue", new_clear)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
