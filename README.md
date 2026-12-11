# maple-recap

메이플스토리 캐릭터의 1년(1월~12월)을 2D 스토리 리캡으로 보여주는 서비스입니다.
닉네임을 넣으면 본캐와 유니온 챔피언 부캐의 월말 스냅샷을 넥슨 Open API로 모아 리캡 JSON을 돌려줍니다.

## 실행

```bash
export NEXON_API_KEY=발급받은_키   # 키는 코드나 커밋에 넣지 않습니다
./gradlew bootRun
curl "http://localhost:8080/api/recaps/닉네임?year=2026"
```

본인 강화 기록(스타포스, 잠재능력 재설정)은 이용자 본인의 키로만 조회됩니다. 키는 헤더로 받고 저장하지 않습니다.

```bash
curl -X POST "http://localhost:8080/api/history?year=2026" -H "X-Nexon-Api-Key: 본인_키"
```

- `refresh=true`를 붙이면 캐시를 무시하고 다시 모읍니다.
- 개발 단계 키는 하루 1,000회 제한입니다. 리캡 한 번에 캐릭터당 약 80회(본캐 + 부캐 5개면 약 500회)를 씁니다.
- 결과는 H2 파일 DB(`./data`)에 저장됩니다. 지난해 리캡은 30일, 올해 리캡은 12시간 동안 캐시를 씁니다.

## 화면

`./gradlew bootRun` 후 http://localhost:8080 을 열면 리캡이 나옵니다. 인스타그램 스토리처럼 9:16 카드가 자동으로 넘어갑니다.

- 화면 오른쪽을 누르면 다음, 왼쪽은 이전, 꾹 누르면 잠깐 멈춥니다. 키보드는 화살표와 스페이스.
- 전부 2D입니다. 넥슨 캐릭터 이미지에 `action=A02.0~3`(걷기 프레임), `A00.0~2`(서기), `A06`(점프)과 `emotion=E02`(미소), `E09`(환호)를 붙여 도트 애니메이션을 만듭니다.
- `http://localhost:8080/?demo=1` 은 가짜 데이터로 화면만 확인합니다. API 키가 없어도 됩니다.
- `?nickname=닉네임&year=2026` 링크로 바로 조회할 수 있습니다.
- 빌드 도구 없이 HTML, CSS, JavaScript 모듈만 씁니다.

## 구조

| 패키지 | 역할 |
| --- | --- |
| `source` | 넥슨 API 호출 (`MapleDataSource` 인터페이스와 `NexonMapleDataSource` 구현, 초당 호출 제한) |
| `recap` | 스냅샷 날짜 선택(`RecapDates`), 수집(`RecapCollector`), 지표 계산(`RecapAggregator`), 캐시(`RecapService`) |
| `history` | 본인 키로 1년 강화 기록을 하루씩 모아 합산 (`HistoryService`, `HistoryAggregator`) |
| `web` | `GET /api/recaps/{nickname}?year=`, `POST /api/history?year=` 과 오류 응답 |
| `static/js` | `main.js` 스토리 재생, `slides.js` 장면 구성, `sprite.js` 캐릭터 도트 애니메이션, `sample.js` 데모 데이터 |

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
| `ranking` | 10. 종합, 유니온 순위 변화 |
| `POST /api/history` 의 `starforce` | 11. 스타포스 (시도, 성공, 실패, 파괴, 최고 단계) |
| `POST /api/history` 의 `potential` | 12. 큐브와 잠재 (재설정 수, 등급 상승, 레전드리 달성 장비) |
| `POST /api/history` 의 `busiestDay` | 13. 가장 많이 강화한 날 |

강화 기록은 1년을 하루씩 조회해서 개발 단계 키로 730회 이상, 1~3분이 걸립니다.

## 테스트

```bash
./gradlew test
```

테스트는 넥슨 API를 부르지 않고 가짜 데이터로 돌아갑니다.
