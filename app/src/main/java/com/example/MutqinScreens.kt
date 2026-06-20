package com.example

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ===================================
// MAIN ROUTER / CONTAINER COMPOSABLE
// ===================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MutqinMainContainer(viewModel: MutqinViewModel) {
    val currentRole by viewModel.currentRole.collectAsState()
    val selectedSantriId by viewModel.selectedSantriId.collectAsState()
    val selectedUstadzId by viewModel.selectedUstadzId.collectAsState()

    // Current Screen Tabs per Role
    var santriTab by remember { mutableStateOf("home") } // home, setor, riwayat, peta
    var ustadzTab by remember { mutableStateOf("home") } // home, tatap_muka, profil
    var adminTab by remember { mutableStateOf("users") }  // users

    // Active appraisal/penilaian item
    var activeEvaluationSetoranId by remember { mutableStateOf<String?>(null) }

    // Active Profile viewing
    var activeProfileSantriId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            MutqinTopBar(
                currentRole = currentRole,
                notifications = viewModel.notifications,
                onClearNotifications = { viewModel.notifications.clear() }
            )
        },
        bottomBar = {
            MutqinBottomNavigationBar(
                currentRole = currentRole,
                santriTab = santriTab,
                ustadzTab = ustadzTab,
                adminTab = adminTab,
                onSantriTabSelected = { santriTab = it; activeEvaluationSetoranId = null },
                onUstadzTabSelected = { ustadzTab = it; activeEvaluationSetoranId = null },
                onAdminTabSelected = { adminTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding)
        ) {
            // Main content based on role
            when (currentRole) {
                "Santri" -> {
                    val currentSantri = viewModel.santriList.find { it.id == selectedSantriId } ?: viewModel.santriList[0]
                    when (santriTab) {
                        "home" -> SantriHomeScreen(
                            santri = currentSantri,
                            viewModel = viewModel,
                            onNavigateToSetor = { santriTab = "setor" },
                            onNavigateToHistory = { santriTab = "riwayat" }
                        )
                        "setor" -> SantriSetorScreen(
                            santri = currentSantri,
                            viewModel = viewModel,
                            onSuccessSetor = {
                                santriTab = "home"
                            }
                        )
                        "riwayat" -> SantriRiwayatScreen(
                            santri = currentSantri,
                            viewModel = viewModel
                        )
                        "peta" -> SantriPetaScreen(
                            santri = currentSantri,
                            viewModel = viewModel
                        )
                    }
                }
                "Ustadz" -> {
                    val currentUstadz = viewModel.ustadzList.find { it.id == selectedUstadzId } ?: viewModel.ustadzList[0]
                    
                    if (activeEvaluationSetoranId != null) {
                        // Evaluation screen
                        val evaluationSetoran = viewModel.setoranList.find { it.id == activeEvaluationSetoranId }
                        if (evaluationSetoran != null) {
                            UstadzPenilaianScreen(
                                setoran = evaluationSetoran,
                                viewModel = viewModel,
                                onEvaluationSaved = {
                                    activeEvaluationSetoranId = null
                                    ustadzTab = "home"
                                },
                                onCancel = {
                                    activeEvaluationSetoranId = null
                                }
                            )
                        } else {
                            activeEvaluationSetoranId = null
                        }
                    } else if (activeProfileSantriId != null) {
                        // Detailed Santri Profile
                        val profileSantri = viewModel.santriList.find { it.id == activeProfileSantriId }
                        if (profileSantri != null) {
                            UstadzEditProfileSantriScreen(
                                santri = profileSantri,
                                viewModel = viewModel,
                                onBack = { activeProfileSantriId = null }
                            )
                        } else {
                            activeProfileSantriId = null
                        }
                    } else {
                        when (ustadzTab) {
                            "home" -> UstadzHomeScreen(
                                ustadz = currentUstadz,
                                viewModel = viewModel,
                                onEvaluateSetoran = { activeEvaluationSetoranId = it },
                                onOpenSantriProfile = { activeProfileSantriId = it }
                            )
                            "tatap_muka" -> UstadzTatapMukaScreen(
                                ustadz = currentUstadz,
                                viewModel = viewModel,
                                onFinished = {
                                    ustadzTab = "home"
                                }
                            )
                            "profil" -> UstadzProfilSantriOverviewScreen(
                                ustadz = currentUstadz,
                                viewModel = viewModel,
                                onManageTarget = { activeProfileSantriId = it }
                            )
                        }
                    }
                }
                "Admin" -> {
                    when (adminTab) {
                        "users" -> AdminManageUsersScreen(viewModel = viewModel)
                    }
                }
            }

            // floating role switcher in the bottom-right corner
            RoleSwitcherWidget(
                currentRole = currentRole,
                viewModel = viewModel,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}

// ===================================
// LAYOUT: HEADER TOP BAR
// ===================================

@Composable
fun MutqinTopBar(
    currentRole: String,
    notifications: List<String>,
    onClearNotifications: () -> Unit
) {
    var showNotifDialog by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Masjid/Quran badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(NeoAccent, shape = RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🕌", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "MUTQIN",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        fontFamily = FontFamily.SansSerif
                    )
                    Text(
                        text = "Setoran Hafalan Al-Qur'an",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Role badge
                Box(
                    modifier = Modifier
                        .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = currentRole.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = NeoPrimary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Notification Bell with badge count
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color.White, shape = RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        .clickable { showNotifDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifikasi",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    if (notifications.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.TopEnd)
                                .background(NeoAccent, shape = CircleShape)
                                .border(1.dp, Color.Black, shape = CircleShape)
                        )
                    }
                }
            }
        }
        Divider(color = Color.Black, thickness = 3.dp)

        // Expanded Notification alert bar if there's an unread item
        if (notifications.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NeoAccent)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📢",
                    fontSize = 14.sp,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = notifications[0],
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
            }
            Divider(color = Color.Black, thickness = 2.dp)
        }
    }

    if (showNotifDialog) {
        AlertDialog(
            onDismissRequest = { showNotifDialog = false },
            confirmButton = {
                NeoButton(
                    onClick = { showNotifDialog = false },
                    backgroundColor = NeoPrimary
                ) {
                    Text("Tutup", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = { onClearNotifications() }) {
                        Text("Hapus Semua", color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            },
            title = {
                Text("Log Notifikasi Real-time", fontWeight = FontWeight.Black, fontSize = 18.sp)
            },
            text = {
                if (notifications.isEmpty()) {
                    Text("Belum ada notifikasi baru.", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 250.dp)) {
                        items(notifications) { notif ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                    .padding(8.dp)
                            ) {
                                Text(notif, fontSize = 12.sp, color = Color.Black, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.border(3.dp, Color.Black, shape = RoundedCornerShape(6.dp))
        )
    }
}

// ===================================
// LAYOUT: BOTTOM NAVIGATION BAR
// ===================================

@Composable
fun MutqinBottomNavigationBar(
    currentRole: String,
    santriTab: String,
    ustadzTab: String,
    adminTab: String,
    onSantriTabSelected: (String) -> Unit,
    onUstadzTabSelected: (String) -> Unit,
    onAdminTabSelected: (String) -> Unit
) {
    Column {
        Divider(color = Color.Black, thickness = 3.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
                .padding(vertical = 6.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
        when (currentRole) {
            "Santri" -> {
                BottomNavItem(
                    label = "Beranda",
                    iconString = "🏠",
                    selected = santriTab == "home",
                    onClick = { onSantriTabSelected("home") }
                )
                BottomNavItem(
                    label = "Setor",
                    iconString = "🎤",
                    selected = santriTab == "setor",
                    onClick = { onSantriTabSelected("setor") }
                )
                BottomNavItem(
                    label = "Riwayat",
                    iconString = "📜",
                    selected = santriTab == "riwayat",
                    onClick = { onSantriTabSelected("riwayat") }
                )
                BottomNavItem(
                    label = "Peta",
                    iconString = "🗺️",
                    selected = santriTab == "peta",
                    onClick = { onSantriTabSelected("peta") }
                )
            }
            "Ustadz" -> {
                BottomNavItem(
                    label = "Antrean",
                    iconString = "📥",
                    selected = ustadzTab == "home",
                    onClick = { onUstadzTabSelected("home") }
                )
                BottomNavItem(
                    label = "Tatap Muka",
                    iconString = "🤝",
                    selected = ustadzTab == "tatap_muka",
                    onClick = { onUstadzTabSelected("tatap_muka") }
                )
                BottomNavItem(
                    label = "Santri",
                    iconString = "👥",
                    selected = ustadzTab == "profil",
                    onClick = { onUstadzTabSelected("profil") }
                )
            }
            "Admin" -> {
                BottomNavItem(
                    label = "Halaqah & User",
                    iconString = "⚙️",
                    selected = adminTab == "users",
                    onClick = { onAdminTabSelected("users") }
                )
            }
        }
    }
}
}

@Composable
fun BottomNavItem(
    label: String,
    iconString: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    color = if (selected) NeoAccent else Color.White,
                    shape = RoundedCornerShape(6.dp)
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = Color.Black,
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(iconString, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            color = if (selected) NeoPrimary else Color.Black
        )
    }
}

// ===================================
// SHARING WIDGET: ROLE SWITCHER
// ===================================

@Composable
fun RoleSwitcherWidget(
    currentRole: String,
    viewModel: MutqinViewModel,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.wrapContentSize(),
        horizontalAlignment = Alignment.End
    ) {
        if (expanded) {
            NeoCard(
                backgroundColor = NeoSecondaryBg,
                modifier = Modifier
                    .width(200.dp)
                    .padding(bottom = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        "Demo Akses Utama",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Santri switchers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeRole("Santri")
                                viewModel.selectSantri("s1")
                                expanded = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🧑", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "Santri: Faiz (Juz 30)",
                            fontSize = 12.sp,
                            fontWeight = if (currentRole == "Santri") FontWeight.Black else FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeRole("Santri")
                                viewModel.selectSantri("s2")
                                expanded = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🧑", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "Santri: Ali (Pemula)",
                            fontSize = 12.sp,
                            fontWeight = if (currentRole == "Santri") FontWeight.Black else FontWeight.Medium
                        )
                    }

                    Divider(color = Color.Black, thickness = 1.dp, modifier = Modifier.padding(vertical = 6.dp))

                    // Ustadz switches
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeRole("Ustadz")
                                viewModel.selectUstadz("u1")
                                expanded = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("👳", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "Ustadz: Hasan",
                            fontSize = 12.sp,
                            fontWeight = if (currentRole == "Ustadz") FontWeight.Black else FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeRole("Ustadz")
                                viewModel.selectUstadz("u2")
                                expanded = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("👳", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "Ustadz: Ahmad",
                            fontSize = 12.sp,
                            fontWeight = if (currentRole == "Ustadz") FontWeight.Black else FontWeight.Medium
                        )
                    }

                    Divider(color = Color.Black, thickness = 1.dp, modifier = Modifier.padding(vertical = 6.dp))

                    // Admin switches
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.changeRole("Admin")
                                expanded = false
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🛡️", modifier = Modifier.padding(end = 6.dp))
                        Text(
                            "Admin Mutqin",
                            fontSize = 12.sp,
                            fontWeight = if (currentRole == "Admin") FontWeight.Black else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Toggle Switch button
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(NeoAccent, shape = CircleShape)
                .border(3.dp, Color.Black, shape = CircleShape)
                .clickable { expanded = !expanded },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (expanded) "❌" else "🔑",
                fontSize = 24.sp
            )
        }
    }
}


// ==========================================
// [SANTRI] SCREEN 1: HOME/BERANDA
// ==========================================

@Composable
fun SantriHomeScreen(
    santri: Santri,
    viewModel: MutqinViewModel,
    onNavigateToSetor: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome card
        item {
            NeoCard(backgroundColor = NeoSecondaryBg) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(NeoAccent, shape = CircleShape)
                            .border(2.dp, Color.Black, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🧑", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Assalamu'alaykum,",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = santri.nama,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                        Text(
                            text = "Halaqah: ${viewModel.halaqahList.find { it.id == santri.halaqahId }?.nama ?: "A"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }

        // Streak & Capaian Overview
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Streak Card
                NeoCard(
                    backgroundColor = if (santri.strikeDays > 0) NeoAccent else Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .height(115.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (santri.strikeDays > 0) "🔥" else "💤", fontSize = 28.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${santri.strikeDays} Hari Streak",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text("Konsistensi", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Track Progress Card
                NeoCard(
                    backgroundColor = Color.White,
                    modifier = Modifier
                        .weight(1f)
                        .height(115.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("📖", fontSize = 28.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${santri.totalAyatHafal} Ayat",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text("Selesai Hafal", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                }
            }
        }

        // Target Aktif Card
        item {
            NeoCard(backgroundColor = Color.White) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📍 TARGET AKTIF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = NeoPrimary
                        )
                        NeoBadge(text = "Tenggat: ${santri.targetDateline}")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = santri.targetDesc,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Neo-brutalist progress bar
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Progres: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .background(Color.White, shape = RoundedCornerShape(4.dp))
                                .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(santri.targetPercent / 100f)
                                    .background(NeoPrimary, shape = RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = "${santri.targetPercent}%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (santri.targetPercent > 45) Color.White else Color.Black,
                                modifier = Modifier
                                    .align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }

        // BIG BUTTON: "SETOR HAFALAN"
        item {
            NeoButton(
                onClick = onNavigateToSetor,
                backgroundColor = NeoPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text("🎤  ", fontSize = 24.sp)
                    Text(
                        "SETOR HAFALAN BARU",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Ringkasan 2 setoran terakhir
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Dua Setoran Terakhir",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black
                    )
                    Text(
                        "Lihat Semua",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoPrimary,
                        modifier = Modifier.clickable { onNavigateToHistory() }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                val mySetorans = viewModel.setoranList.filter { it.santriId == santri.id }.take(2)
                if (mySetorans.isEmpty()) {
                    Text(
                        "Belum ada setoran sebelumnya.",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        mySetorans.forEach { setoran ->
                            SetoranRowItem(setoran = setoran)
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// [SANTRI] SCREEN 2: SETOR HAFALAN (DETAILED RECORDER)
// ==========================================

@Composable
fun SantriSetorScreen(
    santri: Santri,
    viewModel: MutqinViewModel,
    onSuccessSetor: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var jenisSetoran by remember { mutableStateOf("Ziyadah") } // Ziyadah, Muroja'ah
    var selectedSurah by remember { mutableStateOf(MutqinStaticData.surahList[0]) }
    var expandSurahLoader by remember { mutableStateOf(false) }

    var ayatDari by remember { mutableStateOf("1") }
    var ayatSampai by remember { mutableStateOf("5") }

    // Audio states
    var isRecording by remember { mutableStateOf(false) }
    var isFinishedRecording by remember { mutableStateOf(false) }
    var recordTimeSeconds by remember { mutableStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var audioPlayProgress by remember { mutableStateOf(0f) }

    // Animated waveform values
    var waves = remember { listOf(20, 45, 12, 60, 30, 75, 40, 22, 55, 15, 68, 35, 80, 25, 52) }

    // Timer coroutine for recording
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordTimeSeconds = 0
            while (isRecording) {
                delay(1000)
                recordTimeSeconds += 1
            }
        }
    }

    // Timer coroutine for playback
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            audioPlayProgress = 0f
            while (isPlaying && audioPlayProgress < 1f) {
                delay(300)
                audioPlayProgress += 0.1f
            }
            if (audioPlayProgress >= 1f) {
                isPlaying = false
                audioPlayProgress = 0f
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Setor Hafalan Al-Qur'an",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Kirim setoran audio atau jadwalkan tatap muka dengan ustadz.",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // 1. Pilih Jenis Setoran
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text(
                    text = "1. JENIS SETORAN",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (jenisSetoran == "Ziyadah") NeoPrimary else Color.White,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                            .clickable { jenisSetoran = "Ziyadah" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Ziyadah (Baru)",
                            color = if (jenisSetoran == "Ziyadah") Color.White else Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (jenisSetoran == "Muroja'ah") NeoAccent else Color.White,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                            .clickable { jenisSetoran = "Muroja'ah" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Muroja'ah (Ulang)",
                            color = Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 2. Pilih Surah & Ayat rentang
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text(
                    text = "2. PILIH SURAH & RENTANG AYAT",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Custom Dropdown trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(6.dp))
                        .border(2.dp, Color.Black, shape = RoundedCornerShape(6.dp))
                        .clickable { expandSurahLoader = !expandSurahLoader }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Surah: ${selectedSurah.nama} (${selectedSurah.jumlahAyat} Ayat)",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(text = if (expandSurahLoader) "▲" else "▼", fontWeight = FontWeight.Bold)
                }

                if (expandSurahLoader) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .padding(vertical = 4.dp)
                            .background(Color.White)
                            .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    ) {
                        LazyColumn {
                            items(MutqinStaticData.surahList) { surah ->
                                Text(
                                    text = "${surah.nama} (${surah.jumlahAyat} ayat)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSurah = surah
                                            expandSurahLoader = false
                                            ayatDari = "1"
                                            ayatSampai = "5".coerceAtMost(surah.jumlahAyat.toString())
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                                Divider(color = Color.LightGray)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ayat Dari", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        NeoTextField(
                            value = ayatDari,
                            onValueChange = {
                                val v = it.filter { ch -> ch.isDigit() }
                                if (v.isEmpty() || v.toInt() <= selectedSurah.jumlahAyat) {
                                    ayatDari = v
                                }
                            },
                            placeholder = "1"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ayat Sampai", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        NeoTextField(
                            value = ayatSampai,
                            onValueChange = {
                                val v = it.filter { ch -> ch.isDigit() }
                                if (v.isEmpty() || v.toInt() <= selectedSurah.jumlahAyat) {
                                    ayatSampai = v
                                }
                            },
                            placeholder = "5"
                        )
                    }
                }
            }
        }

        // F-09: Live Mushaf Reference Panel
        val startVal = ayatDari.toIntOrNull() ?: 1
        val endVal = ayatSampai.toIntOrNull() ?: startVal
        if (startVal > 0 && endVal >= startVal) {
            NeoCard(backgroundColor = NeoSecondaryBg, modifier = Modifier.padding(bottom = 12.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📖 RUJUKAN MUSHAF (AYAT ${startVal}-${endVal})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = NeoPrimary
                        )
                        Text(
                            "API Rujukan",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in startVal..endVal.coerceAtMost(startVal + 4)) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "[Ayat $i]",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeoPrimary
                                    )
                                    Text(
                                        text = MutqinStaticData.getAyatPlaceholder(selectedSurah.nama, i),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        fontFamily = FontFamily.Serif,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                        if (endVal > startVal + 4) {
                            Text(
                                "... dan ${endVal - (startVal + 4)} ayat berikutnya (mushaf dibatasi untuk dipratinjau).",
                                fontSize = 10.sp,
                                color = Color.DarkGray,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }

        // 3. RECORDER CORE PANEL (F-07)
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 16.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "3. REKAMAN SUARA SETORAN",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // The waveform visualizer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                        .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRecording) {
                        waves.forEach { h ->
                            val dynamicHeight = remember { mutableStateOf(h) }
                            LaunchedEffect(isRecording) {
                                while (isRecording) {
                                    delay((150..300).random().toLong())
                                    dynamicHeight.value = (5..60).random()
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(dynamicHeight.value.dp)
                                    .background(NeoPrimary)
                                    .border(0.5.dp, Color.Black)
                            )
                        }
                    } else if (isPlaying) {
                        waves.forEachIndexed { idx, h ->
                            val isActive = idx < waves.size * audioPlayProgress
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(h.dp)
                                    .background(if (isActive) NeoAccent else Color.LightGray)
                                    .border(0.5.dp, Color.Black)
                            )
                        }
                    } else {
                        // Standing idle
                        waves.forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height((h / 2).dp)
                                    .background(Color.Gray)
                                    .border(0.5.dp, Color.Black)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Status Indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.Red, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Merekam... ${recordTimeSeconds}s",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Red
                        )
                    } else if (isFinishedRecording) {
                        Text(
                            "Selesai! Durasi: ${recordTimeSeconds} detik.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    } else {
                        Text(
                            "Siap Merekam Hafalan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Recorder Button Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isRecording && !isFinishedRecording) {
                        // Start Record Button
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color.Red, shape = CircleShape)
                                .border(3.dp, Color.Black, shape = CircleShape)
                                .clickable { isRecording = true }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎙️", fontSize = 28.sp)
                        }
                    } else if (isRecording) {
                        // Stop Recording Button
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(NeoAccent, shape = CircleShape)
                                .border(3.dp, Color.Black, shape = CircleShape)
                                .clickable {
                                    isRecording = false
                                    isFinishedRecording = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(Color.Black, shape = RoundedCornerShape(2.dp))
                            )
                        }
                    } else if (isFinishedRecording) {
                        // Controls for Review Playback & Re-record
                        NeoButton(
                            onClick = {
                                isPlaying = !isPlaying
                            },
                            backgroundColor = if (isPlaying) NeoAccent else NeoSecondaryBg,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (isPlaying) "⏸️ PAUSE" else "▶️ PUTAR ULANG",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        NeoButton(
                            onClick = {
                                isFinishedRecording = false
                                isPlaying = false
                                recordTimeSeconds = 0
                            },
                            backgroundColor = Color.White,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🔄 RE-REKAM", fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Action Buttons: Send Setoran
        NeoButton(
            onClick = {
                val parsedDari = ayatDari.toIntOrNull() ?: 1
                val parsedSampai = ayatSampai.toIntOrNull() ?: 1
                viewModel.submitSetoran(
                    santriId = santri.id,
                    jenis = jenisSetoran,
                    surah = selectedSurah.nama,
                    ayatDari = parsedDari,
                    ayatSampai = parsedSampai,
                    durationSeconds = recordTimeSeconds
                )
                onSuccessSetor()
            },
            backgroundColor = NeoPrimary,
            enabled = isFinishedRecording && (ayatDari.isNotEmpty()) && (ayatSampai.isNotEmpty()),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "KIRIM SETORAN KE USTADZ",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}


// ==========================================
// [SANTRI] SCREEN 3: HISTORIC RUN (RIWAYAT)
// ==========================================

@Composable
fun SantriRiwayatScreen(
    santri: Santri,
    viewModel: MutqinViewModel
) {
    val mySetorans = viewModel.setoranList.filter { it.santriId == santri.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Riwayat & Progres",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )
            Text(
                text = "Daftar seluruh setoran hafalanmu beserta nilai & koreksi ustadz.",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (mySetorans.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Belum ada setoran terdaftar.",
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = Color.Gray
                    )
                }
            }
        } else {
            items(mySetorans) { setoran ->
                var expanded by remember { mutableStateOf(false) }

                NeoCard(
                    backgroundColor = Color.White,
                    modifier = Modifier.clickable { expanded = !expanded }
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "📅 ${setoran.tanggal}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            val badgeColor = when (setoran.status) {
                                "Lulus" -> Color(0xFF66BB6A)
                                "Mengulang" -> NeoAccent
                                else -> Color.LightGray
                            }
                            NeoBadge(text = setoran.status, backgroundColor = badgeColor)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${setoran.jenis}: Surah ${setoran.surahName}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                        Text(
                            text = "Ayat ${setoran.ayatDari} s/d ${setoran.ayatSampai}  •  ${setoran.audioDurationSeconds} detik audio",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoPrimary
                        )

                        if (setoran.nilai != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black, shape = RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "SKOR: ${setoran.nilai}",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = setoran.catatan ?: "-",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.DarkGray,
                                    maxLines = if (expanded) 100 else 1
                                )
                            }
                        }

                        // Detailed corrections display if expanded and exists (F-14)
                        if (expanded && setoran.koreksi.isNotEmpty()) {
                            Divider(
                                color = Color.Black,
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Text(
                                "Koreksi Per Ayat:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.Red,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            for (item in setoran.koreksi) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                                        .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Ayat ${item.ayat}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = NeoPrimary
                                        )
                                        NeoBadge(text = item.aspek, backgroundColor = NeoAccent)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.keterangan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                            }
                        } else if (expanded && setoran.status == "Lulus" && setoran.koreksi.isEmpty()) {
                            Divider(
                                color = Color.Black,
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Text(
                                "Sempurna! Tidak ada koreksi kesalahan.",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeoPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (expanded) "Klik untuk menyembunyikan detail ▲" else "Klik untuk detail koreksi ▼",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}


// ==========================================
// [SANTRI] SCREEN 4: PETA HAFALAN (F-15)
// ==========================================

@Composable
fun SantriPetaScreen(
    santri: Santri,
    viewModel: MutqinViewModel
) {
    val completedSurahs = listOf("An-Nas", "Al-Falaq", "Al-Ikhlas", "Al-Masad", "An-Nasr", "Al-Kafirun")
    val progressiveSurahs = listOf("Al-Kautsar", "Al-Ma'un", "Quraysh", "Al-Fil")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Peta Hafalan Juz 30",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Status tuntas setoran ayat/surah di dalam Juz 30.",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text(
                    text = "RINGKASAN JUZ 30",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("37", fontSize = 24.sp, fontWeight = FontWeight.Black)
                        Text("Total Surah", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("6", fontSize = 24.sp, fontWeight = FontWeight.Black, color = NeoPrimary)
                        Text("Selesai Hafal", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("4", fontSize = 24.sp, fontWeight = FontWeight.Black, color = NeoAccent)
                        Text("Dalam Progres", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                }
            }
        }

        // Color coding legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                    .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("🟢 LULUS (HAFIZ)", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(NeoAccent, shape = RoundedCornerShape(4.dp))
                    .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("🟡 DALAM PROGRES", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White, shape = RoundedCornerShape(4.dp))
                    .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("⚪ BELUM SETOR", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Gray)
            }
        }

        Text(
            text = "Daftar Mushaf Surah",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Surah progress items
        for (surah in MutqinStaticData.surahList) {
            val isCompleted = completedSurahs.contains(surah.nama)
            val isProgress = progressiveSurahs.contains(surah.nama)

            val bg = if (isCompleted) NeoSecondaryBg else if (isProgress) NeoAccent else Color.White

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(bg, shape = RoundedCornerShape(6.dp))
                    .border(2.dp, Color.Black, shape = RoundedCornerShape(6.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = surah.nama,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Black
                        )
                        Text(
                            text = "${surah.jumlahAyat} Ayat",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isCompleted) NeoPrimary else Color.Transparent,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .border(
                                1.dp,
                                color = if (isCompleted) Color.Transparent else Color.Black,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isCompleted) "HAFIZ 100%" else if (isProgress) "PROGRES" else "BELUM",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isCompleted) Color.White else Color.Black
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}


// ==========================================
// [USTADZ] SCREEN 1: HOME (SETORAN QUEUE)
// ==========================================

@Composable
fun UstadzHomeScreen(
    ustadz: Ustadz,
    viewModel: MutqinViewModel,
    onEvaluateSetoran: (String) -> Unit,
    onOpenSantriProfile: (String) -> Unit
) {
    val queueSetoran = viewModel.setoranList.filter { it.status == "Menunggu Penilaian" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            NeoCard(backgroundColor = NeoSecondaryBg) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(NeoAccent, shape = CircleShape)
                            .border(2.dp, Color.Black, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("👳", fontSize = 28.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Assalamu'alaykum,",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            ustadz.nama,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        val halNama = viewModel.halaqahList.find { it.id == ustadz.halaqahId }?.nama ?: "A"
                        Text(
                            "Pembimbing: $halNama",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }

        // Queue Header Title
        item {
            Column {
                Text(
                    "📥 ANTREAN SETORAN BARU",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Text(
                    "Segera dengarkan dan koreksi setoran hafalan berikut.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        if (queueSetoran.isEmpty()) {
            item {
                NeoCard(backgroundColor = Color.White) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎉", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Antrean Kosong!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "Semua setoran online santri sudah Anda nilai.",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(queueSetoran) { setoran ->
                val applicant = viewModel.santriList.find { it.id == setoran.santriId }
                val applicantName = applicant?.nama ?: "Santri"

                NeoCard(backgroundColor = Color.White) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(NeoAccent, shape = CircleShape)
                                        .border(1.dp, Color.Black, shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🧑", fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = applicantName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            NeoBadge(text = setoran.jenis)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Surah ${setoran.surahName}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Rentang: Ayat ${setoran.ayatDari} s/d ${setoran.ayatSampai}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeoPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            NeoButton(
                                onClick = { onEvaluateSetoran(setoran.id) },
                                backgroundColor = NeoPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "NILAI REKAMAN 🎧",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        // Member list (Daftar Santri)
        item {
            Column {
                Text(
                    "👥 PROGRES SANTRI HALAQAH",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Text(
                    "Klik santri untuk melihat rekap detail atau mengubah target.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        val mySantri = viewModel.santriList.filter { it.ustadzId == ustadz.id }
        if (mySantri.isEmpty()) {
            item {
                Text("Tidak ada santri di bimbingan ini.", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
        } else {
            items(mySantri) { s ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(6.dp))
                        .border(2.dp, Color.Black, shape = RoundedCornerShape(6.dp))
                        .clickable { onOpenSantriProfile(s.id) }
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(NeoAccent, shape = CircleShape)
                                    .border(1.dp, Color.Black, shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🧑", fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    s.nama,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "Hafal: ${s.totalAyatHafal} Ayat",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeoPrimary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Box(
                                modifier = Modifier
                                    .background(NeoSecondaryBg, shape = RoundedCornerShape(2.dp))
                                    .border(1.dp, Color.Black, shape = RoundedCornerShape(2.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${s.targetPercent}% target",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Streak: 🔥 ${s.strikeDays} H",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (s.strikeDays > 0) NeoPrimary else Color.Gray
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}


// ==========================================
// [USTADZ] SCREEN 2: EVALUATION DETAIL SCREEN (F-18, F-19, F-20, F-21)
// ==========================================

@Composable
fun UstadzPenilaianScreen(
    setoran: Setoran,
    viewModel: MutqinViewModel,
    onEvaluationSaved: () -> Unit,
    onCancel: () -> Unit
) {
    val santri = viewModel.santriList.find { it.id == setoran.santriId }
    val santriName = santri?.nama ?: "Santri"

    // Form states
    var scoreInput by remember { mutableStateOf("80") }
    var notesInput by remember { mutableStateOf("") }
    var evaluationStatus by remember { mutableStateOf("Lulus") } // Lulus or Mengulang

    // Individual verse mistakes
    val koreksiList = remember { mutableStateListOf<KoreksiAyat>() }
    var mistakeAyat by remember { mutableStateOf("") }
    var mistakeAspect by remember { mutableStateOf("Kelancaran") } // Kelancaran, Tajwid, Makharijul Huruf
    var mistakeComment by remember { mutableStateOf("") }

    // Audio Playback states
    var isPlaying by remember { mutableStateOf(false) }
    var playPercent by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            playPercent = 0.0f
            while (isPlaying && playPercent < 1f) {
                delay(300)
                playPercent += 0.05f
            }
            if (playPercent >= 1f) {
                isPlaying = false
                playPercent = 0f
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Back Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White, shape = RoundedCornerShape(4.dp))
                    .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    .clickable { onCancel() },
                contentAlignment = Alignment.Center
            ) {
                Text("⬅", fontWeight = FontWeight.Bold, color = Color.Black)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "Penilaian Setoran Santri",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Details Overview
        NeoCard(backgroundColor = NeoSecondaryBg, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text("SANTRI: $santriName", fontSize = 14.sp, fontWeight = FontWeight.Black)
                Text(
                    "${setoran.jenis}: Surah ${setoran.surahName} (Ayat ${setoran.ayatDari} s/d ${setoran.ayatSampai})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeoPrimary
                )
                Text("Tanggal Setor: ${setoran.tanggal}", fontSize = 11.sp, color = Color.DarkGray)
            }
        }

        // Audio Player (F-18)
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "🔊 PEMUTAR REKAMAN SUARA",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Progress Bar of playback
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(Color.LightGray, shape = RoundedCornerShape(4.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(playPercent)
                            .background(NeoAccent, shape = RoundedCornerShape(4.dp))
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                NeoButton(
                    onClick = { isPlaying = !isPlaying },
                    backgroundColor = if (isPlaying) NeoAccent else NeoPrimary,
                    modifier = Modifier.width(160.dp)
                ) {
                    Text(
                        if (isPlaying) "⏸️ PAUSE" else "▶️ LAY REKAMAN",
                        color = if (isPlaying) Color.Black else Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Display Quran Verse reference below audio
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text(
                    "📖 TEKS REFERENSI AL-QUR'AN (F-18)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val starting = setoran.ayatDari
                val ending = setoran.ayatSampai
                for (a in starting..ending.coerceAtMost(starting + 4)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(NeoSecondaryBg)
                            .border(1.dp, Color.Black)
                            .padding(8.dp)
                    ) {
                        Text("Ayat $a", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text(
                            text = MutqinStaticData.getAyatPlaceholder(setoran.surahName, a),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Mark Mistakes per verse (F-19)
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text(
                    "📍 TANDAI KESALAHAN PER AYAT (F-19)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ayat No", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(
                            value = mistakeAyat,
                            onValueChange = { mistakeAyat = it },
                            placeholder = "No Ayat"
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(2f)) {
                        Text("Aspek", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        // Simple toggle for aspects
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                .background(Color.White),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("Tajwid", "Kelancaran", "Makhraj").forEach { asp ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(if (mistakeAspect.startsWith(asp)) NeoAccent else Color.White)
                                        .clickable {
                                            mistakeAspect = when (asp) {
                                                "Tajwid" -> "Tajwid"
                                                "Kelancaran" -> "Kelancaran"
                                                else -> "Makharijul Huruf"
                                            }
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(asp, fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Keterangan Koreksi", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                NeoTextField(
                    value = mistakeComment,
                    onValueChange = { mistakeComment = it },
                    placeholder = "Misal: Ghunnah kurang samar, dengung dilebihkan"
                )

                Spacer(modifier = Modifier.height(10.dp))

                NeoButton(
                    onClick = {
                        val ayatNum = mistakeAyat.toIntOrNull()
                        if (ayatNum != null && mistakeComment.isNotEmpty()) {
                            koreksiList.add(
                                KoreksiAyat(
                                    ayat = ayatNum,
                                    aspek = mistakeAspect,
                                    keterangan = mistakeComment
                                )
                            )
                            mistakeAyat = ""
                            mistakeComment = ""
                        }
                    },
                    backgroundColor = NeoAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ TAMBAH KESALAHAN AYAT", fontWeight = FontWeight.Black, fontSize = 12.sp)
                }

                if (koreksiList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Daftar Koreksi Ditambahkan:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        koreksiList.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NeoSecondaryBg, shape = RoundedCornerShape(4.dp))
                                    .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ayat ${item.ayat} [${item.aspek}]", fontSize = 10.sp, fontWeight = FontWeight.Black, color = NeoPrimary)
                                    Text(item.keterangan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color.White, shape = CircleShape)
                                        .border(1.dp, Color.Black, shape = CircleShape)
                                        .clickable { koreksiList.removeAt(index) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("❌", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overall Valuation Score & Judgment Status (F-21)
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 16.dp)) {
            Column {
                Text(
                    "✏️ PENILAIAN UMUM & STATUS (F-21)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = NeoPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Skor Nilai (0-100)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(
                            value = scoreInput,
                            onValueChange = { scoreInput = it },
                            placeholder = "80"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keputusan Akhir", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                .background(Color.White),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (evaluationStatus == "Lulus") Color(0xFF66BB6A) else Color.White)
                                    .clickable { evaluationStatus = "Lulus" }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("LULUS", fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (evaluationStatus == "Lulus") Color.White else Color.Black)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (evaluationStatus == "Mengulang") NeoAccent else Color.White)
                                    .clickable { evaluationStatus = "Mengulang" }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("RE-SETOR", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Catatan Koreksi Tambahan / Nasehat", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                NeoTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    placeholder = "Tulis nasehat kelancaran atau tajwid umum...",
                    singleLine = false
                )
            }
        }

        // Submissions Save controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeoButton(
                onClick = { onCancel() },
                backgroundColor = Color.White,
                modifier = Modifier.weight(1f)
            ) {
                Text("BATAL", fontWeight = FontWeight.Black)
            }

            NeoButton(
                onClick = {
                    val evaluatedScore = scoreInput.toIntOrNull() ?: 80
                    viewModel.reviewSetoran(
                        setoranId = setoran.id,
                        status = evaluationStatus,
                        nilai = evaluatedScore,
                        catatan = notesInput,
                        koreksiMap = koreksiList.toList()
                    )
                    onEvaluationSaved()
                },
                backgroundColor = NeoPrimary,
                modifier = Modifier.weight(1.8f)
            ) {
                Text("SIMPAN NILAI  ✔️", color = Color.White, fontWeight = FontWeight.Black)
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}


// ==========================================
// [USTADZ] SCREEN 3: TATAP MUKA (F-22)
// ==========================================

@Composable
fun UstadzTatapMukaScreen(
    ustadz: Ustadz,
    viewModel: MutqinViewModel,
    onFinished: () -> Unit
) {
    var selectedSantri by remember { mutableStateOf(viewModel.santriList[0]) }
    var expandSantriDropdown by remember { mutableStateOf(false) }

    var selectedSurah by remember { mutableStateOf(MutqinStaticData.surahList[0]) }
    var expandSurahDropdown by remember { mutableStateOf(false) }

    var ayatDari by remember { mutableStateOf("1") }
    var ayatSampai by remember { mutableStateOf("5") }

    var score by remember { mutableStateOf("90") }
    var note by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Lulus") } // Lulus or Mengulang

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Setoran Tatap Muka Langsung",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Menilai hafalan santri yang menyetor secara luring (offline) secara langsung tanpa rekaman audio (F-22).",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Select Santri
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 10.dp)) {
            Column {
                Text("1. PILIH SANTRI", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(4.dp))
                        .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        .clickable { expandSantriDropdown = !expandSantriDropdown }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(selectedSantri.nama, fontWeight = FontWeight.Bold)
                    Text(if (expandSantriDropdown) "▲" else "▼")
                }

                if (expandSantriDropdown) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color.White)
                            .border(1.dp, Color.Black)
                    ) {
                        LazyColumn {
                            items(viewModel.santriList) { s ->
                                Text(
                                    s.nama,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSantri = s
                                            expandSantriDropdown = false
                                        }
                                        .padding(8.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Divider()
                            }
                        }
                    }
                }
            }
        }

        // Select Surah & Verses
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 10.dp)) {
            Column {
                Text("2. MUSHAF JALUR (SURAH & AYAT)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoPrimary)
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, shape = RoundedCornerShape(4.dp))
                        .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        .clickable { expandSurahDropdown = !expandSurahDropdown }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(selectedSurah.nama, fontWeight = FontWeight.Bold)
                    Text(if (expandSurahDropdown) "▲" else "▼")
                }

                if (expandSurahDropdown) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color.White)
                            .border(1.dp, Color.Black)
                    ) {
                        LazyColumn {
                            items(MutqinStaticData.surahList) { sur ->
                                Text(
                                    sur.nama,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSurah = sur
                                            expandSurahDropdown = false
                                        }
                                        .padding(8.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Divider()
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ayat Dari", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(value = ayatDari, onValueChange = { ayatDari = it }, placeholder = "1")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ayat Sampai", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(value = ayatSampai, onValueChange = { ayatSampai = it }, placeholder = "5")
                    }
                }
            }
        }

        // Valuation
        NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(bottom = 12.dp)) {
            Column {
                Text("3. CATATAN & HASIL PENILAIAN TATAP MUKA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeoPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Skor (0-100)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        NeoTextField(value = score, onValueChange = { score = it }, placeholder = "90")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hasil Setor", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .border(2.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (status == "Lulus") Color(0xFF66BB6A) else Color.White)
                                    .clickable { status = "Lulus" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Lunus", fontWeight = FontWeight.Black, color = if (status == "Lulus") Color.White else Color.Black, fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (status == "Mengulang") NeoAccent else Color.White)
                                    .clickable { status = "Mengulang" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Ulang", fontWeight = FontWeight.Black, color = Color.Black, fontSize = 10.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Catatan Koreksi", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                NeoTextField(value = note, onValueChange = { note = it }, placeholder = "Tulis koreksi atau pujian..")
            }
        }

        NeoButton(
            onClick = {
                val scVal = score.toIntOrNull() ?: 90
                val dari = ayatDari.toIntOrNull() ?: 1
                val sampai = ayatSampai.toIntOrNull() ?: 5
                
                // 1. Submit setoran
                viewModel.submitSetoran(
                    santriId = selectedSantri.id,
                    jenis = "Tatap Muka",
                    surah = selectedSurah.nama,
                    ayatDari = dari,
                    ayatSampai = sampai,
                    isTatapMuka = true
                )
                
                // 2. auto approve it from queue
                val newlyCreatedSetoran = viewModel.setoranList.first { it.santriId == selectedSantri.id && it.isTatapMuka }
                viewModel.reviewSetoran(
                    setoranId = newlyCreatedSetoran.id,
                    status = status,
                    nilai = scVal,
                    catatan = note,
                    koreksiMap = emptyList()
                )

                onFinished()
            },
            backgroundColor = NeoPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("SIMPAN SETORAN TATAP MUKA  🤝", color = Color.White, fontWeight = FontWeight.Black)
        }
    }
}


// ==========================================
// [USTADZ] SCREEN 4: DETAILED PROFILE VIEW (F-28)
// ==========================================

@Composable
fun UstadzProfilSantriOverviewScreen(
    ustadz: Ustadz,
    viewModel: MutqinViewModel,
    onManageTarget: (String) -> Unit
) {
    val bimbinganSantri = viewModel.santriList.filter { it.ustadzId == ustadz.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Kelola Santri Halaqah",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.Black
        )
        Text(
            text = "Daftar rekam monitoring dan peta kemajuan hafalan santri Anda.",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        for (s in bimbinganSantri) {
            NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(vertical = 6.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.nama, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        IconButton(onClick = { onManageTarget(s.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Target",
                                tint = NeoPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Target: ${s.targetDesc}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("Tenggat: ${s.targetDateline}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Hafal:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                            Text("${s.totalAyatHafal} Ayat", fontSize = 14.sp, fontWeight = FontWeight.Black, color = NeoPrimary)
                        }

                        // Circular or straight indicators
                        Box(
                            modifier = Modifier
                                .background(NeoAccent, shape = RoundedCornerShape(4.dp))
                                .border(1.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("PROGRES: ${s.targetPercent}%", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.Black)
                        }
                    }

                    Divider(color = Color.LightGray, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))

                    Text("Riwayat Setoran Terbaru:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    val sSetor = viewModel.setoranList.filter { it.santriId == s.id }.take(2)
                    if (sSetor.isEmpty()) {
                        Text("Belum ada setoran.", fontSize = 10.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                    } else {
                        sSetor.forEach { st ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${st.jenis} - Surah ${st.surahName}", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                NeoBadge(text = st.status)
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// [USTADZ] CHANGE TARGET DIALOG/SCREEN (F-25)
// ==========================================

@Composable
fun UstadzEditProfileSantriScreen(
    santri: Santri,
    viewModel: MutqinViewModel,
    onBack: () -> Unit
) {
    var targetDescInput by remember { mutableStateOf(santri.targetDesc) }
    var targetDatelineInput by remember { mutableStateOf(santri.targetDateline) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White, shape = RoundedCornerShape(4.dp))
                    .border(1.5.dp, Color.Black, shape = RoundedCornerShape(4.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Text("⬅", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text("Ubah Target Hafalan Santri", fontSize = 18.sp, fontWeight = FontWeight.Black)
        }

        Spacer(modifier = Modifier.height(20.dp))

        NeoCard(backgroundColor = NeoSecondaryBg) {
            Column {
                Text("SANTRI: ${santri.nama}", fontSize = 14.sp, fontWeight = FontWeight.Black)
                Text("Hafalan Selesai: ${santri.totalAyatHafal} Ayat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Formulasi Target Baru (F-25)", fontSize = 13.sp, fontWeight = FontWeight.Black)
        Spacer(modifier = Modifier.height(8.dp))

        Text("Deskripsi Rentang Juz/Surah Target", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        NeoTextField(
            value = targetDescInput,
            onValueChange = { targetDescInput = it },
            placeholder = "Misal: Target Juz 29 s/d 28"
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text("Tenggat Pencapaian Target", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        NeoTextField(
            value = targetDatelineInput,
            onValueChange = { targetDatelineInput = it },
            placeholder = "30 Juni 2026"
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeoButton(
            onClick = {
                viewModel.updateSantriTarget(santri.id, targetDescInput, targetDatelineInput)
                onBack()
            },
            backgroundColor = NeoPrimary,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("PERBARUI TARGET SANTRI  🎯", color = Color.White, fontWeight = FontWeight.Black)
        }
    }
}


// ==========================================
// [ADMIN] MANAGEMENT CORE (F-30, F-31)
// ==========================================

@Composable
fun AdminManageUsersScreen(viewModel: MutqinViewModel) {
    var step by remember { mutableStateOf("list") } // list, add_santri, add_ustadz

    // add santri form
    var sNama by remember { mutableStateOf("") }
    var sTarget by remember { mutableStateOf("Target Juz 30") }
    var sTenggat by remember { mutableStateOf("30 Juni 2026") }

    // add ustadz form
    var uNama by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kelola User & Halaqah",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color.Black
            )
            if (step != "list") {
                Text(
                    "Back",
                    fontWeight = FontWeight.Bold,
                    color = NeoPrimary,
                    modifier = Modifier.clickable { step = "list" }
                )
            }
        }
        Text(
            text = "Daftar kendali tata usaha halaqah pesantren tarbiyah (F-30).",
            fontSize = 11.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (step == "list") {
            // Main Listing and action shortcuts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoButton(
                    onClick = { step = "add_santri" },
                    backgroundColor = NeoAccent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Santri Baru", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }

                NeoButton(
                    onClick = { step = "add_ustadz" },
                    backgroundColor = NeoSecondaryBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+ Ustadz Baru", fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }

            // Halaqah Map Overview (F-31)
            Text("Peta Halaqah (F-31)", fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(6.dp))

            viewModel.halaqahList.forEach { hal ->
                NeoCard(backgroundColor = Color.White, modifier = Modifier.padding(vertical = 4.dp)) {
                    Column {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(hal.nama, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            NeoBadge(text = hal.id.uppercase(), backgroundColor = NeoSecondaryBg)
                        }

                        // Instructors inside this halaqah
                        val uInternal = viewModel.ustadzList.filter { it.halaqahId == hal.id }
                        Text("Ustadz Pembimbing:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeoPrimary, modifier = Modifier.padding(top = 8.dp))
                        if (uInternal.isEmpty()) {
                            Text("- Belum ada ustadz -", fontSize = 11.sp)
                        } else {
                            uInternal.forEach { u ->
                                Text("• ${u.nama}", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        // Santri list inside
                        val sInternal = viewModel.santriList.filter { it.halaqahId == hal.id }
                        Text("Daftar Santri (${sInternal.size}):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
                        if (sInternal.isEmpty()) {
                            Text("- Belum ada santri terpetakan -", fontSize = 11.sp)
                        } else {
                            Column {
                                sInternal.forEach { s ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${s.nama} (${s.targetDesc})", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        Text(
                                            "[Hapus]",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = Color.Red,
                                            modifier = Modifier.clickable { viewModel.deleteSantri(s.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (step == "add_santri") {
            // Add Santri module
            Text("Tambah Santri Baru Pesantren", fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Text("Nama Lengkap Santri", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NeoTextField(value = sNama, onValueChange = { sNama = it }, placeholder = "contoh: Faiz Al-Ghazi")

            Spacer(modifier = Modifier.height(10.dp))

            Text("Target Awal", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NeoTextField(value = sTarget, onValueChange = { sTarget = it }, placeholder = "contoh: Target Juz 30")

            Spacer(modifier = Modifier.height(10.dp))

            Text("Rentang Tenggat Target", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NeoTextField(value = sTenggat, onValueChange = { sTenggat = it }, placeholder = "contoh: 30 Juni 2026")

            Spacer(modifier = Modifier.height(20.dp))

            NeoButton(
                onClick = {
                    if (sNama.isNotEmpty()) {
                        viewModel.addSantri(
                            nama = sNama,
                            halaqahId = "h1",
                            ustadzId = "u1",
                            targetDesc = sTarget,
                            targetDateline = sTenggat
                        )
                        sNama = ""
                        step = "list"
                    }
                },
                backgroundColor = NeoPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("DAFTARKAN SANTRI BARU", color = Color.White, fontWeight = FontWeight.Black)
            }
        } else if (step == "add_ustadz") {
            // Add Ustadz module
            Text("Daftarkan Ustadz Baru Pesantren", fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(12.dp))

            Text("Nama Lengkap Ustadz", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            NeoTextField(value = uNama, onValueChange = { uNama = it }, placeholder = "contoh: Ustadz Abu Dzarr")

            Spacer(modifier = Modifier.height(20.dp))

            NeoButton(
                onClick = {
                    if (uNama.isNotEmpty()) {
                        viewModel.addUstadz(
                            nama = uNama,
                            halaqahId = "h1"
                        )
                        uNama = ""
                        step = "list"
                    }
                },
                backgroundColor = NeoPrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("DAFTARKAN USTADZ BARU", color = Color.White, fontWeight = FontWeight.Black)
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}


// ==========================================
// SUB-HELPERS: ROW SETORAN ITEM
// ==========================================

@Composable
fun SetoranRowItem(setoran: Setoran) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, shape = RoundedCornerShape(6.dp))
            .border(1.5.dp, Color.Black, shape = RoundedCornerShape(6.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${setoran.jenis}: Surah ${setoran.surahName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Black
                )
                Text(
                    text = "Ayat ${setoran.ayatDari}-${setoran.ayatSampai}  •  Tgl: ${setoran.tanggal}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
            }

            val badgeBg = when (setoran.status) {
                "Lulus" -> Color(0xFF66BB6A)
                "Mengulang" -> NeoAccent
                else -> Color.LightGray
            }
            NeoBadge(text = setoran.status, backgroundColor = badgeBg)
        }
    }
}
