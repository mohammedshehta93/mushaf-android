// «دليل الحج والعمرة» — same data as the Android app (data/hajj.json, built by tools/hajj_prep.py). Nothing here is
// written by hand: Ibn Baz's and Ibn Uthaymeen's texts, hadiths with every grader's ruling, al-Albani's gradings.
import { esc, json, ui } from './core.js';

const itemHtml = (x) => `<div class="card">${x.title ? `<b style="color:var(--gharib)">${esc(x.title)}</b>` : ''}
  <div style="line-height:1.9;font-size:17px;text-align:justify;margin-top:4px">${esc(x.t)}</div>
  <div class="muted" style="margin-top:6px">${esc(x.src)}</div></div>`;

const blocksHtml = (blocks) => blocks.map((b) => (b.h !== undefined
  ? `<b style="display:block;color:var(--gharib);font-size:17px;margin:12px 4px 4px">${esc(b.h)}</b>`
  : `<p style="line-height:1.9;font-size:17px;text-align:justify;margin:8px 6px">${esc(b.p)}</p>`)).join('');

function sectionScreen(s) {
  const parts = [...(s.chapters || []), ...(s.days || [])];
  ui.screen({
    title: s.title,
    render(body) {
      let open = parts.length === 1 ? 0 : -1;
      const draw = () => {
        body.innerHTML = (s.hadiths || []).map(itemHtml).join('')
          + (s.groups || []).map((g) => `<div class="sec-title">${esc(g.title)}</div>${g.items.map(itemHtml).join('')}`).join('')
          + parts.map((c, i) => (parts.length === 1 ? blocksHtml(c.blocks)
            : `<button class="card" style="display:block;width:100%;text-align:right" data-c="${i}"><div class="row"><b class="grow">${esc(c.title)}</b><span class="muted">${open === i ? '▴' : '▾'}</span></div></button>
               ${open === i ? `<div data-open>${blocksHtml(c.blocks)}</div>` : ''}`)).join('')
          + (s.src ? `<p class="muted">المصدر: ${esc(s.src)}</p>` : '');
      };
      draw();
      body.onclick = (e) => {
        const b = e.target.closest('[data-c]'); if (!b) return;
        open = open === +b.dataset.c ? -1 : +b.dataset.c; draw();
        if (open >= 0) $c(body, open)?.scrollIntoView({ block: 'start' });
      };
    },
  });
}
const $c = (body, i) => body.querySelector(`[data-c="${i}"]`);

export async function openHajj(start) {
  let data = { sections: [] };
  try { data = await json('data/hajj.json'); } catch { /* not in this build */ }
  const secs = data.sections || [];
  if (start) { const s = secs.find((x) => x.id === start); if (s) return sectionScreen(s); }
  ui.screen({
    title: 'دليل الحج والعمرة', sub: 'بالأدلة، منقولًا من كتب أهل العلم بنصه',
    render(body) {
      if (!secs.length) { body.innerHTML = '<p class="muted">دليل الحج والعمرة غير متوفر في هذه النسخة.</p>'; return; }
      body.innerHTML = secs.map((s, i) => {
        const from = [(s.hadiths || s.groups) ? 'أحاديث بدرجاتها' : '', (s.src || '').startsWith('ابن باز') ? 'ابن باز' : (s.src || '').startsWith('ابن عثيمين') ? 'ابن عثيمين' : '',
          (s.groups || []).some((g) => g.items.some((x) => x.src.startsWith('الألباني'))) ? 'الألباني' : ''].filter(Boolean).join(' · ');
        return `<button class="card" style="display:block;width:100%;text-align:right" data-s="${i}"><div class="row"><b class="grow" style="color:var(--gharib);font-size:17px">${esc(s.title)}</b><span class="muted">›</span></div>
          ${from ? `<div class="muted">${from}</div>` : ''}</button>`;
      }).join('');
      body.onclick = (e) => { const b = e.target.closest('[data-s]'); if (b) sectionScreen(secs[+b.dataset.s]); };
    },
  });
}
