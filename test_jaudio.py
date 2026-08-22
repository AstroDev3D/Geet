path = "app/build.gradle.kts"
with open(path, "r") as f:
    content = f.read()
content = content.replace("implementation(libs.retrofit)", "implementation(libs.retrofit)\n  implementation(\"net.jthink:jaudiotagger:3.0.1\")")
with open(path, "w") as f:
    f.write(content)
