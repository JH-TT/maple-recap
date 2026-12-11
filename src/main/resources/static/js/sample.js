// 데모용 가짜 리캡. 실제 응답(GET /api/recaps/{nickname})과 같은 모양이다.
const months = [
  [270, 12.1, 98_000_000], [272, 40.5, 104_000_000], [274, 8.2, 112_000_000], [276, 55.0, 121_000_000],
  [277, 20.3, 128_000_000], [279, 70.8, 140_000_000], [280, 15.4, 151_000_000], [282, 90.1, 166_000_000],
  [283, 30.0, 170_000_000], [284, 45.2, 178_000_000], [285, 10.7, 185_000_000], [286, 60.3, 196_000_000],
];

export const sampleRecap = {
  nickname: '데모캐릭',
  year: 2026,
  dataFrom: '2025-12-31',
  dataTo: '2026-12-10',
  main: {
    name: '데모캐릭', world: '스카니아', job: '나이트로드', imageUrl: null, championGrade: 'SSS',
    start: { level: 269, expRate: 80.0, combatPower: 92_000_000, starforceTotal: 310, arcaneSymbolLevelTotal: 120, authenticSymbolLevelTotal: 40, hexaCoreLevelTotal: 60, dojangBestFloor: 58 },
    end: { level: 286, expRate: 60.3, combatPower: 196_000_000, starforceTotal: 352, arcaneSymbolLevelTotal: 120, authenticSymbolLevelTotal: 66, hexaCoreLevelTotal: 118, dojangBestFloor: 69 },
    monthly: months.map(([level, expRate, combatPower], i) => ({ month: i + 1, level, expRate, combatPower })),
    levelGain: 17,
    bestMonth: { month: 6, levelProgressGain: 2.5 },
    combatPowerGain: 104_000_000,
    combatPowerGainRate: 113.0,
    equipmentChanged: 7,
    starforceGain: 42,
    arcaneSymbolGain: 0,
    authenticSymbolGain: 26,
    hexaCoreGain: 58,
    dojangBestFloor: 69,
    dojangBestFloorMonth: 9,
  },
  union: { startLevel: 8120, endLevel: 8740, startGrade: '그랜드 마스터 유니온 2', endGrade: '그랜드 마스터 유니온 4', startArtifactLevel: 40, endArtifactLevel: 49 },
  ranking: { startOverallRank: 15230, endOverallRank: 6120, startUnionRank: 2100, endUnionRank: 980 },
  champions: [
    { name: '데모비숍', job: '비숍', championGrade: 'SS', levelGain: 32, start: { level: 230 }, end: { level: 262 } },
    { name: '데모히어로', job: '히어로', championGrade: 'S', levelGain: 41, start: { level: 210 }, end: { level: 251 } },
    { name: '데모아델', job: '아델', championGrade: 'A', levelGain: 60, start: { level: 200 }, end: { level: 260 } },
  ],
};

export const sampleHistory = {
  year: 2026,
  starforce: { attempts: 1843, success: 702, fail: 1046, destroyed: 95, highestStarReached: 23, highestStarItem: '블랙 하트', mostTriedItem: '아케인셰이드 가더', mostTriedItemAttempts: 412 },
  potential: { rerolls: 5320, gradeUps: 14, rerollsByType: { '잠재능력': 4100, '에디셔널 잠재능력': 1220 }, legendaryReached: ['몽환의 벨트', '거대한 공포'] },
  busiestDay: { date: '2026-08-15', starforceAttempts: 210, potentialRerolls: 640 },
};
