path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("@OptIn(ExperimentalLayoutApi::class)\n    override fun onResume()", "    override fun onResume()")
content = content.replace("override fun onCreate(savedInstanceState: Bundle?) {", "@OptIn(ExperimentalLayoutApi::class)\n    override fun onCreate(savedInstanceState: Bundle?) {")

with open(path, "w") as f:
    f.write(content)

print("OptIn fixed.")
