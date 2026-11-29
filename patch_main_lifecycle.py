path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

target = "    override fun onCreate(savedInstanceState: Bundle?) {"
lifecycle_code = """    override fun onResume() {
        super.onResume()
        UsbConnectionManager.initialize(this)
    }

    override fun onPause() {
        super.onPause()
        UsbConnectionManager.unregister(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {"""

if "override fun onResume()" not in content:
    content = content.replace(target, lifecycle_code)

with open(path, "w") as f:
    f.write(content)

print("MainActivity lifecycle updated.")
