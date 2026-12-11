# maple-recap

메이플스토리 캐릭터의 1년(1월~12월)을 3D 리캡으로 보여주는 서비스의 백엔드입니다.
닉네임을 넣으면 본캐와 유니온 챔피언 부캐의 월말 스냅샷을 넥슨 Open API로 모아 리캡 JSON을 돌려줍니다.

## 실행

```bash
export NEXON_API_KEY=발급받은_키   # 키는 코드나 커밋에 넣지 않습니다
./gradlew bootRun
curl "http://localhost:8080/api/recaps/닉네임?year=2026"
```

- `refresh=true`를 붙이면 캐시를 무시하고 다시 모읍니다.
- 개발 단계 키는 하루 1,000회 제한입니다. 리캡 한 번에 캐릭터당 약 80회(본캐 + 부캐 5개면 약 500회)를 씁니다.
- 결과는 H2 파일 DB(`./data`)에 저장됩니다. 지난해 리캡은 30일, 올해 리캡은 12시간 동안 캐시를 씁니다.

## 구조

| 패키지 | 역할 |
| --- | --- |
| `source` | 넥슨 API 호출 (`MapleDataSource` 인터페이스와 `NexonMapleDataSource` 구현, 초당 호출 제한) |
| `recap` | 스냅샷 날짜 선택(`RecapDates`), 수집(`RecapCollector`), 지표 계산(`RecapAggregator`), 캐시(`RecapService`) |
| `web` | `GET /api/recaps/{nickname}?year=` 과 오류 응답 |

## 응답에 담기는 리캡 장면

| 필드 | 장면 |
| --- | --- |
| `main.start`, `main.end` | 1. 올해의 나 |
| `main.monthly` | 2. 성장 곡선 |
| `main.bestMonth` | 3. 가장 많이 성장한 달 |
| `main.combatPowerGain`, `combatPowerGainRate` | 4. 전투력 상승 |
| `main.equipmentChanged`, `starforceGain` | 5. 장비 변천사 |
| `main.arcaneSymbolGain`, `authenticSymbolGain`, `hexaCoreGain` | 6. 심볼과 HEXA |
| `union` | 7. 유니온 |
| `champions` | 8. 유니온 챔피언 |
| `main.dojangBestFloor`, `dojangBestFloorMonth` | 9. 무릉도장 |

랭킹(장면 10)과 스타포스, 큐브 기록(장면 11~13)은 다음 단계에서 추가합니다.

## 테스트

```bash
./gradlew test
```

테스트는 넥슨 API를 부르지 않고 가짜 데이터로 돌아갑니다.
