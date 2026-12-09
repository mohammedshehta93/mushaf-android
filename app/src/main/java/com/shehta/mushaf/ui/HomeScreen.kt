package com.shehta.mushaf.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Topic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shehta.mushaf.data.Hijri
import com.shehta.mushaf.data.MuslimData
import com.shehta.mushaf.data.MuslimPrefs
import com.shehta.mushaf.data.PrayerCalc
import com.shehta.mushaf.data.ar
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The Muslim's daily hub: next prayer, today's azkar, hadith of the day and every tool. */
@Composable
fun HomeScreen(mp: MuslimPrefs, c: MushafColors, lastPage: Int, onBack: (() -> Unit)?, onPick: (String) -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    var hadithOffset by remember { mutableIntStateOf(0) }
    val hijri = Hijri.of(Date(now), mp.hijriAdjust)
    val times = mp.times(Date(now))
    val next = mp.next(now)
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val hourNow = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0

    ScreenScaffold("تِبيان", c, onBack, subtitle = "$hijri · ${SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).format(Date(now))}") {
        LazyColumn(state = keptListState("home"), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // ---- the Mushaf first: continue reading where the reader stopped
            item {
                Card2(c, Modifier.clickable { onPick("mushaf") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).background(c.gharib, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = c.paper)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text("المصحف", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("تابع القراءة: سورة ${com.shehta.mushaf.data.Quran.surahOfPage(lastPage).name} · صفحة ${lastPage.ar()}",
                                fontSize = 14.sp, color = c.muted)
                        }
                        Text("اقرأ ›", color = c.gharib, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            // ---- prayer card
            item {
                Card2(c, Modifier.clickable { onPick("prayer") }) {
                    if (times == null || next == null) {
                        Text("مواقيت الصلاة", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("اضغط هنا لتحديد موقعك وعرض المواقيت والأذان.", color = c.muted)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${PrayerCalc.NAMES[next.first]} بعد ${countdown(next.second - now)}", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = c.gharib)
                                Text(mp.cityName, fontSize = 12.sp, color = c.muted)
                            }
                            Icon(Icons.Filled.AccessTime, null, tint = c.gharib)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            times.list().forEachIndexed { i, h ->
                                if (i == 1) return@forEachIndexed
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(PrayerCalc.NAMES[i], fontSize = 12.sp, fontWeight = if (next.first == i) FontWeight.Bold else FontWeight.Normal,
                                        color = if (next.first == i) c.gharib else c.ink)
                                    Text(PrayerCalc.format(h).substringBefore(" "), fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
            // ---- azkar for this time of day
            item {
                val (title, cat, icon) = when {
                    times != null && hourNow >= times.fajr && hourNow < times.dhuhr -> Triple("أذكار الصباح", MuslimData.MORNING, Icons.Filled.WbSunny)
                    times != null && hourNow >= times.asr && hourNow < times.isha + 1 -> Triple("أذكار المساء", MuslimData.EVENING, Icons.Filled.NightsStay)
                    times != null && (hourNow >= times.isha + 1 || hourNow < times.fajr) -> Triple("أذكار النوم", MuslimData.SLEEP, Icons.Filled.NightsStay)
                    else -> Triple("الأذكار بعد الصلاة", MuslimData.AFTER_PRAYER, Icons.Filled.TouchApp)
                }
                Card2(c, Modifier.clickable { onPick("azkar:$cat") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = c.marker); Text("  $title", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Text("ابدأ ›", color = c.gharib)
                    }
                }
            }
            // ---- every section right after the Mushaf, prayer and azkar (high on the page, not at the bottom)
            val sections: List<Pair<String, List<Triple<String, ImageVector, String>>>> = listOf(
                "القرآن الكريم" to listOf(
                    Triple("virtues", Icons.Filled.Favorite, "فضل القرآن"),
                    Triple("surahinfo", Icons.Filled.Topic, "مقاصد السور وأسباب النزول"),
                    Triple("search", Icons.Filled.Search, "البحث في القرآن"),
                    Triple("tafsir", Icons.Filled.AutoStories, "التفسير"),
                    Triple("tajweed", Icons.Filled.RecordVoiceOver, "تعلّم التجويد"),
                    Triple("recite", Icons.Filled.Mic, "التسميع"),
                    Triple("hifz", Icons.Filled.Psychology, "الحفظ والمراجعة"),
                    Triple("khatma", Icons.Filled.Event, "الختمة والورد"),
                    Triple("marks", Icons.Filled.Bookmarks, "العلامات"),
                    Triple("notes", Icons.Filled.EditNote, "دفتر التدبّر"),
                ),
                "الصلاة والعبادات اليومية" to listOf(
                    Triple("prayer", Icons.Filled.AccessTime, "مواقيت الصلاة"),
                    Triple("qibla", Icons.Filled.Explore, "القبلة"),
                    Triple("azkar", Icons.Filled.WbSunny, "الأذكار"),
                    Triple("tasbih", Icons.Filled.TouchApp, "السبحة"),
                    Triple("tracker", Icons.Filled.CheckBox, "صلواتي"),
                    Triple("hijri", Icons.Filled.CalendarMonth, "التقويم الهجري"),
                    Triple("ramadan", Icons.Filled.NightsStay, "رمضان"),
                    Triple("zakat", Icons.Filled.Calculate, "الزكاة"),
                    Triple("hajj", Icons.Filled.Flight, "دليل الحج\nوالعمرة"),
                ),
                "طلب العلم" to listOf(
                    Triple("sheikhs", Icons.Filled.School, "الشيوخ والدروس"),
                    Triple("poems", Icons.AutoMirrored.Filled.LibraryBooks, "المتون والمنظومات"),
                    Triple("hadiths", Icons.Filled.FormatQuote, "الأحاديث المشروحة"),
                    Triple("hadithcheck", Icons.Filled.VerifiedUser, "تحقّق من حديث"),
                    Triple("fiqh", Icons.Filled.Gavel, "تعلّم الفقه"),
                    Triple("names", Icons.Filled.Star, "أسماء الله الحسنى"),
                ),
                "استمع" to listOf(
                    Triple("radio", Icons.Filled.Radio, "إذاعات القرآن"),
                    Triple("podcast", Icons.Filled.Podcasts, "بودكاست"),
                ),
                "English" to listOf(
                    Triple("english", Icons.Filled.Language, "English corner\nللمسلمين الأجانب"),
                ),
                "التطبيق" to listOf(
                    Triple("feedback", Icons.Filled.Feedback, "المشاكل والمقترحات"),
                    Triple("settings", Icons.Filled.Settings, "الإعدادات"),
                    Triple("share", Icons.Filled.Share, "شارك التطبيق"),
                ),
            )
            sections.forEach { (title, tools) ->
                item {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.gharib, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                    Column {
                        tools.chunked(4).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { (id, icon, label) ->
                                    Column(Modifier.weight(1f).clickable { onPick(id) }.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.size(50.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                                            Icon(icon, label, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(label, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp))
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            // ---- Friday & occasions
            item {
                val friday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
                val soon = Hijri.OCCASIONS.firstOrNull { it.month == hijri.month && it.day in hijri.day..hijri.day + 2 }
                if (friday) Card2(c, Modifier.clickable { onPick("kahf") }) {
                    Text("يوم الجمعة", fontWeight = FontWeight.Bold)
                    Text("اقرأ سورة الكهف وأكثِر من الصلاة على النبي ﷺ — اضغط لفتح السورة.", fontSize = 14.sp)
                }
                if (soon != null) Card2(c, Modifier.padding(top = if (friday) 8.dp else 0.dp).clickable { onPick(if (soon.month == 12 && soon.day <= 10) "hajj" else "hijri") }) {
                    Text(if (soon.day == hijri.day) "اليوم: ${soon.title}" else "قريبًا: ${soon.title}", fontWeight = FontWeight.Bold)
                    if (soon.note.isNotEmpty()) Text(soon.note, fontSize = 14.sp, color = c.muted)
                } else if (Hijri.isWhiteDay(hijri) || hijri.day == 12) Card2(c, Modifier.padding(top = if (friday) 8.dp else 0.dp)) {
                    Text(if (hijri.day == 12) "غدًا أول الأيام البيض (١٣–١٥)" else "من الأيام البيض — يُستحب صيامها", fontWeight = FontWeight.SemiBold)
                }
            }
            // ---- memorisation review due today
            item {
                val due = remember { com.shehta.mushaf.data.ReviewPlan(context).due() }
                if (due.isNotEmpty()) Card2(c, Modifier.clickable { onPick("review") }) {
                    Text("مراجعة الحفظ اليوم: ${due.size.ar()} صفحة", fontWeight = FontWeight.Bold, color = c.gharib)
                    Text("سمّعها الآن — اضغط للبدء", fontSize = 13.sp, color = c.muted)
                }
            }
            // ---- hadith of the day
            item {
                val h = MuslimData.hadithOfDay(hadithOffset)
                Card2(c) {
                    Text("حديث اليوم", fontWeight = FontWeight.Bold, color = c.gharib)
                    HadithBody(c, h)
                    Row {
                        TextButton(onClick = { hadithOffset++ }) { Text("حديث آخر") }
                        TextButton(onClick = {
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${h.text}\n— ${h.source}"), "مشاركة"))
                        }) { Text("مشاركة") }
                    }
                }
            }
            item { Icon(Icons.Filled.Favorite, null, tint = c.frame, modifier = Modifier.fillMaxWidth().padding(8.dp)) }
        }
    }
}
