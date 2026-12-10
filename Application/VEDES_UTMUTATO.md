# Védés útmutató: számozott kommentek

A kódban minden függvényhez, komponenshez van egy `[Funkció N]` formátumú komment. Az N a folyamat sorrendje.

## Keresés

1. Shift kétszer (Search Everywhere), majd a **Text** fülre váltás (Tab). Az All fülön a szövegtalálatok csak a lista alján jelennek meg.
2. Írd be a kulcsot nyitó szögletes zárójellel, pl. `[Splash Screen` vagy `[Login`. Így csak a védés-kommentek jönnek fel.
3. Egy konkrét lépéshez: `[Login 16]`. A számok a folyamat sorrendjét adják.
4. Tartalék: Ctrl+Shift+F (Find in Files) ugyanezzel a kulccsal.

## Endpointok

| Funkció | Endpoint |
|---|---|
| Auto Login | `POST /auth/local/refresh` |
| Login | `POST /auth/local/signin` |
| Register | `POST /auth/local/signup` (multipart) |
| Reset Password | `POST /auth/reset-password-via-email` |
| Home Screen | `GET /habit`, `GET /schedule/day?date=` |
| Add Habit | `GET /habit/categories`, `POST /habit` |
| Create Schedule | `GET /habit`, `POST /schedule/custom`, `POST /schedule/recurring`, `POST /schedule/recurring/weekdays` |
| Schedule Details | `GET /schedule/{id}` |
| Edit Notes, Edit Schedule | `PATCH /schedule/{id}` |
| Add Progress | `POST /progress` |
| Delete Schedule | `DELETE /schedule/{id}` |
| Profile | `GET /profile`, `GET /habit/user/{userId}` |
| Logout | `POST /auth/local/logout` |
| Edit Profile | `GET /profile`, `PATCH /profile`, `POST /profile/upload-profile-image` (multipart) |

## Lépések funkciónként

### Splash Screen  (`[Splash Screen`, 20 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `Manifest` | A MainActivity témája Theme.App.Starting: az Android ezt rajzolja ki azonnal indításkor (rendszer splash), még mielőtt a saját kódunk lefutna. |
| 2 | `themes` | A splash téma (szülő: Theme.SplashScreen): háttérszín, ikon, és az a téma, amire a splash után váltunk (postSplashScreenTheme). |
| 3 | `colors` | A splash háttérszíne; ugyanezt használja az animált Compose splash is, így nincs színugrás a két képernyő között. |
| 4 | `MainActivity.kt` | installSplashScreen() kötelezően a super.onCreate ELŐTT fut: ez köti be a splash könyvtárat (API 31 alatt is ugyanúgy néz ki). |
| 5 | `MainActivity.kt` | A rendszer splash csak az első képkockáig marad; a tényleges töltést már az animált Compose splash mutatja. |
| 6 | `MainActivity.kt` | Kilépő animáció: a rendszer splash 500 ms alatt elhalványul (alpha 1 -> 0); a végén a remove() kötelező, különben bent maradna a view-hierarchiában. |
| 7 | `MainActivity.kt` | Compose state: amíg true, az animált splash látszik. Ha false lesz, a Crossfade átvált a navigációra. |
| 8 | `MainActivity.kt` | Az animált splash alján látható állapotüzenet; az auto-login eredménye frissíti. |
| 9 | `MainActivity.kt` | Csak hidegindításkor fut a töltés; képernyőforgatásnál (újraépülő Activity) nincs új splash és nincs új token-frissítés. |
| 10 | `MainActivity.kt` | Minimális megjelenítési idő (2,8 mp) az auto-login ellenőrzéssel párhuzamosan: az animáció így mindig végigfut (lásd: Auto Login). |
| 11 | `MainActivity.kt` | Az UI belépési pontja: a Compose tartalom a Lab1Theme-be csomagolva. |
| 12 | `MainActivity.kt` | Amíg isLoading igaz: AnimatedSplash, utána 500 ms-os átúsztatással az AppNavGraph. A navigáció így csak az auto-login után indul, és a kezdő képernyő a friss session alapján dől el. |
| 13 | `SplashScreen.kt` | Az animált splash: logó, cím, alcím és állapotüzenet. Animatable értékekkel (belépő animáció) és végtelen pulzálással. |
| 14 | `SplashScreen.kt` | Az animációs értékek (skála, átlátszóság, oszlopok haladása, cím, alcím). Az Animatable korutinból léptethető, ezért a LaunchedEffect-ben vezéreljük. |
| 15 | `SplashScreen.kt` | Végtelen, finom pulzálás a logón: jelzi, hogy az app dolgozik, amíg az ellenőrzés fut. |
| 16 | `SplashScreen.kt` | Az animáció forgatókönyve időrendben: logó beúszik és rugózik, az oszlopok kinőnek, majd a cím, végül az alcím jelenik meg. |
| 17 | `SplashScreen.kt` | A logó rajzolása Canvas-szal; a graphicsLayer skálázza és halványítja, így az animáció nem komponál újra, csak rajzol. |
| 18 | `SplashScreen.kt` | A logó rajza: hatszög + 3 növekvő oszlop + trendvonal. A progress (0..1) vezérli, hogy mennyi látszik belőle. |
| 19 | `SplashScreen.kt` | A Progr3SS cím: az AnnotatedString-gel a 3-as kiemelt színt kap; felcsúszva és halványodva jelenik meg. |
| 20 | `SplashScreen.kt` | Alul végtelen folyamatjelző és az állapotüzenet (pl. Üdv újra, Név!); ez az auto-login eredménye. |

### Auto Login  (`[Auto Login`, 11 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `MainActivity.kt` | Auto-login: ha van mentett session, a refresh tokennel új tokeneket kérünk. Bármilyen hiba esetén a session törlődik, és a Login képernyő jön. |
| 2 | `MainActivity.kt` | Nincs mentett access token: nincs mit ellenőrizni, a felhasználó a Login képernyőre kerül. |
| 3 | `utils/SessionManager.kt` | A mentett refresh token olvasása SharedPreferences-ből: ezzel kérünk új tokent. |
| 4 | `MainActivity.kt` | Hívás: AuthRepository.refreshTokens -> POST /auth/local/refresh. |
| 5 | `network/AuthRepository.kt` | A refresh tokent Bearer <token> formában tesszük az Authorization fejlécbe. A bodyOrThrow hibás válaszból kivételt dob, a runCatching Result-ba csomagolja. |
| 6 | `network/AuthApi.kt` | ENDPOINT: POST /auth/local/refresh. Az Authorization fejlécet kézzel adjuk meg (refresh token). Válasz: {accessToken, refreshToken}. |
| 7 | `network/RetrofitClient.kt` | Ha a kérésnek már van Authorization fejléce (mint a refresh hívásnál), az interceptor nem írja felül, így a lejárt access token nem kerül a refresh kérésbe. |
| 8 | `MainActivity.kt` | Siker: az új tokenek mentése (a felhasználó adatai maradnak). Innentől minden kérés az új access tokennel megy. |
| 9 | `utils/SessionManager.kt` | Csak a két tokent írja felül a SharedPreferences-ben. |
| 10 | `MainActivity.kt` | Hiba (lejárt vagy érvénytelen refresh token, nincs hálózat): a session törlődik, így a NavGraph a Login képernyőt választja. |
| 11 | `NavGraph.kt` | Itt dől el a kezdő képernyő: van token -> MainGraph (Home), különben Login. Ez az auto-login (remember me) lényege. |

### Login  (`[Login`, 32 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A Login útvonal: a képernyő három eseményt jelez felfelé (siker, regisztráció, elfelejtett jelszó), a navigációt a NavGraph végzi. A képernyő nem ismeri a NavController-t. |
| 2 | `LoginScreen.kt` | A Login képernyő: csak állapotot olvas a ViewModel-ből és eseményeket ad vissza (állapot lefelé, események felfelé). |
| 3 | `LoginScreen.kt` | A képernyő teljes állapota egy immutable objektumban: mezők, töltés, hiba, sikeres belépés. |
| 4 | `LoginScreen.kt` | A ViewModel túléli a konfigurációváltást; ő hívja a repository-t és tárolja az UI állapotot. |
| 5 | `LoginScreen.kt` | Privát módosítható StateFlow + publikus csak olvasható uiState: az UI nem írhatja közvetlenül az állapotot. |
| 6 | `LoginScreen.kt` | A StateFlow gyűjtése életciklus-tudatosan: csak akkor frissít, ha a képernyő látható. |
| 7 | `LoginScreen.kt` | Email mező: gépeléskor az onEmailChange frissíti az állapotot; töltés közben le van tiltva. |
| 8 | `LoginScreen.kt` | Új email érték az állapotba, a korábbi hibaüzenet törlődik. |
| 9 | `LoginScreen.kt` | Jelszó mező (PasswordVisualTransformation: pontokkal takarja a bevitelt). |
| 10 | `LoginScreen.kt` | Új jelszó érték az állapotba, a korábbi hibaüzenet törlődik. |
| 11 | `LoginScreen.kt` | Belépés gomb: viewModel.login(); töltés alatt le van tiltva (dupla küldés ellen), a körforgó jelzi a folyamatot. |
| 12 | `LoginScreen.kt` | A belépés menete: validálás, töltés indítása, hálózati hívás korutinban, siker vagy hiba kezelése. |
| 13 | `LoginScreen.kt` | Kliens oldali validálás a hálózati hívás előtt; hibánál toast jelenik meg és nem megy kérés. |
| 14 | `LoginScreen.kt` | Szabályok: nem üres email, érvényes email formátum (Patterns.EMAIL_ADDRESS), jelszó legalább 6 karakter. A visszatérés a hibaüzenet vagy null. |
| 15 | `LoginScreen.kt` | Védelem a dupla kattintás ellen: töltés közben nem indul új kérés. |
| 16 | `LoginScreen.kt` | Korutin a ViewModel életciklusához kötve: a hálózati hívás nem blokkolja az UI-t, és a ViewModel megszűnésekor leáll. |
| 17 | `LoginScreen.kt` | Hívás: AuthRepository.login -> AuthApi.signIn -> POST /auth/local/signin. |
| 18 | `network/AuthRepository.kt` | Összeállítja a LoginRequest-et, hívja az API-t, a választ a requireBody Result-tá alakítja (siker vagy olvasható hibaüzenet). |
| 19 | `network/AuthApi.kt` | ENDPOINT: POST /auth/local/signin. Body: {email, password}. Válasz: {message, user, tokens}. |
| 20 | `network/models/ApiModels.kt` | A küldött JSON: email + jelszó. A @Serializable miatt a kotlinx.serialization automatikusan JSON-né alakítja. |
| 21 | `network/AuthRepository.kt` | Sikeres válasznál a body, különben a szerver hibaüzenete (ApiError.message) kivételként, amit a runCatching Result.failure-ré alakít. |
| 22 | `network/models/ApiModels.kt` | A szerver válasza belépésnél és regisztrációnál: üzenet, felhasználó és tokenek. Az accessToken/refreshToken tulajdonságok a beágyazott tokens-ből olvasnak. |
| 23 | `LoginScreen.kt` | Siker: a session mentése, majd isLoggedIn = true. Az UI ebből tudja, hogy tovább kell lépni. |
| 24 | `LoginScreen.kt` | Tokenek és felhasználói adatok mentése a SessionManager-be: ebből tud később az app auto-login-olni. |
| 25 | `LoginScreen.kt` | A válaszból kiszedi a tokeneket, a user id-t, az emailt és a felhasználónevet, és átadja a SessionManager-nek. |
| 26 | `utils/SessionManager.kt` | Az összes session adat (tokenek, user id, email, név) elmentése SharedPreferences-be. |
| 27 | `LoginScreen.kt` | Mellékhatás (toast + navigáció) LaunchedEffect-ben, nem a kompozícióban: egyszer fut, amikor az isLoggedIn igazra vált. |
| 28 | `NavGraph.kt` | Belépés után a MainGraph-ra navigálunk, és a Login kikerül a back stack-ből (popUpTo inclusive), így a Vissza gomb nem viszi vissza a belépő képernyőre. |
| 29 | `LoginScreen.kt` | Hiba: a töltés vége, és a szerver üzenete az állapotba kerül. |
| 30 | `LoginScreen.kt` | Hibaüzenet megjelenítése toast-tal, amikor az error mező megváltozik. |
| 31 | `LoginScreen.kt` | Elfelejtett jelszó: a Reset Password képernyőre visz. |
| 32 | `LoginScreen.kt` | Regisztráció: a Register képernyőre visz. |

### Register  (`[Register`, 24 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A Register útvonal; siker esetén a MainGraph-ra lépünk, és a Login is kikerül a back stack-ből. |
| 2 | `RegisterScreen.kt` | A Register képernyő: felhasználónév, email, jelszó és jelszó-megerősítés. Állapotot olvas, eseményt jelez. |
| 3 | `RegisterScreen.kt` | A képernyő állapota: mezők, töltés, hiba, sikeres regisztráció. |
| 4 | `RegisterScreen.kt` | A két jelszó eltér-e (csak ha a megerősítő mező már nem üres). Ez adja a piros keretet és a hibaszöveget. |
| 5 | `RegisterScreen.kt` | A ViewModel: mezők kezelése, validálás, a regisztrációs hívás. |
| 6 | `RegisterScreen.kt` | Az állapot életciklus-tudatos gyűjtése. |
| 7 | `RegisterScreen.kt` | Felhasználónév változás. |
| 8 | `RegisterScreen.kt` | Email változás. |
| 9 | `RegisterScreen.kt` | Jelszó változás. |
| 10 | `RegisterScreen.kt` | Jelszó-megerősítés változás; közben a passwordMismatch azonnal újraszámolódik. |
| 11 | `RegisterScreen.kt` | Jelszó mező: eltérés esetén piros keret (isError). |
| 12 | `RegisterScreen.kt` | Megerősítő mező: eltérés esetén piros keret és a hibaszöveg a mező alatt (supportingText). |
| 13 | `RegisterScreen.kt` | Regisztráció gomb: viewModel.register(); töltés alatt tiltva. |
| 14 | `RegisterScreen.kt` | A regisztráció menete: validálás, töltés indítása, hálózati hívás, siker vagy hiba. |
| 15 | `RegisterScreen.kt` | Kliens oldali validálás a küldés előtt; hibánál toast, nincs kérés. |
| 16 | `RegisterScreen.kt` | Szabályok: nem üres név és email, érvényes email, jelszó legalább 6 karakter, a két jelszó egyezik. |
| 17 | `RegisterScreen.kt` | Hívás: AuthRepository.register -> AuthApi.signUp -> POST /auth/local/signup. |
| 18 | `network/AuthRepository.kt` | A mezők text/plain RequestBody-vá alakulnak, a profilkép (opcionális) fájl-részként megy. Multipart kérés. |
| 19 | `network/AuthApi.kt` | ENDPOINT: POST /auth/local/signup (multipart/form-data): username, email, password, opcionális profileImage fájl. Válasz: {message, user, tokens}. |
| 20 | `RegisterScreen.kt` | Siker: a signup is session-t ad vissza, ezért a regisztráció után rögtön be vagyunk lépve. |
| 21 | `RegisterScreen.kt` | Tokenek és felhasználó mentése a SessionManager-be (ugyanaz, mint belépésnél). |
| 22 | `RegisterScreen.kt` | Siker után toast, majd az onRegisterSuccess hívás: a NavGraph a Home felé navigál. |
| 23 | `NavGraph.kt` | A regisztráció utáni navigáció: MainGraph, a Login kikerül a back stack-ből. |
| 24 | `RegisterScreen.kt` | Hibaüzenet toast-ban (pl. a szerver visszautasítja a már létező emailt). |

### Reset Password  (`[Reset Password`, 12 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A Reset Password útvonal; a Login képernyő Elfelejtett jelszó gombja nyitja meg. |
| 2 | `ResetPasswordScreen.kt` | Email megadása, majd a backend új jelszót generál és emailben elküldi. |
| 3 | `ResetPasswordScreen.kt` | Állapot: email, töltés, hiba, isSent (elküldte-e a kérést). |
| 4 | `ResetPasswordScreen.kt` | A ViewModel: email kezelés, validálás, hívás. |
| 5 | `ResetPasswordScreen.kt` | Email változás. |
| 6 | `ResetPasswordScreen.kt` | Új jelszó kérése gomb. |
| 7 | `ResetPasswordScreen.kt` | Validálás (email formátum), majd a hívás indítása. |
| 8 | `ResetPasswordScreen.kt` | Hívás: AuthRepository.resetPassword -> POST /auth/reset-password-via-email. |
| 9 | `network/AuthRepository.kt` | Elküldi az emailt; a válasz tartalma nem kell, csak a siker (requireSuccess). |
| 10 | `network/AuthApi.kt` | ENDPOINT: POST /auth/reset-password-via-email. Body: {email}. A backend új jelszót generál és a Mailjet-en keresztül emailben elküldi. |
| 11 | `ResetPasswordScreen.kt` | Siker: isSent = true, a képernyő a visszaigazoló szöveget mutatja. |
| 12 | `ResetPasswordScreen.kt` | Két állapot: kérés elküldve (visszaigazolás + vissza a belépéshez) vagy az email megadása. |

### Home Screen  (`[Home Screen`, 25 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A Home útvonal: belépés vagy auto-login után ez az első képernyő. Négy eseményt jelez felfelé. |
| 2 | `HomeScreen.kt` | A Home képernyő: mai schedule-ok és habitek egy görgethető listában. |
| 3 | `HomeScreen.kt` | Állapot: mai nap, töltés, schedule-ok, habitek, hiba. |
| 4 | `HomeScreen.kt` | A ViewModel tölti be párhuzamosan a mai schedule-okat és a habiteket. |
| 5 | `HomeScreen.kt` | Minden megjelenéskor újratölt (visszalépés, mentés utáni újraépítés), így mindig friss az adat. |
| 6 | `HomeScreen.kt` | A mai nap betöltése: dátum, töltés jelzése, két párhuzamos hívás, eredmények összefésülése. |
| 7 | `HomeScreen.kt` | Két hívás párhuzamosan (async): a habitek és a mai schedule-ok. A két await után frissül az állapot. |
| 8 | `network/HabitRepository.kt` | Az összes habit lekérése. |
| 9 | `network/ApiService.kt` | ENDPOINT: GET /habit. A bejelentkezett felhasználó összes habitje. |
| 10 | `utils/DateTimeUtils.kt` | A mai dátum yyyy-MM-dd formában: ezt kapja a schedule lekérdezés. |
| 11 | `network/ScheduleRepository.kt` | Egy nap schedule-jainak lekérése. |
| 12 | `network/ApiService.kt` | ENDPOINT: GET /schedule/day?date=YYYY-MM-DD. A megadott nap schedule-jai, beágyazott habittel. |
| 13 | `HomeScreen.kt` | Napszak szerinti rendezés: az ISO időbélyeg szövegként is időrendben van. |
| 14 | `HomeScreen.kt` | Görgethető lista; csak a látható elemeket komponálja (hatékony). |
| 15 | `HomeScreen.kt` | Kézi frissítés: újra lefuttatja a betöltést. |
| 16 | `HomeScreen.kt` | Home Log out gomb: a session törlése, majd az onLogout navigál a Login képernyőre. |
| 17 | `HomeScreen.kt` | Kijelentkezés a Home-ról: csak a helyi session törlődik (a Profile menüben van a szerveres kijelentkezés). |
| 18 | `HomeScreen.kt` | Add habit: az AddHabit képernyőre visz. |
| 19 | `HomeScreen.kt` | New schedule: a CreateSchedule képernyőre visz. |
| 20 | `HomeScreen.kt` | A kulcs egyedi az egész listában (schedule- előtag), különben a schedule és a habit azonos id-ja összeomlást okozna. |
| 21 | `HomeScreen.kt` | Egy mai schedule kártyája: idő, időtartam, habit neve, kategória, jegyzet és státusz. Koppintásra megnyílik a részletek képernyő. |
| 22 | `HomeScreen.kt` | Státusz jelzés: teljesítve (jelölőnégyzet), egyébként még nem teljesített (üres kör). |
| 23 | `HomeScreen.kt` | Egy habit kártyája: név, kategória, cél. |
| 24 | `NavGraph.kt` | Schedule kártyára koppintás: a ScheduleDetails útvonalra lépünk a schedule azonosítójával. |
| 25 | `NavGraph.kt` | Home Log out után a Login-ra navigálunk, és az egész MainGraph kikerül a back stack-ből (a Vissza gomb ne vigyen vissza). |

### Add Habit  (`[Add Habit`, 23 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | Az AddHabit útvonal (a Home és a Profile is megnyitja). Mentés után a Home újraépül, hogy betöltse az új habitet. |
| 2 | `AddHabitScreen.kt` | Habit létrehozó űrlap: név, leírás, cél, kategória. |
| 3 | `AddHabitScreen.kt` | Állapot: mezők, kategóriák, kiválasztott kategória, töltés/mentés jelzők, hiba. |
| 4 | `AddHabitScreen.kt` | A ViewModel tölti be a kategóriákat és menti a habitet. |
| 5 | `AddHabitScreen.kt` | A ViewModel létrejöttekor azonnal betöltődnek a kategóriák. |
| 6 | `AddHabitScreen.kt` | A kategóriák betöltése; az első lesz alapból kiválasztva. |
| 7 | `AddHabitScreen.kt` | Hívás: HabitRepository.getCategories -> GET /habit/categories. |
| 8 | `network/HabitRepository.kt` | A habit kategóriák lekérése. |
| 9 | `network/ApiService.kt` | ENDPOINT: GET /habit/categories. A 7 kategória: id, név, iconUrl. |
| 10 | `AddHabitScreen.kt` | Név változás. |
| 11 | `AddHabitScreen.kt` | Leírás változás (opcionális mező). |
| 12 | `AddHabitScreen.kt` | Cél változás. |
| 13 | `AddHabitScreen.kt` | Kategória kiválasztása a chipek közül. |
| 14 | `AddHabitScreen.kt` | Kategória ikon: a backend iconUrl-je (SVG); az ImageUrls az emulátorból elérhető címre alakítja, az AppImageLoader SVG-támogatással tölti be. |
| 15 | `AddHabitScreen.kt` | Create habit gomb: mentés közben és a kategóriák betöltése alatt tiltva. |
| 16 | `AddHabitScreen.kt` | Mentés menete: validálás (név, kategória, cél kötelező), hívás, siker vagy hiba. |
| 17 | `AddHabitScreen.kt` | Hívás: HabitRepository.createHabit -> POST /habit. |
| 18 | `network/HabitRepository.kt` | CreateHabitRequest összeállítása; az üres leírás null-ként megy. |
| 19 | `network/ApiService.kt` | ENDPOINT: POST /habit. Body: {name, description?, categoryId, goal}. Válasz: az új habit. |
| 20 | `network/models/HabitAndScheduleModels.kt` | A habit létrehozás JSON törzse. |
| 21 | `AddHabitScreen.kt` | Mentés után toast, majd onSaved: a NavGraph a Home-ra navigál. |
| 22 | `NavGraph.kt` | Mentés után: a Home kikerül a back stack-ből és újra létrejön, így újratölti az adatot. |
| 23 | `AddHabitScreen.kt` | Schedule an existing habit: a CreateSchedule képernyőre visz. |

### Create Schedule  (`[Create Schedule`, 43 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A CreateSchedule útvonal; mentés után a Home újraépül és megmutatja az új schedule-t, ha a mai napra esik. |
| 2 | `CreateScheduleScreen.kt` | Schedule létrehozó űrlap: habit, dátum, idő, időtartam, ismétlés, jegyzet. |
| 3 | `CreateScheduleScreen.kt` | Állapot: választott habit, dátum, idő, időtartam, ismétlés (és custom napok), jegyzet, jelzők. |
| 4 | `CreateScheduleScreen.kt` | A ViewModel tölti a habiteket, tárolja az űrlapot és küldi a megfelelő végpontra. |
| 5 | `CreateScheduleScreen.kt` | Megnyitáskor betölti a habiteket (az új habit is látszik, ha közben létrehoztad). |
| 6 | `CreateScheduleScreen.kt` | A habitek betöltése; az első lesz alapból kiválasztva. |
| 7 | `CreateScheduleScreen.kt` | Hívás: HabitRepository.getHabits -> GET /habit. |
| 8 | `CreateScheduleScreen.kt` | Habit választó chipek. |
| 9 | `CreateScheduleScreen.kt` | A kiválasztott habit azonosítójának mentése. |
| 10 | `CreateScheduleScreen.kt` | Dátum gomb: a rendszer DatePickerDialog-ját nyitja meg. |
| 11 | `CreateScheduleScreen.kt` | A platform DatePickerDialog-ja; a választott napot yyyy-MM-dd szövegként adja vissza. |
| 12 | `CreateScheduleScreen.kt` | A választott dátum mentése az állapotba. |
| 13 | `CreateScheduleScreen.kt` | Kezdési idő gomb: a rendszer TimePickerDialog-ját nyitja meg. |
| 14 | `CreateScheduleScreen.kt` | A platform TimePickerDialog-ja 24 órás formátumban; HH:mm szöveget ad vissza. Az Edit Schedule is használja. |
| 15 | `CreateScheduleScreen.kt` | A kezdési idő mentése az állapotba. |
| 16 | `CreateScheduleScreen.kt` | Időtartam: csak számjegyeket enged be. |
| 17 | `CreateScheduleScreen.kt` | Párok: a backendnek küldött érték és a megjelenített felirat (none = Once, daily, weekdays, weekends, custom). |
| 18 | `CreateScheduleScreen.kt` | Ismétlés chipek: egyszeri, napi, hétköznapi, hétvégi vagy egyedi napok. |
| 19 | `CreateScheduleScreen.kt` | Az ismétlési minta mentése; ez dönti el, melyik végpont hívódik. |
| 20 | `CreateScheduleScreen.kt` | Custom ismétlésnél megjelennek a napok chipjei és a hetek száma. |
| 21 | `CreateScheduleScreen.kt` | A napok: 1 = hétfő ... 7 = vasárnap (a backend ezt a számozást várja). |
| 22 | `CreateScheduleScreen.kt` | Egy nap be- vagy kikapcsolása a kiválasztott napok között. |
| 23 | `CreateScheduleScreen.kt` | A hetek száma (csak számjegy). |
| 24 | `CreateScheduleScreen.kt` | Jegyzet változás (opcionális). |
| 25 | `CreateScheduleScreen.kt` | Cancel gomb: elveti az űrlapot, vissza az előző képernyőre. |
| 26 | `CreateScheduleScreen.kt` | Create schedule gomb: a mentés indítása. |
| 27 | `CreateScheduleScreen.kt` | A mentés menete: validálás, ISO időbélyegek, végpont kiválasztása az ismétlés alapján, hívás. |
| 28 | `CreateScheduleScreen.kt` | Validálás: habit, dátum, kezdési idő, pozitív időtartam, custom esetén legalább egy nap és pozitív hetek száma. |
| 29 | `CreateScheduleScreen.kt` | A helyi dátum+idő UTC ISO szöveggé alakítása (ezt várja a backend); a végidő = kezdés + időtartam. |
| 30 | `utils/DateTimeUtils.kt` | Helyi időzóna szerinti dátum+idő -> UTC ISO szöveg (yyyy-MM-ddTHH:mm:ss.SSSZ). |
| 31 | `utils/DateTimeUtils.kt` | Egy ISO időbélyeghez perceket ad: így kapjuk a végidőt (kezdés + időtartam). |
| 32 | `CreateScheduleScreen.kt` | Végpont választás az ismétlés szerint: none -> custom, custom -> weekdays, minden más -> recurring. |
| 33 | `CreateScheduleScreen.kt` | Egyszeri schedule: POST /schedule/custom. |
| 34 | `network/ScheduleRepository.kt` | Egyszeri schedule létrehozása (CreateCustomScheduleRequest). |
| 35 | `network/ApiService.kt` | ENDPOINT: POST /schedule/custom. Body: {habitId, date, start_time, end_time, duration_minutes, ...}. Válasz: egy schedule. |
| 36 | `CreateScheduleScreen.kt` | Egyedi napok: POST /schedule/recurring/weekdays. |
| 37 | `network/ScheduleRepository.kt` | Meghatározott napokra ismétlődő schedule-ok (daysOfWeek + numberOfWeeks). |
| 38 | `network/ApiService.kt` | ENDPOINT: POST /schedule/recurring/weekdays. Body: {habitId, start_time, daysOfWeek[1..7], numberOfWeeks, ...}. Válasz: schedule-ok listája. |
| 39 | `CreateScheduleScreen.kt` | Napi, hétköznapi vagy hétvégi ismétlés: POST /schedule/recurring. |
| 40 | `network/ScheduleRepository.kt` | Ismétlődő schedule-ok (repeatPattern + repeatDays = 30 nap). |
| 41 | `network/ApiService.kt` | ENDPOINT: POST /schedule/recurring. Body: {habitId, start_time, repeatPattern, repeatDays, ...}. Válasz: schedule-ok listája. |
| 42 | `CreateScheduleScreen.kt` | Mentés után toast, majd onSaved: a NavGraph a Home-ra navigál. |
| 43 | `NavGraph.kt` | Add another habit: az AddHabit képernyőre visz. |

### Schedule Details  (`[Schedule Details`, 15 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A ScheduleDetails útvonal: a toRoute() típusbiztosan kiolvassa a scheduleId argumentumot. |
| 2 | `Routes.kt` | Típusbiztos útvonal argumentummal: a data class mezője lesz az útvonal paramétere. |
| 3 | `ScheduleDetailsScreen.kt` | A schedule részletei: habit, időpont, státusz, haladás, jegyzet, aktivitások és műveletek. |
| 4 | `ScheduleDetailsScreen.kt` | Állapot: a betöltött schedule, töltés/foglaltság jelzők, hiba, törölve-e. |
| 5 | `ScheduleDetailsScreen.kt` | A ViewModel: betöltés, jegyzet mentés, haladás rögzítés, törlés. |
| 6 | `ScheduleDetailsScreen.kt` | Minden megnyitáskor újratölt, így szerkesztés után is friss az adat. |
| 7 | `ScheduleDetailsScreen.kt` | A schedule betöltése azonosító alapján. |
| 8 | `ScheduleDetailsScreen.kt` | Hívás: ScheduleRepository.getScheduleById -> GET /schedule/{id}. |
| 9 | `network/ScheduleRepository.kt` | Egy schedule lekérése azonosító alapján. |
| 10 | `network/ApiService.kt` | ENDPOINT: GET /schedule/{id}. Válasz: schedule habittel, résztvevőkkel és a haladás-bejegyzésekkel (progress). |
| 11 | `ScheduleDetailsScreen.kt` | Teljesítettség 0..1: kész státusz vagy kész haladás esetén 1, egyébként a rögzített idők összege az időtartamhoz képest. |
| 12 | `ScheduleDetailsScreen.kt` | Fő kártya: habit adatai, időpont, státusz, időtartam és a haladásjelző sáv. |
| 13 | `ScheduleDetailsScreen.kt` | Recent Activity: a legutóbbi 5 haladás-bejegyzés (befejezve vagy rögzítve, dátum, jegyzet, idő). |
| 14 | `ScheduleDetailsScreen.kt` | Egy cím-érték sor a részletek kártyán. |
| 15 | `ScheduleDetailsScreen.kt` | Edit schedule gomb: az EditSchedule képernyőre visz. |

### Edit Notes  (`[Edit Notes`, 8 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `ScheduleDetailsScreen.kt` | Notes kártya: szerkesztő módba váltva módosítható, a Save menti a szerverre. |
| 2 | `ScheduleDetailsScreen.kt` | Edit Notes: szerkesztő módba lép, a vázlat a jelenlegi jegyzettel indul. |
| 3 | `ScheduleDetailsScreen.kt` | Save: elmenti a jegyzetet, siker után kilép a szerkesztő módból. |
| 4 | `ScheduleDetailsScreen.kt` | A jegyzet mentése: csak a notes mezőt küldi, siker után újratölti a schedule-t. |
| 5 | `ScheduleDetailsScreen.kt` | Hívás: ScheduleRepository.updateSchedule -> PATCH /schedule/{id}. |
| 6 | `network/ScheduleRepository.kt` | Részleges módosítás: a küldött mezők változnak (jegyzet, idők, státusz). |
| 7 | `network/ApiService.kt` | ENDPOINT: PATCH /schedule/{id}. Csak a megadott mezők módosulnak. Válasz: a frissített schedule. |
| 8 | `network/models/SpecModels.kt` | A módosítás JSON-ja: minden mező opcionális, a null mezők kimaradnak (explicitNulls = false). |

### Add Progress  (`[Add Progress`, 8 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `ScheduleDetailsScreen.kt` | Add progress gomb: megnyitja a haladás párbeszédablakot. |
| 2 | `ScheduleDetailsScreen.kt` | Párbeszédablak: rögzített idő (perc), opcionális jegyzet, kész-e jelölőnégyzet. |
| 3 | `ScheduleDetailsScreen.kt` | Save: a ViewModel elküldi a haladást. |
| 4 | `ScheduleDetailsScreen.kt` | Haladás rögzítése a mai dátummal, siker után újratölti a schedule-t (progress sáv, aktivitások). |
| 5 | `ScheduleDetailsScreen.kt` | Hívás: ScheduleRepository.createProgress -> POST /progress. |
| 6 | `network/ScheduleRepository.kt` | Haladás létrehozása egy schedule-hoz. |
| 7 | `network/ApiService.kt` | ENDPOINT: POST /progress. Body: {scheduleId, date, logged_time?, notes?, is_completed}. Válasz: a bejegyzés. |
| 8 | `network/models/SpecModels.kt` | A haladás JSON törzse. |

### Delete Schedule  (`[Delete Schedule`, 10 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `ScheduleDetailsScreen.kt` | Az opciók menü (három pont) Delete eleme: megnyitja a megerősítő ablakot. |
| 2 | `ScheduleDetailsScreen.kt` | Megerősítő párbeszédablak: a törlés nem visszavonható, ezért rákérdez. |
| 3 | `ScheduleDetailsScreen.kt` | Delete megerősítve: indul a törlés. |
| 4 | `ScheduleDetailsScreen.kt` | A törlés menete: hívás, siker esetén isDeleted = true. |
| 5 | `ScheduleDetailsScreen.kt` | Hívás: ScheduleRepository.deleteSchedule -> DELETE /schedule/{id}. |
| 6 | `network/ScheduleRepository.kt` | Törlés; a válasznak nincs törzse (204). |
| 7 | `network/ApiService.kt` | ENDPOINT: DELETE /schedule/{id}. Válasz: 204 No Content. |
| 8 | `network/ApiResponseExt.kt` | Csak a sikert ellenőrzi, törzs nélkül (204-nél a Retrofit body-ja null, ezért nem használható a bodyOrThrow). |
| 9 | `ScheduleDetailsScreen.kt` | Törlés után toast, majd onDeleted: vissza a Home-ra. |
| 10 | `NavGraph.kt` | Törlés után a Home újraépül, így eltűnik belőle a törölt schedule. |

### Edit Schedule  (`[Edit Schedule`, 29 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | Az EditSchedule útvonal: a scheduleId a toRoute()-tal jön; mentés után vissza a részletekhez. |
| 2 | `Routes.kt` | Típusbiztos útvonal a szerkesztő képernyőhöz. |
| 3 | `EditScheduleScreen.kt` | Schedule szerkesztő: kezdés, vég, időtartam, státusz, jegyzet. |
| 4 | `EditScheduleScreen.kt` | Állapot: szerkeszthető mezők (HH:mm idők, időtartam, státusz, jegyzet) és jelzők. |
| 5 | `EditScheduleScreen.kt` | A ViewModel: betöltés, az idő-mezők szinkronja, mentés. |
| 6 | `EditScheduleScreen.kt` | Megnyitáskor betölti a schedule-t. |
| 7 | `EditScheduleScreen.kt` | A schedule betöltése: GET /schedule/{id}, majd az űrlap mezőinek kitöltése. |
| 8 | `EditScheduleScreen.kt` | Csak egyszer tölt: pl. képernyőforgatás ne írja felül a szerkesztés alatt álló értékeket. |
| 9 | `EditScheduleScreen.kt` | Ha nincs end_time, a kezdésből és az időtartamból számoljuk. |
| 10 | `EditScheduleScreen.kt` | HH:mm szöveg -> percek éjfél óta (összehasonlításhoz és számoláshoz). |
| 11 | `EditScheduleScreen.kt` | Kezdés vagy vég változásakor: időtartam = vég - kezdés (ha érvényes). |
| 12 | `EditScheduleScreen.kt` | Időtartam változásakor: vég = kezdés + időtartam (24 órán belül körbefordul). |
| 13 | `EditScheduleScreen.kt` | Start gomb: időválasztó. |
| 14 | `EditScheduleScreen.kt` | Új kezdés: ha a régi vég utánra esik, az időtartam marad és a vég tolódik; egyébként az időtartam számolódik újra. |
| 15 | `EditScheduleScreen.kt` | End gomb: időválasztó. |
| 16 | `EditScheduleScreen.kt` | Új vég: az időtartam = vég - kezdés. |
| 17 | `EditScheduleScreen.kt` | Időtartam mező: gépelés közben a vég automatikusan követi. |
| 18 | `EditScheduleScreen.kt` | Új időtartam (csak számjegy): a vég = kezdés + időtartam. |
| 19 | `EditScheduleScreen.kt` | A választható státuszok: Planned, Skipped, Completed. |
| 20 | `EditScheduleScreen.kt` | Státusz chipek: egyszerre egy választható. |
| 21 | `EditScheduleScreen.kt` | A választott státusz mentése az állapotba. |
| 22 | `EditScheduleScreen.kt` | Jegyzet változás. |
| 23 | `EditScheduleScreen.kt` | Save gomb: a mentés indítása. |
| 24 | `EditScheduleScreen.kt` | A mentés menete: validálás, ISO időbélyegek, PATCH hívás. |
| 25 | `EditScheduleScreen.kt` | Éjfélen átnyúló szakasz: a vég számilag kisebb a kezdésnél, de pontosan kezdés + időtartam. |
| 26 | `EditScheduleScreen.kt` | A helyi idők UTC ISO szöveggé alakítása; éjfél utáni végnél a kezdéshez adjuk az időtartamot. |
| 27 | `EditScheduleScreen.kt` | Hívás: ScheduleRepository.updateSchedule -> PATCH /schedule/{id} (idők, időtartam, státusz, jegyzet). |
| 28 | `EditScheduleScreen.kt` | Mentés után toast, majd onSaved: vissza a részletekhez, ami újratölt. |
| 29 | `NavGraph.kt` | Mentés után egy lépést vissza (a részletek képernyőre). |

### Profile  (`[Profile`, 21 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | A Profile útvonal (alsó sáv). Három eseményt jelez: új habit, profil szerkesztés, kijelentkezés. |
| 2 | `ProfileScreen.kt` | A profil összegzése: avatar, név, email, azonosító, a felhasználó habitjei. |
| 3 | `ProfileScreen.kt` | Állapot: a session adatai, a szerverről jött profil és habitek, jelzők. |
| 4 | `ProfileScreen.kt` | A ViewModel: a profil és a habitek betöltése, kijelentkezés. |
| 5 | `ProfileScreen.kt` | Megnyitáskor frissít, így a profil szerkesztése után is friss az adat. |
| 6 | `ProfileScreen.kt` | Kezdőállapot a SessionManager-ből (azonnal látszik, hálózat nélkül is). |
| 7 | `ProfileScreen.kt` | Először a mentett session adatai látszanak, utána frissül a szerverről. |
| 8 | `ProfileScreen.kt` | Hívás: ProfileRepository.getProfile -> GET /profile (párhuzamosan a habitekkel). |
| 9 | `network/ProfileRepository.kt` | A saját profil lekérése. |
| 10 | `network/ApiService.kt` | ENDPOINT: GET /profile. Válasz: id, email, username, profileImageUrl/Base64, stb. |
| 11 | `ProfileScreen.kt` | Hívás: HabitRepository.getHabitsByUser -> GET /habit/user/{userId} (ha van userId). |
| 12 | `network/HabitRepository.kt` | Egy felhasználó habitjei. |
| 13 | `network/ApiService.kt` | ENDPOINT: GET /habit/user/{userId}. A felhasználó habitjeinek listája. |
| 14 | `ProfileScreen.kt` | A friss név és email visszaírása a session-be, hogy máshol is egyezzen. |
| 15 | `utils/SessionManager.kt` | Csak a megadott (nem null) értékeket írja felül. |
| 16 | `ProfileScreen.kt` | Profilkép: URL-ből, base64-ből vagy a név kezdőbetűje. |
| 17 | `ProfileAvatar.kt` | Kör alakú avatar: alul a kezdőbetű, fölötte a kép (ha van és betöltődik). |
| 18 | `ProfileAvatar.kt` | A base64 kép (data URI előtaggal is) ImageBitmap-pé alakítása; hiba esetén null. |
| 19 | `ProfileScreen.kt` | Edit Profile: az EditProfile képernyőre visz. |
| 20 | `ProfileScreen.kt` | My Habits: a felhasználó habitjei (GET /habit/user/{userId}). |
| 21 | `ProfileScreen.kt` | Add New Habit: az AddHabit képernyőre visz. |

### Logout  (`[Logout`, 11 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `ProfileScreen.kt` | Opciók menü (három pont): innen érhető el a Log out. |
| 2 | `ProfileScreen.kt` | Megerősítő ablak kijelentkezés előtt. |
| 3 | `ProfileScreen.kt` | Log out megerősítve: indul a kijelentkezés. |
| 4 | `ProfileScreen.kt` | Kijelentkezés: szerveres kijelentkezés, helyi session törlése, jelzés az UI-nak. |
| 5 | `ProfileScreen.kt` | Hívás: AuthRepository.logout -> POST /auth/local/logout. A hiba nem akadályozza a kilépést. |
| 6 | `network/AuthRepository.kt` | Szerveres kijelentkezés; a válasz tartalma nem kell. |
| 7 | `network/AuthApi.kt` | ENDPOINT: POST /auth/local/logout. Az access token az interceptoron keresztül megy. |
| 8 | `ProfileScreen.kt` | A helyi session (tokenek, felhasználó) törlése: ezután az auto-login nem talál mit. |
| 9 | `utils/SessionManager.kt` | Minden mentett session adat törlése a SharedPreferences-ből. |
| 10 | `ProfileScreen.kt` | Ha a kijelentkezés kész, onLoggedOut hívás. |
| 11 | `NavGraph.kt` | Kijelentkezés után a Login-ra navigálunk, a MainGraph kikerül a back stack-ből. |

### Edit Profile  (`[Edit Profile`, 28 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `NavGraph.kt` | Az EditProfile útvonal; mentés után vissza a Profile-ra, ami újratölt. |
| 2 | `NavGraph.kt` | Edit Profile gomb a Profile képernyőn: ide navigál. |
| 3 | `EditProfileScreen.kt` | Felhasználónév módosítása, email és profilkép megjelenítése, kép feltöltése. |
| 4 | `EditProfileScreen.kt` | Állapot: profil, szerkesztett név, jelzők, hiba és információs üzenet. |
| 5 | `EditProfileScreen.kt` | A ViewModel: profil betöltés, mentés, képfeltöltés. |
| 6 | `EditProfileScreen.kt` | Létrejöttekor azonnal betölti a profilt. |
| 7 | `EditProfileScreen.kt` | A profil betöltése: GET /profile. |
| 8 | `EditProfileScreen.kt` | Hívás: ProfileRepository.getProfile -> GET /profile. |
| 9 | `EditProfileScreen.kt` | Felhasználónév mező (az email csak megjelenik, nem szerkeszthető). |
| 10 | `EditProfileScreen.kt` | Új felhasználónév az állapotba. |
| 11 | `EditProfileScreen.kt` | Save gomb: a felhasználónév mentése. |
| 12 | `EditProfileScreen.kt` | Név mentése: validálás (nem lehet üres), PATCH hívás. |
| 13 | `EditProfileScreen.kt` | Hívás: ProfileRepository.updateProfile -> PATCH /profile. |
| 14 | `network/ProfileRepository.kt` | Az új felhasználónév elküldése. |
| 15 | `network/ApiService.kt` | ENDPOINT: PATCH /profile. Body: {username}. Válasz: a frissített profil. |
| 16 | `network/models/SpecModels.kt` | A profil módosítás JSON-ja: a felhasználónév. |
| 17 | `EditProfileScreen.kt` | Siker: az új név bekerül a helyi session-be is. |
| 18 | `EditProfileScreen.kt` | Képválasztó a galériából (GetContent): külön engedély nem kell. A kiválasztott kép Uri-ja a feltöltésre megy. |
| 19 | `EditProfileScreen.kt` | Change photo gomb: megnyitja a képválasztót. |
| 20 | `EditProfileScreen.kt` | Képfeltöltés: a kép a cache-be másolódik, majd multipart kérésben megy a szerverre. |
| 21 | `EditProfileScreen.kt` | A fájlmásolás háttérszálon (IO) fut, hogy ne blokkolja az UI-t. |
| 22 | `EditProfileScreen.kt` | Hívás: ProfileRepository.uploadProfileImage -> POST /profile/upload-profile-image. |
| 23 | `network/ProfileRepository.kt` | A fájl multipart részként (profileImage) a valódi MIME típussal. |
| 24 | `network/ApiService.kt` | ENDPOINT: POST /profile/upload-profile-image (multipart/form-data, profileImage fájl). Válasz: a frissített profil. |
| 25 | `EditProfileScreen.kt` | Az információs üzenet törlése megjelenítés után, hogy ne ismétlődjön a toast. |
| 26 | `EditProfileScreen.kt` | Információs toast (pl. a profilkép frissült). |
| 27 | `EditProfileScreen.kt` | Hibaüzenet toast-ban. |
| 28 | `EditProfileScreen.kt` | Mentés után toast, majd onSaved: vissza a Profile-ra. |

### Navigation  (`[Navigation`, 20 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `Routes.kt` | Típusbiztos útvonalak: argumentum nélküli képernyő = object, argumentumos = data class. A @Serializable-ből generálódik az útvonal. |
| 2 | `Routes.kt` | A regisztráció útvonala. |
| 3 | `Routes.kt` | A jelszó-visszaállítás útvonala. |
| 4 | `Routes.kt` | A Home útvonala (a MainGraph kezdő képernyője). |
| 5 | `Routes.kt` | A Profile útvonala. |
| 6 | `Routes.kt` | A profil szerkesztés útvonala. |
| 7 | `Routes.kt` | A habit létrehozás útvonala. |
| 8 | `Routes.kt` | A schedule létrehozás útvonala. |
| 9 | `Routes.kt` | A belépés utáni képernyők beágyazott gráfja: egyben törölhető a back stack-ből kijelentkezéskor. |
| 10 | `NavGraph.kt` | Az egész navigáció: a NavController, az alsó sáv és a NavHost gráf egy helyen. A képernyők nem ismerik egymást, csak eseményeket jeleznek. |
| 11 | `NavGraph.kt` | A NavController vezérli a back stack-et; a remember miatt túléli az újrakomponálást. |
| 12 | `NavGraph.kt` | Az alsó sáv két eleme: Home és Profile. |
| 13 | `NavGraph.kt` | A jelenlegi úti cél figyelése (állapotként), ebből dől el az alsó sáv láthatósága és a kijelölt elem. |
| 14 | `NavGraph.kt` | Az alsó sáv csak a Home és a Profile képernyőn látszik; az űrlapokon és a Login-on nem. |
| 15 | `NavGraph.kt` | A Scaffold adja az alsó sáv helyét és a tartalom belső margóját (innerPadding). |
| 16 | `NavGraph.kt` | Az alsó navigációs sáv; minden elem a saját útvonalára visz. |
| 17 | `NavGraph.kt` | Fülváltás: popUpTo + saveState/restoreState + launchSingleTop. Így minden fül külön veremként viselkedik, és a váltás nem hizlalja a back stack-et. |
| 18 | `NavGraph.kt` | A NavHost cseréli a látható képernyőt az aktuális útvonal szerint. |
| 19 | `NavGraph.kt` | A belépés utáni képernyők beágyazott gráfja: Home, Profile, űrlapok, részletek. Kijelentkezéskor egyben kivehető a back stack-ből. |
| 20 | `NavGraph.kt` | Az alsó sáv egy eleme: útvonal és felirat. |

### Networking  (`[Networking`, 30 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `Manifest` | Hálózati hozzáférés az appnak. |
| 2 | `Manifest` | Android 17-től a helyi hálózat elérése futásidejű engedélyhez kötött (az emulátor 10.0.2.2 címe is idetartozik). |
| 3 | `Manifest` | usesCleartextTraffic = true: fejlesztés alatt a backend sima http-n érhető el (élesben https kell). |
| 4 | `MainActivity.kt` | Az első hálózati kérés előtt: az auth interceptor ezen keresztül éri el a mentett tokent. |
| 5 | `MainActivity.kt` | Csak Android 17+ esetén kéri a helyi hálózat engedélyt; a konstans régebbi SDK-ban nincs, ezért a szöveges nevet használjuk. |
| 6 | `MainActivity.kt` | Az engedélykérő indító; elutasításkor figyelmeztető toast. |
| 7 | `MainActivity.kt` | Az egyetlen Activity: splash, engedélykérés, auto-login és a Compose UI indítása. |
| 8 | `network/RetrofitClient.kt` | Az explicitNulls beállítás kísérleti API, ezért kell az engedélyezés. |
| 9 | `network/RetrofitClient.kt` | A backend címe: emulátoron 10.0.2.2:8080 (a gép localhost-ja); fizikai telefonnál a gép LAN IP-je. Végén / kell. |
| 10 | `network/RetrofitClient.kt` | Az alkalmazás Context-je az interceptor számára (a tokenhez). |
| 11 | `network/RetrofitClient.kt` | Egyszeri inicializálás az Activity-ből. |
| 12 | `network/RetrofitClient.kt` | JSON beállítások: ismeretlen mezők figyelmen kívül, null mezők kihagyása, alapértékek is kimennek (encodeDefaults). |
| 13 | `network/RetrofitClient.kt` | Minden kéréshez hozzáadja a mentett access tokent (Authorization: Bearer ...), hacsak a kérésnek nincs már saját fejléce. |
| 14 | `network/RetrofitClient.kt` | A közös HTTP kliens: auth interceptor, naplózó interceptor (Logcat, okhttp.OkHttpClient címke) és időtúllépések. |
| 15 | `network/RetrofitClient.kt` | A Retrofit példány: alap URL, a kliens és a kotlinx.serialization JSON konverter. Lazy: első használatkor épül fel. |
| 16 | `network/RetrofitClient.kt` | Az auth végpontok (belépés, regisztráció, refresh, kijelentkezés, jelszó-visszaállítás). |
| 17 | `network/RetrofitClient.kt` | A habit, schedule, progress és profil végpontok. |
| 18 | `network/AuthApi.kt` | Az auth végpontok Retrofit leírása: a függvényekből generál a Retrofit HTTP hívásokat. A suspend + Response lehetővé teszi a státuszkód vizsgálatát. |
| 19 | `network/ApiService.kt` | A habit, schedule, progress és profil végpontok Retrofit leírása. |
| 20 | `network/ApiResponseExt.kt` | Sikeres válaszból a body, hibásból olvasható üzenetű kivétel; a repository runCatching-je Result.failure-ré alakítja. |
| 21 | `network/ApiResponseExt.kt` | A hibaválasz ApiError.message mezőjét keresi; ha nincs, a HTTP státuszüzenetet vagy a kódot adja. |
| 22 | `network/AuthRepository.kt` | Az auth hívások repository-ja: a nyers Response-t Result<T>-vé alakítja, így a ViewModel-nek nem kell try/catch. |
| 23 | `network/AuthRepository.kt` | Hibaüzenet kinyerése a hibás válaszból (a belépéshez és regisztrációhoz). |
| 24 | `network/HabitRepository.kt` | A habit hívások repository-ja: kategóriák, habitek, létrehozás. |
| 25 | `network/ScheduleRepository.kt` | A schedule és progress hívások repository-ja. |
| 26 | `network/ProfileRepository.kt` | A profil hívások repository-ja: lekérés, módosítás, képfeltöltés. |
| 27 | `utils/ImageUrls.kt` | A szerver képes URL-jeit alakítja az appból elérhető címmé. |
| 28 | `utils/ImageUrls.kt` | Relatív útvonalat teljes URL-lé tesz, a localhost/127.0.0.1 helyére a BASE_URL hosztja kerül (emulátornál 10.0.2.2). |
| 29 | `utils/AppImageLoader.kt` | Közös Coil ImageLoader SVG-támogatással (a kategória ikonok SVG-k). |
| 30 | `utils/AppImageLoader.kt` | Lustán, egyszer felépített loader; az SvgDecoder teszi lehetővé az SVG-k megjelenítését. |

### Session  (`[Session`, 9 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `utils/SessionManager.kt` | A bejelentkezett felhasználó adatainak tárolója (SharedPreferences): tokenek, user id, email, név. Singleton, bárhonnan elérhető. |
| 2 | `utils/SessionManager.kt` | A privát SharedPreferences fájl (login_session); az applicationContext elkerüli a memóriaszivárgást. |
| 3 | `utils/SessionManager.kt` | Az access token: minden védett kéréshez ez kell. |
| 4 | `utils/SessionManager.kt` | A felhasználó azonosítója (-1, ha nincs). |
| 5 | `utils/SessionManager.kt` | A mentett email. |
| 6 | `utils/SessionManager.kt` | A mentett felhasználónév. |
| 7 | `utils/SessionManager.kt` | Be van-e jelentkezve: akkor igaz, ha van access token. Ez dönti el az auto-login kezdő képernyőt. |
| 8 | `utils/SessionManager.kt` | A kulcsok és a singleton példány tárolása. |
| 9 | `utils/SessionManager.kt` | Szálbiztos singleton (double-checked locking): mindenhol ugyanaz a példány. |

### Date Utils  (`[Date Utils`, 11 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `utils/DateTimeUtils.kt` | Dátum- és időkezelő segédfüggvények: megjelenítés (HH:mm, nap) és a backend ISO UTC formátuma közötti átalakítás. |
| 2 | `utils/DateTimeUtils.kt` | A backendnek küldött ISO UTC formátum (yyyy-MM-ddTHH:mm:ss.SSSZ). |
| 3 | `utils/DateTimeUtils.kt` | A yyyy-MM-dd dátum formátum (lekérdezés és dátumválasztó). |
| 4 | `utils/DateTimeUtils.kt` | A megjelenített dátum (pl. Mon, 25 Oct). |
| 5 | `utils/DateTimeUtils.kt` | A megjelenített idő HH:mm formátumban. |
| 6 | `utils/DateTimeUtils.kt` | A pillanatnyi idő HH:mm formában (a schedule űrlap alapértéke). |
| 7 | `utils/DateTimeUtils.kt` | A yyyy-MM-dd szövegből megjeleníthető dátum. |
| 8 | `utils/DateTimeUtils.kt` | Kezdés - vég kiírás; ha nincs vég, az időtartamból számolja. |
| 9 | `utils/DateTimeUtils.kt` | ISO időbélyegből helyi HH:mm. |
| 10 | `utils/DateTimeUtils.kt` | ISO időbélyegből a helyi időzóna szerinti yyyy-MM-dd dátum. |
| 11 | `utils/DateTimeUtils.kt` | Többféle ISO formátumot is megpróbál értelmezni (Z, eltolás, ezredmásodperc nélkül), mert a backend formátuma változhat. |

### Models  (`[Models`, 13 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `network/models/ApiModels.kt` | A két token: accessToken (rövid életű) és refreshToken (új tokenek kéréséhez). |
| 2 | `network/models/ApiModels.kt` | A felhasználó a válaszban: id, email, beágyazott profil. A @SerialName köti a snake_case JSON kulcsot a Kotlin névhez. |
| 3 | `network/models/ApiModels.kt` | A profil adatai: név, leírás, profilkép (URL vagy base64) és időbélyegek. Minden mezőnek van alapértéke, hogy ismeretlen séma ne törje el a feldolgozást. |
| 4 | `network/models/ApiModels.kt` | A szerver hibaválasza: statusCode, message, error; ebből készül az olvasható hibaüzenet. |
| 5 | `network/models/HabitAndScheduleModels.kt` | Habit kategória: id, név, iconUrl. |
| 6 | `network/models/HabitAndScheduleModels.kt` | Egy habit a szervertől: név, leírás, kategória, cél. |
| 7 | `network/models/HabitAndScheduleModels.kt` | A schedule egy résztvevője. |
| 8 | `network/models/HabitAndScheduleModels.kt` | Egy haladás-bejegyzés: dátum, rögzített idő, jegyzet, kész-e. |
| 9 | `network/models/HabitAndScheduleModels.kt` | Egy schedule a szervertől: idők, státusz, időtartam, jegyzet, résztvevők, beágyazott habit és haladás. |
| 10 | `network/models/HabitAndScheduleModels.kt` | Az ismétlődő schedule létrehozás JSON törzse. |
| 11 | `network/models/HabitAndScheduleModels.kt` | Az egyszeri schedule létrehozás JSON törzse. |
| 12 | `network/models/SpecModels.kt` | A jelszó-visszaállítás JSON törzse: az email. |
| 13 | `network/models/SpecModels.kt` | A napokra ismétlődő schedule JSON törzse (daysOfWeek: 1 = hétfő ... 7 = vasárnap, numberOfWeeks). |

### App Start  (`[App Start`, 1 lépés)

| # | Fájl | Mi történik |
|---|---|---|
| 1 | `MainActivity.kt` | Az app indulási sorrendje: installSplashScreen, super.onCreate, RetrofitClient.init, engedélykérés, töltés indítása (Splash Screen + Auto Login), töltés vége után setContent tartalom (Crossfade). |
