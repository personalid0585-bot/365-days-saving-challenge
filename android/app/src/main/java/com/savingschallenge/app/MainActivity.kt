package com.savingschallenge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val Ink = Color(0xFF17110E)
private val Panel = Color(0xFF2A211B)
private val Gold = Color(0xFFE9AD55)
private val Cream = Color(0xFFFFF3DF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey("AIzaSyDhJTaWy8BXsQ4-QD-FyYcXumuy_QFXKc4")
                .setApplicationId("1:1008320998185:android:365dayschallenge")
                .setProjectId("mekrani-coder")
                .setStorageBucket("mekrani-coder.firebasestorage.app")
                .build()
            FirebaseApp.initializeApp(this, options)
        }
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Ink, surface = Panel)) { SavingApp() } }
    }
}

private data class Plan(val id: String, val name: String, val count: Int, val start: Int, val inc: Int, val done: Int, val primary: Boolean)

@Composable
private fun SavingApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var plans by remember { mutableStateOf(listOf<Plan>()) }
    var selected by remember { mutableStateOf<Plan?>(null) }
    var completed by remember { mutableStateOf(setOf<Int>()) }
    var profileName by remember { mutableStateOf("") }
    var profileMobile by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newCount by remember { mutableStateOf("365") }
    var newStart by remember { mutableStateOf("1") }
    var newInc by remember { mutableStateOf("1") }
    val scope = rememberCoroutineScope()

    suspend fun loadPlans(uid: String) {
        val snap = db.collection("users").document(uid).collection("challenges").orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).get().await()
        plans = snap.documents.map { d ->
            Plan(d.id, d.getString("name") ?: "Saving Challenge", (d.getLong("count") ?: 365).toInt(),
                (d.getLong("start") ?: 1).toInt(), (d.getLong("inc") ?: 1).toInt(),
                (d.getLong("completedCount") ?: 0).toInt(), d.getBoolean("isPrimary") ?: false)
        }
        if (selected == null) selected = plans.firstOrNull { it.primary } ?: plans.firstOrNull()
    }

    suspend fun loadSteps(uid: String, plan: Plan) {
        val snap = db.collection("users").document(uid).collection("challenges").document(plan.id).collection("completedSteps").get().await()
        completed = snap.documents.mapNotNull { it.id.toIntOrNull() }.toSet()
    }

    LaunchedEffect(user?.uid) {
        user?.let { u ->
            try {
                val profile = db.collection("users").document(u.uid).get().await()
                profileName = profile.getString("name") ?: u.displayName ?: ""
                profileMobile = profile.getString("mobile") ?: ""
                loadPlans(u.uid)
                selected?.let { loadSteps(u.uid, it) }
            } catch (e: Exception) { message = e.localizedMessage ?: "Could not load account data." }
        }
    }
    LaunchedEffect(selected?.id) {
        val u = user
        val p = selected
        if (u != null && p != null) try { loadSteps(u.uid, p) } catch (_: Exception) {}
    }

    Surface(Modifier.fillMaxSize(), color = Ink) {
        if (user == null) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("365 DAYS", color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Saving Challenge", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(password, { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                Button(onClick = { scope.launch { try { auth.signInWithEmailAndPassword(email.trim(), password).await(); user = auth.currentUser; message = "" } catch (e: Exception) { message = e.localizedMessage ?: "Login failed" } } }, modifier = Modifier.fillMaxWidth()) { Text("LOGIN") }
                Text(message, color = Gold)
                Text("Use your existing website account. New account registration remains available on the website.", color = Cream.copy(alpha = .7f), modifier = Modifier.padding(top = 14.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("365 DAYS", color = Gold, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Saving Challenge", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { auth.signOut(); user = null; selected = null; completed = emptySet() }) { Text("Logout", color = Gold) }
                }
                Text(if (profileName.isBlank()) user?.email ?: "" else "Welcome, $profileName", color = Cream.copy(alpha = .75f))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Your challenges", color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showCreate = true }) { Text("+ NEW", color = Gold) }
                }
                if (plans.isEmpty()) {
                    Text("No saved challenges found yet. Create one to begin.", color = Cream.copy(alpha = .7f))
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(plans) { p ->
                            Card(colors = CardDefaults.cardColors(containerColor = if (selected?.id == p.id) Color(0xFF493323) else Panel), modifier = Modifier.fillMaxWidth().clickable { selected = p }) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(p.name, color = Cream, fontWeight = FontWeight.Bold)
                                    Text("${p.done} / ${p.count} steps completed", color = Gold)
                                    LinearProgressIndicator(progress = { if (p.count == 0) 0f else p.done.toFloat() / p.count }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = Gold, trackColor = Ink)
                                }
                            }
                        }
                    }
                }
                selected?.let { p ->
                    Spacer(Modifier.height(10.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(p.name, color = Cream, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Saved so far: ₹${completed.sumOf { p.start + (it - 1) * p.inc }}", color = Gold, fontSize = 20.sp)
                            Text("${completed.size} of ${p.count} steps", color = Cream.copy(alpha = .7f))
                            Spacer(Modifier.height(12.dp))
                            val next = (1..p.count).firstOrNull { it !in completed }
                            Button(onClick = {
                                if (next != null) scope.launch {
                                    try {
                                        val amount = p.start + (next - 1) * p.inc
                                        db.collection("users").document(user!!.uid).collection("challenges").document(p.id).collection("completedSteps").document(next.toString()).set(mapOf("step" to next, "amount" to amount, "completed" to true, "completedAt" to FieldValue.serverTimestamp())).await()
                                        db.collection("users").document(user!!.uid).collection("challenges").document(p.id).update("completedCount", completed.size + 1).await()
                                        completed = completed + next
                                        plans = plans.map { if (it.id == p.id) it.copy(done = completed.size) else it }
                                        message = "Great! ₹$amount saved for step $next 🎉"
                                    } catch (e: Exception) { message = e.localizedMessage ?: "Could not save step" }
                                }
                            }, enabled = next != null, modifier = Modifier.fillMaxWidth()) { Text(if (next == null) "CHALLENGE COMPLETED" else "MARK NEXT STEP SAVED") }
                            Text(message, color = Gold, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Profile: $profileMobile", color = Cream.copy(alpha = .55f), fontSize = 12.sp)
            }
            if (showCreate) AlertDialog(
                onDismissRequest = { showCreate = false },
                title = { Text("Create challenge") },
                text = { Column {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Challenge name") })
                    OutlinedTextField(newCount, { newCount = it }, label = { Text("Number of days / steps") })
                    OutlinedTextField(newStart, { newStart = it }, label = { Text("First saving amount (₹)") })
                    OutlinedTextField(newInc, { newInc = it }, label = { Text("Increase per step (₹)") })
                } },
                confirmButton = { TextButton(onClick = { scope.launch {
                    val count = newCount.toIntOrNull(); val start = newStart.toIntOrNull(); val inc = newInc.toIntOrNull()
                    if (newName.isBlank() || count == null || count !in 1..1000 || start == null || start < 1 || inc == null || inc < 0) { message = "Enter valid challenge details." }
                    else try {
                        db.collection("users").document(user!!.uid).collection("challenges").add(mapOf("name" to newName.trim(), "type" to "custom", "count" to count, "start" to start, "inc" to inc, "unit" to "step", "goal" to (1..count).sumOf { start + (it - 1) * inc }, "completedCount" to 0, "createdAt" to FieldValue.serverTimestamp())).await()
                        loadPlans(user!!.uid); showCreate = false; newName = ""; message = "Challenge created."
                    } catch (e: Exception) { message = e.localizedMessage ?: "Could not create challenge" }
                }) { Text("CREATE") } },
                dismissButton = { TextButton(onClick = { showCreate = false }) { Text("CANCEL") } }
            )
        }
    }
}
