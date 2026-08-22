import os

tvm_file = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(tvm_file, "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if "application: Application, private val repository: TrackRepository) : AndroidViewModel(application) {" in line:
        continue
    new_lines.append(line)

with open(tvm_file, "w") as f:
    f.writelines(new_lines)
