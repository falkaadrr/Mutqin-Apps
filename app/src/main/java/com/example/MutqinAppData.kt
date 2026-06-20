package com.example

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

// ==========================================
// DATA MODELS
// ==========================================

data class Halaqah(
    val id: String,
    val nama: String
)

data class Ustadz(
    val id: String,
    val nama: String,
    val halaqahId: String
)

data class Santri(
    val id: String,
    val nama: String,
    val halaqahId: String,
    val ustadzId: String,
    val targetDesc: String,
    val targetDateline: String,
    var targetPercent: Int = 0,
    var totalAyatHafal: Int = 0,
    var strikeDays: Int = 0
)

data class KoreksiAyat(
    val ayat: Int,
    val aspek: String, // "Kelancaran", "Tajwid", "Makharijul Huruf"
    val keterangan: String
)

data class Setoran(
    val id: String,
    val santriId: String,
    val jenis: String, // "Ziyadah" atau "Muroja'ah"
    val surahName: String,
    val ayatDari: Int,
    val ayatSampai: Int,
    val isTatapMuka: Boolean = false,
    val audioDurationSeconds: Int = 0,
    val status: String, // "Menunggu Penilaian", "Lulus", "Mengulang"
    var nilai: Int? = null,
    var catatan: String? = null,
    var koreksi: List<KoreksiAyat> = emptyList(),
    val tanggal: String
)

data class Surah(
    val nama: String,
    val jumlahAyat: Int
)

// ==========================================
// DATA UTILS / MASTER DATA
// ==========================================

object MutqinStaticData {
    val surahList = listOf(
        Surah("An-Naba'", 40),
        Surah("An-Nazi'at", 46),
        Surah("'Abasa", 42),
        Surah("At-Takwir", 29),
        Surah("Al-Infitar", 19),
        Surah("Al-Mutaffifin", 36),
        Surah("Al-Inshiqaq", 25),
        Surah("Al-Buruj", 22),
        Surah("At-Tariq", 17),
        Surah("Al-A'la", 19),
        Surah("Al-Ghashiyah", 26),
        Surah("Al-Fajr", 30),
        Surah("Al-Balad", 20),
        Surah("Ash-Shams", 15),
        Surah("Al-Layl", 21),
        Surah("Ad-Duha", 11),
        Surah("Ash-Sharh", 8),
        Surah("At-Tin", 8),
        Surah("Al-'Alaq", 19),
        Surah("Al-Qadr", 5),
        Surah("Al-Bayyinah", 8),
        Surah("Az-Zalzalah", 8),
        Surah("Al-'Adiyat", 11),
        Surah("Al-Qari'ah", 11),
        Surah("At-Takathur", 8),
        Surah("Al-'Asr", 3),
        Surah("Al-Humazah", 9),
        Surah("Al-Fil", 5),
        Surah("Quraysh", 4),
        Surah("Al-Ma'un", 7),
        Surah("Al-Kautsar", 3),
        Surah("Al-Kafirun", 6),
        Surah("An-Nasr", 3),
        Surah("Al-Masad", 5),
        Surah("Al-Ikhlas", 4),
        Surah("Al-Falaq", 5),
        Surah("An-Nas", 6)
    )

    // Teks ayat placeholder Bahasa Arab + transliterasi (untuk visualisasi rujukan/koreksi)
    fun getAyatPlaceholder(surahName: String, ayatNum: Int): String {
        return when (surahName) {
            "An-Naba'" -> {
                if (ayatNum == 1) "عَمَّ يَتَسَاءَلُونَ (Amma yatasaa'alun)"
                else if (ayatNum == 2) "عَنِ النَّبَإِ الْعَظِيمِ (Anin naba'il 'azhim)"
                else if (ayatNum == 3) "الَّذِي هُمْ فِيهِ مُخْتَلِفُونَ (Alladzi hum fiihi mukhtalifuun)"
                else "آيَاتٍ كَرِيمَةٍ مِنَ سُورَةِ النَّبَأِ (Ayat $ayatNum surah An-Naba')"
            }
            "An-Nas" -> {
                if (ayatNum == 1) "قُلْ أَعُوذُ بِرَبِّ النَّاسِ (Qul a'udzu birabbin-naas)"
                else if (ayatNum == 2) "مَلِكِ النَّاسِ (Malikin-naas)"
                else if (ayatNum == 3) "إِلَهِ النَّاسِ (Ilahin-naas)"
                else "مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ (Minsyarril waswasil khannaas)"
            }
            "Al-Ikhlas" -> {
                if (ayatNum == 1) "قُلْ هُوَ اللَّهُ أَحَدٌ (Qul huwallahu ahad)"
                else if (ayatNum == 2) "اللَّهُ الصَّمَدُ (Allahus shamad)"
                else if (ayatNum == 3) "لَمْ يَلِدْ وَلَمْ يُولَدْ (Lam yalid walam yuulad)"
                else "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ (Walam yakul lahu kufuwan ahad)"
            }
            else -> "مُصْحَفٌ شَرِيفٌ - آيَةٌ $ayatNum (Mushaf Al-Qur'an - Ayat $ayatNum)"
        }
    }
}

// ==========================================
// GLOBAL STATE REPOSITORY (SINGLETON & VIEWMODEL)
// ==========================================

class MutqinViewModel : ViewModel() {

    // Roles: "Santri", "Ustadz", "Admin"
    private val _currentRole = MutableStateFlow("Santri")
    val currentRole: StateFlow<String> = _currentRole.asStateFlow()

    // Selected Users inside roles
    private val _selectedSantriId = MutableStateFlow("s1") // Faiz default
    val selectedSantriId: StateFlow<String> = _selectedSantriId.asStateFlow()

    private val _selectedUstadzId = MutableStateFlow("u1") // Ustadz Hasan default
    val selectedUstadzId: StateFlow<String> = _selectedUstadzId.asStateFlow()

    // Dynamic Lists in-memory
    val halaqahList = mutableStateListOf(
        Halaqah("h1", "Halaqah Abu Bakar Ash-Shiddiq"),
        Halaqah("h2", "Halaqah Umar bin Khattab")
    )

    val ustadzList = mutableStateListOf(
        Ustadz("u1", "Ustadz Hasan Al-Banna", "h1"),
        Ustadz("u2", "Ustadz Ahmad Ghazali", "h1")
    )

    val santriList = mutableStateListOf(
        Santri("s1", "Faiz Ar-Raihan", "h1", "u1", "Target 5 Juz (Juz 30 s/d 26)", "30 Juni 2026", targetPercent = 65, totalAyatHafal = 422, strikeDays = 4),
        Santri("s2", "Ali bin Abi Thalib", "h1", "u1", "Target Juz 30 Lancar", "15 Juli 2026", targetPercent = 40, totalAyatHafal = 180, strikeDays = 0),
        Santri("s3", "Zubair Al-Awwam", "h1", "u2", "Target Surah An-Naba s/d At-Takwir", "25 Juni 2026", targetPercent = 85, totalAyatHafal = 220, strikeDays = 8)
    )

    val setoranList = mutableStateListOf(
        Setoran("st1", "s1", "Ziyadah", "An-Naba'", 1, 20, false, 45, "Lulus", 92, "Masyallah, bacaan sangat lancar dan fasih. Pertahankan terus nak Faiz!", listOf(
            KoreksiAyat(5, "Tajwid", "Perhatikan mad jaiz munfasil, dipanjangkan 4-5 harakat."),
            KoreksiAyat(12, "Makharijul Huruf", "Huruf Ha' dhommah (هُ) harus lebih jelas.")
        ), "18 Juni 2026"),
        Setoran("st2", "s1", "Muroja'ah", "An-Nazi'at", 1, 15, false, 32, "Mengulang", 65, "Ada beberapa ayat tertukar di ayat 6-9. Sering-sering muroja'ah di rumah ya Faiz.", listOf(
            KoreksiAyat(7, "Kelancaran", "Sering terhenti lama dan tertukar ayatnya."),
            KoreksiAyat(8, "Tajwid", "Ghunnah pada nun sukun/tasydid kurang ditekan.")
        ), "19 Juni 2026"),
        Setoran("st3", "s1", "Ziyadah", "'Abasa", 1, 15, false, 50, "Menunggu Penilaian", null, null, emptyList(), "20 Juni 2026"),
        Setoran("st4", "s2", "Ziyadah", "At-Takwir", 1, 10, false, 28, "Menunggu Penilaian", null, null, emptyList(), "20 Juni 2026"),
        Setoran("st5", "s3", "Muroja'ah", "An-Naba'", 21, 40, false, 55, "Lulus", 95, "Alhamdulillah sangat baik dan sudah munjid semuanya.", emptyList(), "17 Juni 2026")
    )

    // Interactive Notification List to simulate real-time notification
    val notifications = mutableStateListOf(
        "Sistem: Selamat datang di MUTQIN! Mulai setoran hafalanmu untuk mengumpulkan streak.",
        "Ustadz Hasan: Faiz, setoran Juz 30 An-Naba' kamu dinilai LULUS!"
    )

    fun changeRole(role: String) {
        _currentRole.value = role
    }

    fun selectSantri(id: String) {
        _selectedSantriId.value = id
    }

    fun selectUstadz(id: String) {
        _selectedUstadzId.value = id
    }

    fun addNotification(text: String) {
        notifications.add(0, text)
    }

    // Santri submits a setoran
    fun submitSetoran(
        santriId: String,
        jenis: String,
        surah: String,
        ayatDari: Int,
        ayatSampai: Int,
        isTatapMuka: Boolean = false,
        durationSeconds: Int = 0
    ) {
        val newId = "st_${UUID.randomUUID().toString().take(6)}"
        val todayStr = "20 Juni 2026"
        val setoran = Setoran(
            id = newId,
            santriId = santriId,
            jenis = jenis,
            surahName = surah,
            ayatDari = ayatDari,
            ayatSampai = ayatSampai,
            isTatapMuka = isTatapMuka,
            audioDurationSeconds = durationSeconds,
            status = "Menunggu Penilaian",
            nilai = null,
            catatan = null,
            koreksi = emptyList(),
            tanggal = todayStr
        )
        setoranList.add(0, setoran)

        val santriNama = santriList.find { it.id == santriId }?.nama ?: "Santri"
        addNotification("Setoran Baru: $santriNama menyetor $jenis surah $surah ayat $ayatDari-$ayatSampai")
    }

    // Ustadz evaluates a setoran
    fun reviewSetoran(
        setoranId: String,
        status: String, // "Lulus" atau "Mengulang"
        nilai: Int,
        catatan: String,
        koreksiMap: List<KoreksiAyat>
    ) {
        val index = setoranList.indexOfFirst { it.id == setoranId }
        if (index != -1) {
            val oldSetoran = setoranList[index]
            val updated = oldSetoran.copy(
                status = status,
                nilai = nilai,
                catatan = catatan,
                koreksi = koreksiMap
            )
            setoranList[index] = updated

            // Update Santri statistics if "Lulus"
            val sId = oldSetoran.santriId
            val santriIdx = santriList.indexOfFirst { it.id == sId }
            if (santriIdx != -1) {
                val s = santriList[santriIdx]
                if (status == "Lulus") {
                    val ayatAdd = (oldSetoran.ayatSampai - oldSetoran.ayatDari + 1)
                    s.totalAyatHafal += ayatAdd
                    s.strikeDays += 1
                    s.targetPercent = (s.targetPercent + 3).coerceAtMost(100)
                } else {
                    s.strikeDays = 0 // Break streak on non-passing
                }
                santriList[santriIdx] = s
            }

            // Notification
            val sNama = santriList.find { it.id == sId }?.nama ?: "Santri"
            addNotification("Penilaian rilis: Setoran $sNama (${oldSetoran.surahName}) dinilai $status dengan predikat $nilai")
        }
    }

    // Admin/Ustadz manages Santri Target
    fun updateSantriTarget(santriId: String, targetDesc: String, targetDateline: String) {
        val idx = santriList.indexOfFirst { it.id == santriId }
        if (idx != -1) {
            val s = santriList[idx]
            santriList[idx] = s.copy(targetDesc = targetDesc, targetDateline = targetDateline)
            addNotification("Admin: Target hafalan ${s.nama} diubah menjadi '$targetDesc' tenggat $targetDateline")
        }
    }

    // Admin manages Users (Add Santri/Ustadz)
    fun addSantri(nama: String, halaqahId: String, ustadzId: String, targetDesc: String, targetDateline: String) {
        val nextId = "s${santriList.size + 1}"
        val s = Santri(nextId, nama, halaqahId, ustadzId, targetDesc, targetDateline, targetPercent = 0, totalAyatHafal = 0, strikeDays = 0)
        santriList.add(s)
        addNotification("Admin: Santri baru '$nama' berhasil didaftarkan.")
    }

    fun addUstadz(nama: String, halaqahId: String) {
        val nextId = "u${ustadzList.size + 1}"
        val u = Ustadz(nextId, nama, halaqahId)
        ustadzList.add(u)
        addNotification("Admin: Ustadz baru '$nama' berhasil didaftarkan.")
    }

    fun deleteSantri(id: String) {
        santriList.removeAll { it.id == id }
    }
}
