// 리캡 응답을 장면 목록으로 바꾼다. 각 장면은 카드 내용(html)과 3D 연출 종류(kind, value)를 가진다.

const fmt = (n) => (n == null ? '-' : Number(n).toLocaleString('ko-KR'));
const eok = (n) => {
  if (n == null) return '-';
  const abs = Math.abs(n);
  if (abs >= 100_000_000) return `${(n / 100_000_000).toFixed(abs >= 1_000_000_000 ? 0 : 1)}억`;
  if (abs >= 10_000) return `${Math.round(n / 10_000).toLocaleString('ko-KR')}만`;
  return fmt(n);
};
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const signed = (n) => (n > 0 ? `+${fmt(n)}` : fmt(n));

export function buildChapters(recap, history) {
  const m = recap.main;
  const list = [];

  list.push({
    kind: 'intro',
    html: `
      <p class="eyebrow">${recap.year} 메이플 리캡</p>
      ${m.imageUrl ? `<img class="avatar" src="${esc(m.imageUrl)}" alt="${esc(m.name)} 캐릭터 이미지">` : ''}
      <h2>${esc(m.world)} · ${esc(m.job)}</h2>
      <div class="big">${esc(m.name)}</div>
      <p>Lv.${m.start.level}에서 시작해 Lv.${m.end.level}까지, 올해의 여정을 돌아볼게요.</p>`,
  });

  list.push({
    kind: 'growth',
    monthly: m.monthly,
    best: m.bestMonth?.month ?? null,
    html: `
      <p class="eyebrow">성장 곡선</p>
      <h2>1년 동안 오른 레벨</h2>
      <div class="big">+${m.levelGain}</div>
      <p>계단 하나가 한 달이에요. 높이는 그 달 말의 레벨과 경험치예요.</p>`,
  });

  if (m.bestMonth) {
    list.push({
      kind: 'best',
      monthly: m.monthly,
      best: m.bestMonth.month,
      html: `
        <p class="eyebrow">가장 뜨거웠던 달</p>
        <h2>${m.bestMonth.month}월</h2>
        <div class="big">+${m.bestMonth.levelProgressGain.toFixed(2)}</div>
        <p>이 달에 레벨 진행도가 가장 많이 올랐어요. (1.00 = 한 레벨)</p>`,
    });
  }

  list.push({
    kind: 'power',
    ratio: m.start.combatPower > 0 ? m.end.combatPower / m.start.combatPower : 2,
    html: `
      <p class="eyebrow">전투력</p>
      <h2>${eok(m.start.combatPower)} → ${eok(m.end.combatPower)}</h2>
      <div class="big">${m.combatPowerGainRate != null ? `+${m.combatPowerGainRate}%` : signed(m.combatPowerGain)}</div>
      <p>연초보다 ${eok(m.combatPowerGain)} 강해졌어요.</p>`,
  });

  list.push({
    kind: 'equipment',
    value: m.equipmentChanged,
    html: `
      <p class="eyebrow">장비 변천사</p>
      <h2>새로 맞춘 장비</h2>
      <div class="big">${m.equipmentChanged}개</div>
      <p>장착 장비의 스타포스 합계는 ${signed(m.starforceGain)}성 바뀌었어요. (${fmt(m.start.starforceTotal)} → ${fmt(m.end.starforceTotal)})</p>`,
  });

  list.push({
    kind: 'symbols',
    value: m.hexaCoreGain + m.authenticSymbolGain + m.arcaneSymbolGain,
    html: `
      <p class="eyebrow">심볼과 HEXA</p>
      <h2>코어에 쏟은 시간</h2>
      <div class="stat-grid">
        <div><b>${signed(m.hexaCoreGain)}</b><small>HEXA 코어 레벨</small></div>
        <div><b>${signed(m.authenticSymbolGain)}</b><small>어센틱 심볼 레벨</small></div>
        <div><b>${signed(m.arcaneSymbolGain)}</b><small>아케인 심볼 레벨</small></div>
        <div><b>${fmt(m.end.hexaCoreLevelTotal)}</b><small>지금 HEXA 코어 합</small></div>
      </div>`,
  });

  if (recap.union) {
    const u = recap.union;
    list.push({
      kind: 'union',
      value: u.endLevel,
      html: `
        <p class="eyebrow">유니온</p>
        <h2>${esc(u.endGrade)}</h2>
        <div class="big">${fmt(u.endLevel)}</div>
        <p>${u.startLevel != null ? `연초 ${fmt(u.startLevel)}에서 ${signed(u.endLevel - u.startLevel)} 올랐어요.` : ''}
           아티팩트 레벨은 ${u.startArtifactLevel ?? '-'} → ${u.endArtifactLevel}이에요.</p>`,
    });
  }

  if (recap.champions?.length) {
    list.push({
      kind: 'champions',
      champions: recap.champions,
      html: `
        <p class="eyebrow">유니온 챔피언</p>
        <h2>함께 자란 부캐 ${recap.champions.length}명</h2>
        <div class="champions">
          ${recap.champions.map((c) => `<span>${esc(c.name)} · ${esc(c.job)} · ${esc(c.championGrade || '-')} · Lv.${c.end.level} (+${c.levelGain})</span>`).join('')}
        </div>`,
    });
  }

  if (m.dojangBestFloor > 0) {
    list.push({
      kind: 'dojang',
      value: m.dojangBestFloor,
      html: `
        <p class="eyebrow">무릉도장</p>
        <h2>최고 기록</h2>
        <div class="big">${m.dojangBestFloor}층</div>
        <p>${m.dojangBestFloorMonth ? `${m.dojangBestFloorMonth}월에 처음 이 층에 올랐어요.` : '연초부터 지켜온 기록이에요.'}</p>`,
    });
  }

  if (recap.ranking && (recap.ranking.endOverallRank || recap.ranking.endUnionRank)) {
    const r = recap.ranking;
    list.push({
      kind: 'ranking',
      html: `
        <p class="eyebrow">랭킹</p>
        <h2>올해 오른 순위</h2>
        <div class="stat-grid">
          <div><b>${fmt(r.endOverallRank)}위</b><small>종합 (연초 ${fmt(r.startOverallRank)}위)</small></div>
          <div><b>${fmt(r.endUnionRank)}위</b><small>월드 유니온 (연초 ${fmt(r.startUnionRank)}위)</small></div>
        </div>`,
    });
  }

  if (history) {
    const s = history.starforce;
    list.push({
      kind: 'starforce',
      value: s.attempts,
      destroyed: s.destroyed,
      html: `
        <p class="eyebrow">스타포스</p>
        <h2>올해 누른 강화 버튼</h2>
        <div class="big">${fmt(s.attempts)}번</div>
        <div class="stat-grid">
          <div><b>${fmt(s.success)}</b><small>성공</small></div>
          <div><b>${fmt(s.destroyed)}</b><small>파괴</small></div>
          <div><b>${s.highestStarReached ?? '-'}성</b><small>최고 달성 (${esc(s.highestStarItem || '-')})</small></div>
          <div><b>${fmt(s.mostTriedItemAttempts)}번</b><small>${esc(s.mostTriedItem || '-')}</small></div>
        </div>`,
    });
    const p = history.potential;
    list.push({
      kind: 'cube',
      value: p.rerolls,
      html: `
        <p class="eyebrow">큐브와 잠재</p>
        <h2>돌린 잠재능력</h2>
        <div class="big">${fmt(p.rerolls)}번</div>
        <p>등급이 ${fmt(p.gradeUps)}번 올랐어요.${p.legendaryReached.length ? ` 레전드리를 띄운 장비: ${p.legendaryReached.map(esc).join(', ')}` : ''}</p>`,
    });
    if (history.busiestDay) {
      const b = history.busiestDay;
      list.push({
        kind: 'busiest',
        html: `
          <p class="eyebrow">올해의 기록</p>
          <h2>가장 바빴던 강화의 날</h2>
          <div class="big">${b.date.slice(5).replace('-', '월 ')}일</div>
          <p>스타포스 ${fmt(b.starforceAttempts)}번, 잠재 재설정 ${fmt(b.potentialRerolls)}번을 했어요.</p>`,
      });
    }
  }

  list.push({
    kind: 'outro',
    html: `
      <p class="eyebrow">${recap.year} 요약</p>
      <h2>${esc(m.name)}의 한 해</h2>
      <div class="stat-grid">
        <div><b>+${m.levelGain}</b><small>레벨</small></div>
        <div><b>${m.combatPowerGainRate != null ? `+${m.combatPowerGainRate}%` : '-'}</b><small>전투력</small></div>
        <div><b>${m.equipmentChanged}개</b><small>새 장비</small></div>
        <div><b>${recap.union ? fmt(recap.union.endLevel) : '-'}</b><small>유니온</small></div>
      </div>
      <p style="margin-top:12px">${recap.dataFrom} ~ ${recap.dataTo} 넥슨 Open API 기준</p>`,
  });

  return list;
}
