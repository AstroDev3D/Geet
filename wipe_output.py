import re

path = "app/src/main/java/com/example/ui/PlayerSheets.kt"
with open(path, "r") as f:
    content = f.read()

start_index = content.find("@Composable\nfun OutputDevicesDialog")
if start_index == -1:
    start_index = content.find("@Composablefun OutputDevicesDialog")
    if start_index == -1:
        start_index = content.find("fun OutputDevicesDialog")

end_index = content.find("@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun MoreOptionsBottomSheet")

if start_index != -1 and end_index != -1:
    content = content[:start_index] + """
@Composable
fun OutputDevicesDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
    val devices = audioManager.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS)
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2A2A2A),
        title = { Text("Output Devices", color = Color.White) },
        text = {
            LazyColumn {
                items(devices.size) { index ->
                    val device = devices[index]
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        val icon = if (device.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || device.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                            Icons.Default.Bluetooth
                        } else {
                            Icons.Default.Speaker
                        }
                        Icon(icon, contentDescription = null, tint = Color.Gray)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(device.productName.toString().takeIf { it.isNotBlank() } ?: "Unknown Device", color = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color.Gray)
            }
        }
    )
}
""" + content[end_index:]

with open(path, "w") as f:
    f.write(content)
