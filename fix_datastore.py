path = "app/build.gradle.kts"
with open(path, "r") as f:
    content = f.read()
content = content.replace("// implementation(libs.androidx.datastore.preferences)", "implementation(libs.androidx.datastore.preferences)")
with open(path, "w") as f:
    f.write(content)
