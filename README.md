# nfc-tap-gifts

Author: Hrutishaa Nanduti

Tap an NTAG213 sticker or keychain and open a private letter, wish, or voice note. The chip stores a short URL. The words stay on this server, and an optional passphrase keeps the page sealed until someone chooses to open it.

```text
phone  --NFC tap-->  NTAG213  --URI record-->  browser
browser  --GET /g/{code}-->  sealed page
browser  --POST open-->  letter, wish, or audio
```

A chat app that previews links only sees the seal. The message is returned by the open request, not by the first GET.

## Run locally

Java 21 is the only requirement. The Maven wrapper downloads the build tool.

```bash
./mvnw spring-boot:run
```

Open http://localhost:8080, create a gift, and use the program page for the URL and NDEF bytes.

The demo profile seeds one sealed note at http://localhost:8080/g/KEEPSAKE. The passphrase is `open-me`.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

`localhost` works for the computer you are typing on. A phone cannot open `localhost` on that computer. Before you write a tag, set `PUBLIC_BASE_URL` to an address the phone can reach:

```bash
PUBLIC_BASE_URL=http://192.168.1.20:8080 ./mvnw spring-boot:run
```

Copy `.env.example` to `.env` if you want a file to source. `.env` is gitignored. The example file has empty placeholders, not real tokens.

Tests:

```bash
./mvnw verify
```

## HTTP API

Create a letter. The response has the tap URL and the NDEF bytes. It does not repeat the message or the passphrase.

```bash
curl -sS -X POST http://localhost:8080/api/gifts \
  -H 'Content-Type: application/json' \
  -d '{
    "recipientName": "Asha",
    "senderName": "R.",
    "title": "When you are home",
    "message": "I saved you the corner slice.",
    "kind": "NOTE",
    "passphrase": "our-table",
    "nfcUid": "04:A1:B2:C3:D4:E5:F6"
  }'
```

`kind` is `NOTE`, `WISH`, or `VOICE`. A letter or wish needs `message`. A voice needs an `http` or `https` `audioUrl` and may also include a caption. `expiresAt` is an ISO-8601 instant, for example `2026-12-31T23:59:00Z`. `nfcUid` is optional 4 to 10 bytes of hex; an NTAG213 UID is 7 bytes. Colons and dashes are accepted.

```bash
curl -sS http://localhost:8080/api/gifts/CODE
curl -sS -X POST http://localhost:8080/api/gifts/CODE/open \
  -H 'Content-Type: application/json' \
  -d '{"passphrase":"our-table"}'
curl -sS -X PATCH http://localhost:8080/api/gifts/CODE/nfc-uid \
  -H 'Content-Type: application/json' \
  -d '{"nfcUid":"04:A1:B2:C3:D4:E5:F6"}'
```

`GET` returns the recipient, the sender, the kind, and whether a passphrase is set. `POST .../open` returns the title, message, and audio URL and counts a reveal. The same gift is available at `/u/{uid}` when a UID was bound. There is no list endpoint.

If `APP_ADMIN_TOKEN` is set, create and bind calls must send `X-Admin-Token`. Leave it blank for a local demo. The form has the same field when the token is configured.

| Status | When |
| --- | --- |
| 400 | Missing message, bad audio URL, bad UID, expiry already past |
| 401 | Wrong passphrase, or admin token required |
| 404 | Unknown code |
| 409 | UID already bound to another gift |
| 410 | The note has expired |

The pages are `GET /` to compose, `GET /g/{code}` for the seal, `POST /g/{code}` to open, and `GET /gifts/{code}/program` for the writer card. Health is `GET /actuator/health`.

## Write the sticker

Use NXP TagWriter or NFC Tools: add one URL record, paste the tap URL, and write it to the NTAG213. Do not put the letter on the chip, and do not lock the tag if you may want to retarget it later.

The sample record for `https://gifts.example/g/KEEPSAKE` is the Well Known URI record

```text
D10119550467696674732E6578616D706C652F672F4B45455053414B45
```

and the Type 2 TLV is

```text
031DD10119550467696674732E6578616D706C652F672F4B45455053414B45FE
```

`0x04` is the `https://` prefix code. The program page and `ndef` object in the create response are the bytes for your actual URL, including whether they fit in 137 bytes. The full writer steps, the capability container `E1 10 12 00`, and a desktop `nfcpy` example are in [docs/ntag213.md](docs/ntag213.md).

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `PUBLIC_BASE_URL` | `http://localhost:8080` | Absolute URL written to the tag |
| `APP_ADMIN_TOKEN` | empty | Required on create and bind when set |
| `DATABASE_URL` | in-memory H2 | JDBC URL |
| `DATABASE_USERNAME` | `sa` | JDBC user |
| `DATABASE_PASSWORD` | empty | JDBC password |
| `BCRYPT_STRENGTH` | `10` | Passphrase hash cost |

Passphrases are stored as BCrypt hashes. Audio URLs must be `http` or `https` with a host and no userinfo. Gift responses send `Cache-Control: no-store` and `X-Robots-Tag: noindex`.

## Docker Compose

Compose starts Postgres 16 and the app. The database password in `docker-compose.yml` is `gifts-local-only` and is for this local stack.

```bash
docker compose up --build
```

Tables are created by Hibernate (`ddl-auto: update`). That is enough for the demo; point a deploy at a managed database and replace the password before anyone else can reach the port.

## Privacy limits

The short code is unguessable enough for a gift, and the passphrase is checked with BCrypt. Neither one is account login, and the UID is not a secret the browser can prove: a phone tap only opens the URL. Anyone who has an unlocked link can open that gift. Set a passphrase when the note should survive a forwarded URL. Put the admin token on before the process is reachable beyond your own machine.

## Layout

```text
src/main/java/dev/hrutishaa/nfctapgifts
  gift/     JPA entity, passphrase rules, short codes, UID binding
  ndef/     NFC Forum URI record and Type 2 TLV
  web/      JSON API and the mobile pages
  config/   public URL, admin token, response headers
```

Stack: Java 21, Spring Boot 4.1, Spring MVC, Thymeleaf, Spring Data JPA, H2 or Postgres, JUnit 5. CI runs `./mvnw verify` on pull requests.
