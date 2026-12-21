>Online") }
    var busy by remember { mutableStateOf(false) }

    fun send(text: String) {
        if (text.isBlank() || busy) return
        input = ""
        val command = CommandRouter.handle(context, text)
        if (command != null) {
            status = command
            voice.speak(command)
            return
        }
        if (keys.apiKey.isEmpty()) {
            status = "Add your API key in Settings"
            return
        }
        chat.add("user" to text)
        busy = true
        status = "Thinking..."
        val history = chat.takeLast(11).dropWhile { it.first != "user" }
        scope.launch {
            val reply = withContext(Dispatchers.IO) {
                GeminiClient.ask(keys.apiKey, keys.model, if (gf) GeminiClient.GF else GeminiClient.JARVIS, history)
            }
            if (reply.startsWith("Error")) {
                chat.removeAt(chat.lastIndex)
                input = text
                status = reply
            } else {
                chat.add("model" to reply)
                status = "Online"
                voice.speak(reply)
            }
            busy = false
        }
    }

    fun listen() = voice.listen({ send(it) }, { status = it })
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) listen() else status = "Mic permission denied"
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (gf) "GF MODE  " else "JARVIS MODE  ", color = MaterialTheme.colorScheme.primary)
            Switch(checked = gf, onCheckedChange = onMode)
        }
        OutlinedButton(
            onClick = {
                if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) listen()
                else mic.launch(Manifest.permission.RECORD_AUDIO)
            },
            shape = CircleShape,
            modifier = Modifier.size(130.dp).border(4.dp, MaterialTheme.colorScheme.primary, CircleShape)
        ) { Text("MYRA", fontSize = 22.sp) }
        Text(status, Modifier.padding(8.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true) {
            items(chat.asReversed()) { (role, text) ->
                SelectionContainer {
                    Text(
                        (if (role == "user") "You: " else "Myra: ") + text,
                        Modifier.padding(vertical = 6.dp),
                        color = if (role == "user") Color.White else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text("Ask or type: open YouTube") })
            TextButton(onClick = { send(input) }, enabled = !busy) { Text("SEND") }
        }
    }
}

@Composable
fun SettingsScreen(keys: ApiKeyManager) {
    val context = LocalContext.current
    var key by remember { mutableStateOf(keys.apiKey) }
    var model by remember { mutableStateOf(keys.model) }
    var auto by remember { mutableStateOf(keys.autoReply) }
    var note by remember { mutableStateOf("") }
    val role = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        note = if (it.resultCode == android.app.Activity.RESULT_OK) "Call screening enabled" else "Call screening not enabled"
    }
    val phone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java)
            role.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        } else note = "Call screening needs Android 10+"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("Gemini API key") },
            visualTransformation = PasswordVisualTransformation(), singleLine = true)
        OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Model") }, singleLine = true)
        Button(onClick = { keys.apiKey = key; keys.model = model; note = "Saved" }) { Text("Save") }
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Enable YouTube ad skipper") }
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Allow notification access") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("WhatsApp auto-reply  ")
            Switch(auto, { auto = it; keys.autoReply = it })
        }
        Button(onClick = { phone.launch(Manifest.permission.READ_PHONE_STATE) }) { Text("Set up call screening") }
        Text(note)
    }
}

@Composable
fun SocialScreen() {
    Column(Modifier.padding(top = 16.dp)) {
        Text("Social Upload", style = MaterialTheme.typography.headlineSmall)
        Text("YouTube and Instagram uploads are planned for a later phase.")
    }
}
