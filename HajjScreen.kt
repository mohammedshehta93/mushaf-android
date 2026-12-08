package com.shehta.mushaf.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shehta.mushaf.data.Hajj

/** «دليل الحج والعمرة»: the list of its parts, then one part (hadiths, supplications, or a book's chapters). */
@Composable
fun HajjScreen(c: MushafColors, start: String?, onBack: () -> Unit) {
    val sections = Hajj.sections
    var open by rememberSaveable { mutableStateOf(start ?: "") }
    if (sections.isEmpty()) {
        ScreenScaffold("دليل الحج والعمرة", c, onBack) {
            Centered { Text("دليل الحج والعمرة غير متوفر في هذه النسخة.", color = c.muted, modifier = Modifier.padding(24.dp)) }
        }
        return
    }
    val s = Hajj.byId(open)
    if (s == null) {
        ScreenScaffold("دليل الحج والعمرة", c, onBack, subtitle = "بالأدلة، منقولًا من كتب أهل العلم بنصه") {
            LazyColumn(state = keptListState("hajj"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.size) { i ->
                    val x = sections[i]
                    Card2(c, Modifier.clickable { open = x.id }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(x.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = c.gharib, modifier = Modifier.weight(1f))
                            Text("›", fontSize = 18.sp, color = c.muted)
                        }
                        val from = listOfNotNull(
                            if (x.hadiths.isNotEmpty() || x.groups.isNotEmpty()) "أحاديث بدرجاتها" else null,
                            when {
                                x.source.startsWith("ابن باز") -> "ابن باز"
                                x.source.startsWith("ابن عثيمين") -> "ابن عثيمين"
                                else -> null
                            },
                            if (x.groups.any { g -> g.items.any { it.source.startsWith("الألباني") } }) "الألباني" else null,
                        )
                        if (from.isNotEmpty()) Text(from.joinToString(" · "), fontSize = 12.sp, color = c.muted)
                    }
                }
            }
        }
        return
    }
    ScreenScaffold(s.title, c, onBack = if (start == null) ({ open = "" }) else onBack) {
        var expanded by rememberSaveable(s.id) { mutableStateOf(if (s.chapters.size + s.days.size == 1) 0 else -1) }
        LazyColumn(state = keptListState("hajj:${s.id}"), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(s.hadiths.size) { i -> HajjItem(c, s.hadiths[i]) }
            s.groups.forEach { g ->
                item { Text(g.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.gharib, modifier = Modifier.padding(top = 6.dp, start = 4.dp)) }
                items(g.items.size) { i -> HajjItem(c, g.items[i]) }
            }
            val parts = s.chapters + s.days
            parts.forEachIndexed { i, ch ->
                val single = parts.size == 1
                if (!single) item {
                    Card2(c, Modifier.clickable { expanded = if (expanded == i) -1 else i }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ch.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            Icon(if (expanded == i) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                        }
                    }
                }
                if (single || expanded == i) items(ch.blocks.size) { k ->
                    val b = ch.blocks[k]
                    if (b.heading) Text(b.text, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = c.gharib,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
                    else Text(b.text, fontSize = 17.sp, lineHeight = 30.sp, textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp))
                }
            }
            if (s.source.isNotEmpty()) item { Text("المصدر: ${s.source}", fontSize = 12.sp, color = c.muted, modifier = Modifier.padding(4.dp)) }
        }
    }
}

@Composable
private fun HajjItem(c: MushafColors, x: Hajj.Item) {
    Card2(c) {
        if (x.title.isNotEmpty()) Text(x.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.gharib)
        Text(x.text, fontSize = 17.sp, lineHeight = 30.sp, textAlign = TextAlign.Justify, modifier = Modifier.padding(top = 4.dp))
        Text(x.source, fontSize = 12.sp, color = c.muted, modifier = Modifier.padding(top = 6.dp))
    }
}
