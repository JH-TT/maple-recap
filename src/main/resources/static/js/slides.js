import { charHtml, iconUrl } from './sprite.js';

// 리캡 응답을 2D 장면 목록으로 바꾼다. 각 장면은 HTML과 재생 시간(ms)을 가진다.
// 좌표는 장면 크기 기준 비율이다: x는 cqw(가로 %), y는 cqh(세로 %). 땅 윗면은 y=82.

const GROUND = 82;
const fmt = (n) => (n == null ? '-' : Number(n).toLocaleString('ko-KR'));
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const eok = (n) => {
  if (n == null) return '-';
  const a = Math.abs(n);
  if (a >= 100_000_000) return `${(n / 100_000_000).toFixed(1)}억`;
  if (a >= 10_000) return `${Math.round(n / 10_000).toLocaleString('ko-KR')}만`;
  return fmt(n);
};

/** 숫자가 0부터 차오르는 글자. main.js가 data-count를 보고 센다. */
const count = (to, { from = 0, prefix = '', suffix = '', decimals = 0, cls = '' } = {}) =>
  `<p class="big ${cls}" data-count="${to}" data-from="${from}" data-prefix="${esc(prefix)}" data-suffix="${esc(suffix)}" data-decimals="${decimals}">${prefix}${fmt(from)}${suffix}</p>`;

const copy = (eyebrow, title, body = '', sub = '') => `
  <div class="copy">
    <span class="eyebrow in-pop">${eyebrow}</span>
    <h2 class="title in-up" style="--d:.15s">${title}</h2>
    ${body}
    ${sub ? `<p class="sub in-up" style="--d:.6s">${sub}</p>` : ''}
  </div>`;

const HILLS = `<div class="hills"><svg viewBox="0 0 400 100" preserveAspectRatio="none">
  <path d="M0 70 Q50 20 100 55 T200 45 T300 60 T400 40 V100 H0Z" fill="#7cc8a0"/>
  <path d="M0 85 Q60 50 130 75 T260 70 T400 65 V100 H0Z" fill="#5fb487"/></svg></div>`;

function scene(inner, { top = '#8fd3ff', bottom = '#e3f6ff', sun = true, leaves = 6, ground = true } = {}) {
  const clouds = [[8, 12, 46], [30, 22, 60], [60, 8, 52]]
    .map(([y, x, t], i) => `<div class="cloud" style="top:${y}cqh;left:${x}cqw;--t:${t}s;animation-delay:-${i * 13}s"></div>`).join('');
  const leafs = Array.from({ length: leaves }, (_, i) =>
    `<i class="leaf" style="left:${(i * 37) % 100}cqw;--t:${6 + (i % 3) * 2}s;--d:-${i * 1.3}s"></i>`).join('');
  return `<div class="sky" style="--top:${top};--bottom:${bottom}"></div>
    ${sun ? '<div class="sun"></div>' : ''}${clouds}${ground ? HILLS : `<div class="no-ground">${HILLS}</div>`}
    ${ground ? '<div class="ground"></div>' : ''}${inner}${leafs}`;
}

const tag = (text, x, y, { gold = false, delay = 0 } = {}) =>
  `<span class="tag in-pop ${gold ? 'gold' : ''}" style="left:${x}cqw;top:${y}cqh;--d:${delay}s">${esc(text)}</span>`;

const ledge = (x, y, w, delay = 0) =>
  `<div class="ledge in-drop" style="left:${x}cqw;top:${y}cqh;width:${w}cqw;--d:${delay}s"></div>`;

const sparks = (x, y, n = 6, spread = 14) => Array.from({ length: n }, (_, i) => {
  const a = (i / n) * Math.PI * 2;
  return `<i class="spark" style="left:${x + Math.cos(a) * spread}cqw;top:${y + Math.sin(a) * spread * 0.55}cqh;--d:${(i * 0.17).toFixed(2)}s"></i>`;
}).join('');

function icon(item, x, y, { delay = 0, cls = 'in-drop', star = true, size } = {}) {
  const src = iconUrl(item?.icon);
  const inner = src ? `<img src="${src}" alt="${esc(item.name)}" draggable="false">` : `<span class="fallback">${esc((item?.name ?? '?').slice(0, 1))}</span>`;
  const starBadge = star && item?.starforce > 0 ? `<span class="star">★${item.starforce}</span>` : '';
  return `<div class="icon ${cls}" title="${esc(item?.name)}" style="left:${x}cqw;top:${y}cqh;--d:${delay}s;${size ? `width:${size}cqw` : ''}">${inner}${starBadge}</div>`;
}

export function buildSlides(recap, history) {
  const m = recap.main;
  const img = m.imageUrl;
  const slides = [];
  const add = (html, ms = 6500) => slides.push({ html, ms });

  // 1. 올해의 나: 걸어 들어와 인사
  add(scene(`
    ${copy(`${recap.year} 메이플 리캡`, `${esc(m.world)} · ${esc(m.job)}`,
      `<p class="big gold in-pop" style="--d:.3s">${esc(m.name)}</p>`,
      `Lv.${m.start.level}에서 Lv.${m.end.level}까지, 올해의 여정을 돌아볼게요.`)}
    ${charHtml(img, { x: 50, y: GROUND, size: 70, pose: 'walk', cls: 'in-walk', then: 'stand', after: 1600, emotion: '' })}
    ${tag(m.name, 50, GROUND + 3, { delay: 1.7 })}`));

  // 2. 성장 곡선: 월별 막대가 자라고, 그 달의 모습이 위에 선다
  const monthly = m.monthly ?? [];
  if (monthly.length) {
    const prog = monthly.map((p) => p.level + p.expRate / 100);
    const min = Math.min(...prog);
    const span = Math.max(Math.max(...prog) - min, 0.01);
    const best = m.bestMonth?.month;
    const cols = monthly.map((p, i) => {
      const x = 8 + i * (84 / Math.max(monthly.length - 1, 1));
      const h = 6 + ((prog[i] - min) / span) * 26;
      const isBest = p.month === best;
      const d = 0.4 + i * 0.12;
      return `<div class="bar-col ${isBest ? 'best' : ''}" style="left:${x}cqw;height:${h}cqh;--d:${d}s"></div>
        <span class="tag in-pop" style="left:${x}cqw;top:${GROUND + 2}cqh;--d:${d}s;font-size:2.2cqw">${p.month}</span>
        ${i % 2 === 0 || isBest ? charHtml(p.imageUrl ?? img, { x, y: GROUND - h, size: isBest ? 34 : 24, cls: 'in-pop', delay: d + 0.3, emotion: isBest ? 'E02' : '' }) : ''}`;
    }).join('');
    add(scene(`
      ${copy('성장 곡선', '1년 동안 오른 레벨', count(m.levelGain, { prefix: '+' }), '막대 하나가 한 달이에요. 위에 선 건 그 달 말의 내 모습이에요.')}
      ${cols}`, { top: '#9fd8ff', bottom: '#fff1d6' }), 7500);
  }

  // 3. 가장 뜨거웠던 달: 신나서 점프
  if (m.bestMonth) {
    const bm = monthly.find((p) => p.month === m.bestMonth.month);
    add(scene(`
      ${copy('가장 뜨거웠던 달', `${m.bestMonth.month}월`, count(m.bestMonth.levelProgressGain, { prefix: '+', decimals: 2, cls: 'gold' }), '이 달에 레벨 진행도가 가장 많이 올랐어요. (1.00 = 한 레벨)')}
      ${sparks(50, 60, 8, 20)}
      ${charHtml(bm?.imageUrl ?? img, { x: 50, y: GROUND, size: 75, pose: 'jump', emotion: 'E09', cls: 'hop' })}`,
      { top: '#ffb36b', bottom: '#ffe7b0' }));
  }

  // 4. 전투력: 게이지가 차오르고 캐릭터가 점프
  const ratio = m.start.combatPower > 0 ? Math.min(m.start.combatPower / m.end.combatPower, 1) : 0.4;
  add(scene(`
    ${copy('전투력', `${eok(m.start.combatPower)} → ${eok(m.end.combatPower)}`,
      m.combatPowerGainRate != null ? count(m.combatPowerGainRate, { prefix: '+', suffix: '%', decimals: 1, cls: 'gold' }) : count(m.combatPowerGain, { prefix: '+' }),
      `연초보다 ${eok(m.combatPowerGain)} 강해졌어요.`)}
    <div class="gauge in-pop" style="top:52cqh;--d:.2s"><b style="width:100%;--d:.5s"></b></div>
    <i style="position:absolute;left:${(10 + ratio * 80).toFixed(1)}cqw;top:51cqh;height:6.5cqh;border-left:.7cqw dashed var(--ink);z-index:2"></i>
    ${tag('연초', 10 + ratio * 80, 58, { delay: .4 })}
    ${tag('지금', 90, 58, { gold: true, delay: 2.3 })}
    ${charHtml(img, { x: 50, y: GROUND, size: 55, pose: 'walk', cls: 'in-walk', then: 'jump', thenCls: 'hop', after: 1600, emotion: 'E09' })}`,
    { top: '#7aa7ff', bottom: '#e0ecff' }));

  // 5. 장비: 새 장비 아이콘이 하늘에서 떨어진다
  const items = (m.newItems?.length ? m.newItems : (m.equipment ?? []).slice(0, 8)).slice(0, 12);
  const grid = items.map((it, i) => {
    const col = i % 4;
    const row = Math.floor(i / 4);
    return icon(it, 17 + col * 22, 40 + row * 12, { delay: 0.5 + i * 0.18 });
  }).join('');
  add(scene(`
    ${copy('장비 변천사', '새로 맞춘 장비', count(m.equipmentChanged, { suffix: '개', cls: 'gold' }))}
    ${grid}
    ${charHtml(img, { x: 50, y: GROUND, size: 52, emotion: 'E02', cls: 'in-pop', delay: 0.2 })}
    <p class="sub in-up" style="position:absolute;left:8cqw;right:8cqw;top:${GROUND + 4}cqh;--d:2.4s;z-index:5;text-align:center">스타포스 합계 ${fmt(m.start.starforceTotal)} → ${fmt(m.end.starforceTotal)} (${m.starforceGain >= 0 ? '+' : ''}${fmt(m.starforceGain)}성)</p>`,
    { top: '#c9a2ff', bottom: '#f6e9ff' }), 7500);

  // 5-1. 코디 변천사: 모습이 바뀔 때마다 한 명씩, 옷장처럼 줄 세운다
  // 이미지 주소는 겉모습이 같아도 달마다 바뀌므로 서버가 이미지 내용으로 만든 lookId로 비교한다.
  const looks = [];
  for (const p of monthly) {
    if (!p.imageUrl || !p.lookId) continue;
    const last = looks[looks.length - 1];
    if (last && last.id === p.lookId) last.to = p.month;
    else looks.push({ id: p.lookId, url: p.imageUrl, from: p.month, to: p.month });
  }
  if (looks.length === 1) {
    const l = looks[0];
    add(scene(`
      ${copy('코디 변천사', '1년 내내 같은 모습', count(0, { suffix: '번', cls: 'gold' }), `${l.from}월부터 ${l.to}월까지 한 번 정한 코디를 그대로 지켰어요.`)}
      ${sparks(50, 66, 6, 16)}
      ${charHtml(l.url, { x: 50, y: GROUND, size: 62, cls: 'spin-in', delay: 0.4, emotion: 'E02' })}
      ${tag(`${l.from}~${l.to}월`, 50, GROUND + 3, { gold: true, delay: 1 })}`,
      { top: '#ff9ec7', bottom: '#ffe9f2' }));
  } else if (looks.length > 1) {
    const pick = looks.length <= 8 ? looks
      : Array.from({ length: 8 }, (_, i) => looks[Math.round((i * (looks.length - 1)) / 7)]);
    const perRow = Math.min(4, Math.ceil(pick.length / 2));
    const rows = [56, GROUND];
    const html = pick.map((l, i) => {
      const row = i < perRow ? 0 : 1;
      const inRow = row === 0 ? perRow : pick.length - perRow;
      const col = row === 0 ? i : i - perRow;
      const x = 50 + (col - (inRow - 1) / 2) * 22;
      const y = rows[row];
      const d = 0.5 + i * 0.35;
      const label = l.from === l.to ? `${l.from}월` : `${l.from}~${l.to}월`;
      return `${row === 0 ? ledge(x, y, 18, d - 0.2) : ''}
        ${charHtml(l.url, { x, y, size: 30, seed: i, cls: 'spin-in', delay: d, emotion: i === pick.length - 1 ? 'E02' : '' })}
        ${tag(label, x, y + 3, { gold: i === pick.length - 1, delay: d + 0.3 })}`;
    }).join('');
    add(scene(`
      ${copy('코디 변천사', '올해 바꾼 모습', count(looks.length - 1, { suffix: '번', cls: 'gold' }), '달마다 마지막 날의 모습이에요. 겉모습이 달라진 때만 골랐어요.')}
      ${html}`, { top: '#ff9ec7', bottom: '#ffe9f2' }), 7000 + pick.length * 300);
  }

  // 6. 심볼과 HEXA
  const symbols = (m.symbols ?? []).slice(0, 8);
  const symHtml = symbols.map((s, i) => {
    // 4칸씩 두 줄로 놓아 캐릭터와 겹치지 않게 한다
    const x = 20 + (i % 4) * 20;
    const y = 44 + Math.floor(i / 4) * 15;
    return icon({ ...s, starforce: 0 }, x, y, { delay: 0.5 + i * 0.12, cls: 'spin-in', star: false, size: 11 })
      + `<span class="tag in-pop" style="left:${x}cqw;top:${y + 4}cqh;--d:${0.9 + i * 0.12}s">Lv.${s.level}</span>`;
  }).join('');
  add(scene(`
    ${copy('심볼과 HEXA', '코어에 쏟은 시간', count(m.hexaCoreGain, { prefix: '+', cls: 'gold' }),
      `HEXA 코어 레벨이 ${fmt(m.hexaCoreGain)} 올랐어요. 어센틱 심볼 +${fmt(m.authenticSymbolGain)}, 아케인 심볼 +${fmt(m.arcaneSymbolGain)}.`)}
    ${symHtml}
    ${charHtml(img, { x: 50, y: GROUND, size: 50, emotion: 'E02' })}`,
    { top: '#5b6cff', bottom: '#b9c4ff', sun: false }));

  // 7. 유니온
  if (recap.union) {
    const u = recap.union;
    const cast = [m, ...(recap.champions ?? [])].slice(0, 5);
    const line = cast.map((c, i) => charHtml(c.imageUrl, {
      x: 14 + i * (72 / Math.max(cast.length - 1, 1)), y: GROUND, size: 34, seed: i, pose: 'walk', cls: 'in-walk-r',
      delay: i * 0.25, then: 'stand', after: 1600 + i * 250, flip: true,
    })).join('');
    add(scene(`
      ${copy('유니온', esc(u.endGrade), count(u.endLevel, { from: u.startLevel ?? 0, cls: 'gold' }),
        `${u.startLevel != null ? `연초 ${fmt(u.startLevel)}에서 +${fmt(u.endLevel - u.startLevel)}. ` : ''}아티팩트 Lv.${u.startArtifactLevel ?? '-'} → ${u.endArtifactLevel}`)}
      ${line}`, { top: '#68c3a3', bottom: '#e6fff4' }));
  }

  // 8. 유니온 챔피언: 발판에 하나씩 등장
  if (recap.champions?.length) {
    const list = recap.champions.slice(0, 4);
    const html = list.map((c, i) => {
      const x = 14 + i * (72 / Math.max(list.length - 1, 1));
      const y = 70 - (i % 2) * 9;
      const d = 0.4 + i * 0.35;
      return `${ledge(x, y, 20, d)}
        ${charHtml(c.imageUrl, { x, y, size: 32, seed: i + 1, cls: 'in-pop', delay: d + 0.3, emotion: 'E02' })}
        ${tag(`${c.name}`, x, y - 13, { delay: d + 0.5 })}
        <span class="tag in-pop gold" style="left:${x}cqw;top:${y + 4}cqh;--d:${d + 0.6}s">${esc(c.championGrade ?? '-')} · Lv.${c.end.level}</span>`;
    }).join('');
    add(scene(`
      ${copy('유니온 챔피언', `함께 자란 부캐 ${recap.champions.length}명`, '')}
      ${html}`, { top: '#ff9f80', bottom: '#ffe3d6', ground: false }), 7000);
  }

  // 9. 무릉도장: 발판을 밟고 꼭대기로
  if (m.dojangBestFloor > 0) {
    const steps = [[30, 84], [64, 75], [34, 66], [66, 57]];
    add(scene(`
      ${copy('무릉도장', '최고 기록', count(m.dojangBestFloor, { suffix: '층', cls: 'gold' }),
        m.dojangBestFloorMonth ? `${m.dojangBestFloorMonth}월에 처음 이 층에 올랐어요.` : '연초부터 지켜온 기록이에요.')}
      ${steps.map(([x, y], i) => ledge(x, y, 24, 0.2 + i * 0.15)).join('')}
      ${charHtml(img, { x: 66, y: 57, size: 40, pose: 'jump', emotion: 'E09', cls: 'hop', delay: 1 })}
      ${sparks(66, 52, 6, 10)}`, { top: '#3b3f8f', bottom: '#8a7fd1', sun: false, ground: false }));
  }

  // 10. 랭킹
  const r = recap.ranking;
  if (r && (r.endOverallRank || r.endUnionRank)) {
    const rank = r.endOverallRank ?? r.endUnionRank;
    const from = r.endOverallRank ? r.startOverallRank : r.startUnionRank;
    add(scene(`
      ${copy('랭킹', r.endOverallRank ? '종합 랭킹' : '월드 유니온 랭킹', count(rank, { from: from ?? rank, suffix: '위', cls: 'gold' }),
        `종합 ${fmt(r.startOverallRank)}위 → ${fmt(r.endOverallRank)}위, 유니온 ${fmt(r.startUnionRank)}위 → ${fmt(r.endUnionRank)}위`)}
      <div class="ledge in-drop" style="left:50cqw;top:68cqh;width:30cqw;height:14cqh;--d:.2s"></div>
      <span class="badge in-pop" style="position:absolute;left:50cqw;top:74cqh;translate:-50% 0;--d:.6s">1</span>
      ${charHtml(img, { x: 50, y: 68, size: 48, pose: 'jump', emotion: 'E09', cls: 'hop', delay: .8 })}`,
      { top: '#ffd36b', bottom: '#fff4cf' }));
  }

  // 11~13. 본인 키 강화 기록
  if (history) {
    const s = history.starforce;
    const target = (m.equipment ?? []).find((e) => e.name === (s.highestStarItem ?? s.mostTriedItem)) ?? { name: s.highestStarItem ?? '★' };
    const stars = Array.from({ length: 10 }, (_, i) => `<span class="badge spin-in" style="position:absolute;left:${10 + i * 8.8}cqw;top:64cqh;--d:${0.6 + i * 0.12}s;font-size:3cqw;padding:.2cqh 1.2cqw">★</span>`).join('');
    add(scene(`
      ${copy('스타포스', '올해 누른 강화 버튼', count(s.attempts, { suffix: '번', cls: 'gold' }),
        `성공 ${fmt(s.success)} · 실패 ${fmt(s.fail)} · 파괴 ${fmt(s.destroyed)}<br>최고 ${s.highestStarReached ?? '-'}성 달성 (${esc(s.highestStarItem ?? '-')})`)}
      ${icon({ ...target, starforce: s.highestStarReached ?? 0 }, 50, 53, { cls: 'in-pop float', delay: .3, size: 20 })}
      ${stars}
      ${charHtml(img, { x: 22, y: GROUND, size: 46, emotion: 'E05', cls: 'shake', delay: 2 })}`,
      { top: '#1f2a5a', bottom: '#4b5bb0', sun: false }));

    const p = history.potential;
    const legend = (p.legendaryReached ?? []).slice(0, 4).map((name, i) => {
      const it = (m.equipment ?? []).find((e) => e.name === name) ?? { name };
      return icon({ ...it, starforce: 0 }, 20 + i * 20, 56, { delay: 0.8 + i * 0.25, cls: 'in-pop', star: false });
    }).join('');
    add(scene(`
      ${copy('큐브와 잠재', '돌린 잠재능력', count(p.rerolls, { suffix: '번', cls: 'gold' }),
        `등급이 ${fmt(p.gradeUps)}번 올랐어요.${p.legendaryReached?.length ? ' 레전드리를 띄운 장비들이에요.' : ''}`)}
      ${legend}
      ${charHtml(img, { x: 50, y: GROUND, size: 48, pose: 'jump', emotion: 'E09', cls: 'hop', delay: 1.6 })}`,
      { top: '#7b4bd6', bottom: '#d8c6ff', sun: false }));

    if (history.busiestDay) {
      const b = history.busiestDay;
      const cells = Array.from({ length: 28 }, (_, i) => `<i class="${i === 17 ? 'hot' : 'in-pop'}" style="--d:${(i * 0.03).toFixed(2)}s"></i>`).join('');
      add(scene(`
        ${copy('올해의 기록', '가장 바빴던 강화의 날', `<p class="big gold in-pop" style="--d:.4s">${b.date.slice(5, 7)}.${b.date.slice(8)}</p>`,
          `스타포스 ${fmt(b.starforceAttempts)}번, 잠재 재설정 ${fmt(b.potentialRerolls)}번`)}
        <div class="calendar" style="top:56cqh">${cells}</div>
        ${charHtml(img, { x: 82, y: GROUND, size: 40, pose: 'sit' })}`, { top: '#ffb36b', bottom: '#fff1d6' }));
    }
  }

  // 마지막: 단체 사진
  const cast = [m, ...(recap.champions ?? [])].slice(0, 5);
  const order = [50, 30, 70, 14, 86];
  const photo = cast.map((c, i) => charHtml(c.imageUrl, {
    x: order[i], y: GROUND - (i === 0 ? 0 : 1), size: i === 0 ? 44 : 34, seed: i, emotion: 'E02',
    pose: i === 0 ? 'jump' : 'stand', cls: i === 0 ? 'hop' : 'in-pop', delay: 0.3 + i * 0.2,
  })).join('');
  add(scene(`
    ${copy(`${recap.year} 요약`, `${esc(m.name)}의 한 해`,
      `<p class="sub in-up" style="--d:.3s;font-size:4cqw">레벨 +${m.levelGain} · 전투력 ${m.combatPowerGainRate != null ? `+${m.combatPowerGainRate}%` : '-'}<br>새 장비 ${m.equipmentChanged}개 · 유니온 ${recap.union ? fmt(recap.union.endLevel) : '-'}</p>`,
      `${recap.dataFrom} ~ ${recap.dataTo} · 넥슨 Open API 기준`)}
    ${photo}
    ${sparks(50, 55, 10, 30)}`, { top: '#ff9a6b', bottom: '#ffe9c9', leaves: 14 }), 9000);

  return slides;
}
