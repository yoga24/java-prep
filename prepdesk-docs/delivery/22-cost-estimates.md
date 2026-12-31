# 22 Infrastructure cost estimates

**These are planning ranges, not quotes.** Provider prices were not looked up. Check current prices before deciding.

## Monthly running cost

| Item | Stage 1: your Mac | Stage 2: small server | Stage 3: about 200 active users |
|---|---|---|---|
| Application and database | $0 | $15 to 40 | $80 to 200 |
| Separate runner | $0 | $10 to 30 | $60 to 200 |
| Backup storage | $0 with your own disk | $1 to 5 | $10 to 30 |
| Domain and certificate | $0 | $1 to 2 | $1 to 2 |
| Email | $0, not used | $0 to 10 | $10 to 20 |
| Monitoring | $0 | $0, self-hosted | $0 to 50 |
| **Total without AI** | **$0** | **$27 to 87** | **$161 to 502** |

Electricity, an external disk and your own time are not included.

## AI, optional

The cost depends on the model price. The formula:

`requests × (input tokens × input price + output tokens × output price)`

| Use in a month | Requests | Tokens in | Tokens out |
|---|---|---|---|
| Light: explanations | 60 | 0.12 million | 0.03 million |
| Normal: explanations and reviews | 250 | 0.75 million | 0.2 million |
| Heavy: with AI interviews | 800 | 4 million | 0.8 million |

**Example with assumed prices** of $3 for a million tokens in and $15 out: light $0.81, normal $5.25, heavy $24. A local model has no fee. The suggested default limit is $5 a month.

## Licences

All recommended components are open source, so there is no licence fee. Points to watch:

| Component | Point |
|---|---|
| PrimeNG, tldraw, TipTap Pro, JointJS+ | Not used. Newer or professional versions can need payment |
| Redis 8 | Not used. Valkey has a simpler licence |
| Docker Desktop | Free for personal use as far as known. Company use can need a subscription: check the current terms |
| Apple developer account | Not needed, because the phone version is a web application |

## Cost of building

| Item | Hours |
|---|---|
| First usable version | 213 to 308 |
| Release 1, complete | 635 to 955 |
| Release 1 content | 415 to 740 |
| All four releases, without content | 1,368 to 2,087 |

Your time is by far the largest cost, which is why the first usable version is small.

## Keeping costs low

1. Stay on the Mac until someone else needs access.
2. Keep one database, with no broker or cache server.
3. Leave monitoring off until there is a problem to find.
4. Cache AI explanations.
5. Remove temporary databases after 15 minutes.
