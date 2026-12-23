# Açık Kaynak Çok Dilli IDE (intellij-community fork) — Proje Planı

Nov 7, 2026 · @Onur Ağtaş

## Amaç ve kapsam

intellij-community fork'lanacak; Java ve Kotlin'in yanına .NET, Go, PHP, Flutter ve frontend desteği eklenerek kendi markasında, GitHub'da public yayınlanan bir IDE çıkarılacak. Dil zekâsı sıfırdan yazılmayacak: açık kaynak language server'lar ve debugger'lar entegre edilecek, açık kaynak plugin'i olan diller doğrudan pakete eklenecek.

Önemli kısıt: JetBrains'in ücretsiz katmandaki bazı özellikleri (2026.1'deki JS/TS/HTML/CSS/React desteği, temel Spring desteği) kapalı kaynak; fork'un açık kaynak build'ine girmiyor. Bu yüzden frontend de LSP ile kurulacak.

| Dil / teknoloji | Fork'ta nereden gelir | Language server | Debugger | Bizim iş |
| --- | --- | --- | --- | --- |
| Java, Kotlin | intellij-community | Yerleşik | Yerleşik | Yok |
| Python | intellij-community'deki açık kaynak Python plugin'i | Yerleşik | Yerleşik | Pakete eklemek |
| Flutter, Dart | Google'ın Flutter plugin'i + Dart plugin'i | Dart analysis server | Yerleşik | Pakete eklemek |
| C#, .NET | Bizim plugin | Roslyn LS | netcoredbg | Tam paket |
| Go | Bizim plugin | gopls | Delve (`dlv dap`) | Tam paket |
| JS/TS, HTML/CSS, React, Vue, Angular | Bizim plugin | vtsls, vscode-langservers-extracted, Vue LS, Angular LS, Tailwind LS, ESLint | vscode-js-debug | Tam paket |
| PHP | Bizim plugin | Phpactor | Xdebug (vscode-php-debug adaptörü) | Tam paket |
| Spring | Yok (JetBrains'in Spring desteği kapalı kaynak) | — | Java debugger | İlk sürümde kapsam dışı |

**Kapsamda**

- Her "tam paket" dil için: completion, go-to-definition, find usages, rename, diagnostics, formatting
- Proje modeli: `.sln`/`.csproj`, `go.mod`/`go.work`, `composer.json`, `package.json` okunup modüllere eşlenmesi
- Run configuration'lar: `dotnet`, `go`, PHP script/server, npm/pnpm script'leri
- Debug: breakpoint, step, değişken, watch (DAP üzerinden)
- Test runner: xUnit/NUnit/MSTest, `go test`, PHPUnit/Pest, Vitest/Jest sonuçlarının IntelliJ test penceresinde gösterilmesi
- Paket yönetimi: NuGet arayüzü; diğer dillerde CLI komutları için run configuration
- Kendi adı ve ikonuyla IDE dağıtımı: GitHub'da public kaynak + GitHub Releases'ta macOS/Linux installer (Windows yok, karar: 9 Kasım 2026)

**Kapsam dışı**

- Rider, GoLand, PhpStorm, WebStorm seviyesinde inspection ve refactoring kataloğu
- Framework'lerin derin desteği (Spring, Laravel, Next.js vb.); temel dil desteği üzerinden çalışırlar
- Razor, Blazor, XAML, MAUI, Unity; F# ve VB.NET
- Ticari dağıtım, ücretli sürüm veya JetBrains Marketplace'e plugin yayını (ilk aşamada)

**Başarı ölçütü:** Her hedef dil için bir örnek proje (ASP.NET Core API, Go servisi, Laravel uygulaması, Flutter uygulaması, React ve Vue uygulaması) IDE'de açılıp yazılabiliyor, çalıştırılabiliyor, test edilebiliyor ve debug edilebiliyor; bunun için başka bir IDE açmaya gerek kalmıyor.

## Mimari

Karar: intellij-community fork'lanıp kendi markanla bir IDE olarak yayınlanacak. Dil desteği ise fork'un içinde değil, ayrı bir plugin reposunda geliştirilip fork'a bundled plugin olarak gömülecek. Böylece fork ince kalır (marka + paketleme), asıl iş hızlı derlenen plugin reposunda yapılır.

**İki repo, iki görev**

|  | Fork reposu (`<isim>-ide`) | Plugin reposu (`<isim>-langs`) |
| --- | --- | --- |
| İçerik | intellij-community + marka, ikonlar, ürün tanımı, bundled plugin listesi | Ortak dil altyapısı + .NET, Go, PHP ve frontend plugin'leri |
| Build | IntelliJ ile kaynaktan derleme, `installers.cmd` ile installer; uzun ve ağır | Gradle, dakikalar; `runIde` ile anında deneme |
| Değişim sıklığı | JetBrains sürümü başına bir upstream merge + marka değişiklikleri | Günlük geliştirme |
| Çıktı | GitHub Releases'ta macOS/Linux installer | Her dil için plugin `.zip`'i; fork build'i bunları içine alır, istenirse resmi IntelliJ'ye de ayrıca kurulabilir |

Neden kodu fork'un içine yazmıyoruz: intellij-community'de her değişiklik büyük bir JPS build'i tetikler ve upstream merge'lerinde senin kodunla JetBrains kodu çakışır. Ayrı plugin reposu hem geliştirmeyi hızlandırır hem de upstream merge'lerini sadece marka dosyalarına indirger.

**Katmanlar**

| Katman | Bileşen | Görevi |
| --- | --- | --- |
| IDE | intellij-community fork'u (Apache 2.0) | Editör, proje görünümü, run/debug/test arayüzü; Java, Kotlin |
| Paketlenen açık kaynak plugin'ler | Python, Flutter, Dart, [LSP4IJ](https://github.com/redhat-developer/lsp4ij) | Kendi dilleri; LSP4IJ, LSP ve DAP mesajlarını IntelliJ özelliklerine eşler |
| Ortak altyapı (bizim) | `core` modülü | SDK bulma, language server indirme/sürüm sabitleme, ortak DAP debug ve test runner adaptörleri |
| Dil paketleri (bizim) | `dotnet`, `go`, `web`, `php` modülleri | Proje modeli, run configuration'lar, dile özel LSP mesajları |
| Harici araçlar | Language server'lar, debug adapter'lar, SDK CLI'ları (`dotnet`, `go`, `php`, `node`, `flutter`) | Dil zekâsı, debug, build, test |

**Lisans notları**

- JetBrains'in "ücretsiz ama kapalı kaynak" özellikleri (JS/TS desteği, temel Spring desteği vb.) fork'ta yok; kopyalanmayacak, decompile edilmeyecek.
- Microsoft'un vsdbg debugger'ı lisans gereği sadece Microsoft ürünlerinde kullanılabilir; .NET için netcoredbg kullanılacak.
- PHP'de Intelephense'in premium özellikleri kapalı kaynak ve lisanslı; varsayılan Phpactor (MIT) olacak.
- Paketlenecek her bileşenin lisansı (LSP4IJ EPL 2.0, Flutter BSD-3, Dart, language server'lar, debug adapter'lar) Faz 7'de NOTICE'e işlenecek.
- Ürün adında "IntelliJ", JetBrains ürün adları veya logoları kullanılmayacak.

## Faz 0: Keşif ve fork kurulumu (1-2 hafta)

Kod yazmadan önce mevcut parçaların kutudan ne verdiğini ölç; eksik listesi sonraki fazların gerçek kapsamını belirler.

**Fork'u ayağa kaldır**

- [x] [JetBrains/intellij-community](https://github.com/JetBrains/intellij-community)'yi GitHub'da fork'la; upstream merge'leri için geçmişi tut (`--depth 1` değil, gerekirse `--filter=blob:none`). Fork: `onuragtas/ReStudio`, tam geçmişle.
- [x] Windows'ta klonlamadan önce `git config --global core.longpaths true` (sadece Windows'ta build alınırsa)
  - Geçersiz (10 Aralık 2026): 15 Kasım 2026 platform kararı sadece macOS. Windows build'i yok.
- [x] Son kararlı sürüm tag'inden kendi `main` branch'ini aç; JetBrains'in `master`'ını takip etme. `main`, `idea/263.7307.200` üzerinde. Bu tag `idea/2026.3` ile aynı commit; base `fork/UPSTREAM_BASE`'de yazar.
- [x] Kaynağı IntelliJ ile aç, JetBrains Runtime SDK'sını kur, "IDEA" run configuration'ı ile çalıştır
  - Yapıldı (11 Aralık 2026, komut satırından): `.idea/runConfigurations/IDEA.xml`'in Bazel karşılığı `./bazel.cmd run //build:idea_community`. Build 2 dk sürdü (sıcak cache). IDE "ReStudio (build #IC-263.7307.SNAPSHOT)" olarak açıldı, JBR 25.0.2 ile, 134 bundled plugin yüklendi, log'da ERROR yok, ilk açılışta Import Settings penceresi çıktı. Log: `out/dev-data/idea_community/system/log/idea.log`. Not: `out/bazel-bin/build/idea_community` doğrudan çalışmaz, `BUILD_WORKSPACE_DIRECTORY` ister; `bazel run` ile başlat. Kontrol edilmedi: IntelliJ arayüzünden run configuration ile başlatma ve debug.
- [x] `./installers.cmd -Dintellij.build.target.os=current` ile kendi işletim sisteminde installer üret; build süresini, disk ve RAM kullanımını not et
  - Ölçüm (8 Kasım 2026, M1 Pro, 10 çekirdek, 32 GB RAM, soğuk cache): toplam 37,5 dk. Bazel derlemesi 12,5 dk (6.535 action), paketleme ve `.dmg` 25 dk.
  - En yüksek RAM: yaklaşık 10 GB (Bazel + Java worker'lar). Disk: yaklaşık 28 GB (`out/` 14 GB, Bazel cache 11 GB, `build/download` 2 GB, `android/` 0,9 GB).
  - Çıktı (`out/idea-ce/artifacts/`): `-aarch64.dmg` (816 MB) ve Intel için `.dmg` (828 MB), ayrıca `.sit`, SHA ve SPDX dosyaları. Tek komut iki mimariyi de üretiyor. İmzasız; ad hâlâ "IntelliJ IDEA OSS".
  - Paketleme sırasında build iki kez birkaç dakika dosya erişiminde bekledi. Aynı anda VS Code'un `rg` aramaları ve Spotlight çalışıyordu. `out/`, `android/`, `bazel-*` dizinlerini VS Code `search.exclude`/`files.watcherExclude` ve Spotlight dışında tut.
  - Build, repo kökünde `android/` checkout'u ister; yoksa `intellij.android.adb.iml` bulunamadı hatasıyla durur. `getPlugins.sh` eski `git.jetbrains.org` adresini kullanır, bunun yerine: `git clone --depth 1 --branch "$(cat fork/UPSTREAM_BASE)" https://github.com/JetBrains/android.git android` (~940 MB). `JetBrains/android`'de aynı tag var.
  - Her upstream merge'den sonra `android/` da yeni tag'e geçirilmeli.

**Dil bileşenlerini dene**

Geliştirme makinesine kurulanlar (8 Kasım 2026, Homebrew, `go install`, `npm -g`, `dotnet tool -g`, `pecl`). GitHub release'lerinden indirilenler `~/.restudio-dev/tools/<araç>/<sürüm>/` altında:

| Dil | SDK | Language server | Debugger |
| --- | --- | --- | --- |
| .NET | .NET SDK 10.0.403 | roslyn-language-server 5.13.0-1.26514.10, csharp-ls 0.28.0 | netcoredbg 3.2.0-1092 (`osx-arm64`) |
| Go | Go 1.27.3 | gopls 0.24.0 | Delve 1.27.2 |
| Frontend | Node.js 26.13.0, TypeScript 7.0.2 | vtsls 0.3.0, typescript-language-server 6.0.3, vscode-langservers-extracted 4.10.0, Vue LS 3.3.14, Angular LS 22.2.5, Tailwind LS 0.16.0 | vscode-js-debug 1.140.0 |
| PHP | PHP 8.5.12, Composer 2.11.1 | Phpactor 2026.10.07.0 (`.phar`) | Xdebug 3.5.3, vscode-php-debug 1.40.2 |
| Flutter | Flutter 3.47.9 | Dart analysis server | Flutter plugin |
| Java | OpenJDK 21.0.13 (keg-only, `JAVA_HOME=/opt/homebrew/opt/openjdk@21`) | | |

TypeScript 7 Go ile yeniden yazılmış sürüm ve `tsserver.js` içermez. Vite'ın React şablonu TS 7, Vue şablonu TS 6.0.3 kullanıyor. Sonuçlar aşağıdaki boşluk tablosunda.

- [x] Resmi IntelliJ IDEA üzerine [LSP4IJ](https://github.com/redhat-developer/lsp4ij) kur; hazır şablonları (Go, HTML, CSS, TypeScript vb.) ve [user-defined language server](https://www.github.com/redhat-developer/lsp4ij/blob/main/docs/UserDefinedLanguageServer.md) ayarını kullan (fork'u beklemeye gerek yok)
  - Kapatıldı (10 Aralık 2026): Deneme resmi IDEA yerine fork build'inde yapıldı. Dil plugin'lerinin hepsi LSP4IJ üzerinde çalışıyor (ReStudio-langs).
- [x] .NET: `dotnet tool install --global roslyn-language-server --prerelease` ([NuGet](https://www.nuget.org/packages/roslyn-language-server.linux-x64)); yedek olarak [csharp-ls](https://github.com/razzmatazz/csharp-language-server); debug için [netcoredbg](https://github.com/samsung/netcoredbg)
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): Roslyn ve netcoredbg kullanılıyor. csharp-ls yedeği yok.
  - Yazıldı (10 Kasım 2026, ReStudio-langs 4a23591), derlendi, test edilmedi: Ayar: Auto, Roslyn LS ya da csharp-ls.
- [x] Go: `gopls` + `dlv dap`
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `go/lsp/GoplsServerFactory.kt`, `go/debug/DelveDescriptorFactory.kt` ve probe kayıtları var.
- [x] Frontend: vtsls (veya typescript-language-server), vscode-langservers-extracted, Vue LS, Angular LS, ESLint; debug için vscode-js-debug
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): probe kayıtları ve `testdata/web/*` var. Plugin, vscode-langservers-extracted'dan sadece ESLint'i kullanıyor.
- [x] PHP: Phpactor + vscode-php-debug adaptörüyle Xdebug
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `php/lsp/PhpServerFactory.kt`, `php/debug/PhpDebugDescriptorFactory.kt` ve probe kayıtları var.
- [x] Flutter: fork build'inde Flutter ve Dart plugin'lerinin kurulup çalıştığını doğrula
  - Marketplace bu build için Dart 511.0.0 ve Flutter 98.0.0 veriyor. İkisi de hatasız yükleniyor. Dart SDK 3.13.7 bulunuyor ve analysis server çalışıyor.
  - Dart plugin'i platformun yerleşik LSP API'sini (`com.intellij.platform.lsp`) kullanıyor. Bu API açık kaynak build'de var. Faz 1'de LSP4IJ'ye alternatif olarak değerlendirilmeli.
  - macOS masaüstü debug'ı tam Xcode ve CocoaPods ister. Sadece Command Line Tools varken `flutter run` "[1/1] MacOS SDK" satırında hata vermeden takılıyor. IDE bu durumu algılayıp mesaj göstermeli (Faz 6). Chrome (web) cihazı Xcode'suz çalışır.
- [x] Her dil için bir örnek proje seç: ASP.NET Core solution (5-10 proje), çok paketli Go servisi, Laravel uygulaması, React (Vite) ve Vue uygulaması, Angular ve Tailwind uygulaması, Flutter uygulaması
  - `~/projects/ReStudio-langs/testdata/` (yerel repo, push edilmedi). Hepsi şablondan üretildi ve build/test'leri geçiyor: `dotnet/` (7 proje, `Shop.sln`), `go/` (`go.work`, 2 modül), `php/` (Laravel), `web/react/` (TS 7), `web/vue/` (TS 6, ESLint ve Vitest eklendi), `web/angular/` (Angular 22, TS 6), `web/tailwind/` (Tailwind 4, Vite), `flutter/`.
- [x] Boşluk analizi: dil × özellik (completion, navigation, diagnostics, run, debug, test) için "çalışıyor / kısmen / yok" tablosu
  - Kapatıldı (10 Aralık 2026): Katman tabloları aşağıda. Özellik × dil kalite tablosu Faz 8'e devredildi ("Sonuçları özellik × dil tablosu olarak bu dosyaya yaz").
  - Language server, debug ve test runner katmanları ölçüldü (aşağıda). LSP4IJ'nin IDE içinde denemesi sürüyor: fork build'i `~/.restudio-dev/ide/` altında, LSP4IJ 0.21.0 ile açıldı.

**Boşluk analizi: language server katmanı** (8 Kasım 2026)

Ölçüm aracı: `ReStudio-langs/tools/lsp-probe/` (stdio üzerinden başsız bir LSP istemcisi). Her server bir örnek dosyada başlatıldı; tüm trafik `.lsp-traces/<case>.jsonl`'a kaydedildi. ✅ çalışıyor, ⚠️ kısmen, ❌ yok, — server'ın işi değil.

| Server (proje) | Definition | Hover | Completion | References | Rename | Formatting | Diagnostics | Süre |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| gopls (Go, `go.work`) | ✅ diğer modüle | ✅ | ✅ | ✅ 3 dosya | ✅ 3 dosya | ✅ | ✅ push | 2 sn |
| Roslyn LS, `solution/open` yok (.NET) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ⚠️ sadece tek dosya | 95 sn |
| Roslyn LS, `solution/open` ile (.NET) | ✅ diğer projeye | ✅ | ✅ | ✅ 3 dosya | ✅ | ✅ | ✅ pull | 12 sn |
| csharp-ls `--solution` (.NET) | ✅ | ✅ | ✅ | ✅ 3 dosya | ✅ | ✅ | ✅ | 6 sn |
| vtsls (React, TS 7) | ✅ `@types/react` | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | 2 sn |
| typescript-language-server (React, TS 7) | ❌ başlamıyor | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | — |
| TS 7 `tsc --lsp --stdio` (React) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | 2 sn |
| vtsls (Vue, `.ts` dosyası) | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ⚠️ `.vue` import'unu bulamıyor | 2 sn |
| Vue LS 3 (Vue, `.vue` dosyası) | ❌ zaman aşımı | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | — |
| CSS LS | — | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | 6 sn |
| HTML LS | — | ✅ | ✅ | — | ✅ etiket çifti | ✅ | ✅ | 6 sn |
| ESLint LS (Vue, `.ts`) | — | — | — | — | — | — | ✅ pull | 3 sn |
| Phpactor (Laravel) | ✅ `vendor/`'a | ✅ | ✅ | ✅ | ⚠️ `vendor/`'u değiştiriyor | ❌ | ⚠️ yanlış alarm | 26 sn |
| Dart analysis server (Flutter) | ✅ Flutter SDK'ya | ✅ | ✅ | ✅ | ✅ SDK sembolünü reddediyor | ✅ | ✅ | 6 sn |
| Angular LS 22 (template `.html`) | ✅ component'e | ✅ | ✅ | ✅ HTML + TS | ✅ HTML + TS | ❌ | ? dosya temiz, ölçülmedi | 2 sn |
| Tailwind LS 0.16 (`.html`) | — | ✅ class | ✅ 23.632 class | — | — | — | ? dosya temiz, ölçülmedi | 8 sn |

Bulgular ve sonraki fazlara etkisi:

- **Roslyn LS (Faz 2):** `initialized`'dan sonra `solution/open` bildirimi şart. Bildirim olmadan dosya "misc file" kalır ve hiçbir özellik çalışmaz. Bildirimle her şey 12 sn'de hazır. Diagnostic mesajları sistem dilinde (Türkçe) geliyor; dil IDE'nin diline göre ayarlanmalı.
- **csharp-ls:** `--solution` ile özel mesaj gerekmeden aynı sonucu daha hızlı veriyor (6 sn). Roslyn LS'e karşı gerçek bir yedek.
- **TypeScript (Faz 4):** typescript-language-server kendi TS'ini getirmediği için TS 7 projelerinde başlamıyor; plandan çıkarılmalı. vtsls kendi TS 5.9.3'üne geri dönüyor ve çalışıyor. TS 7'nin `tsc --lsp` modu tam çalışıyor; TS 7 projelerinde tercih edilebilir.
- **Vue (Faz 4):** Vue LS 3, TypeScript işlerini istemciye `tsserver/request` bildirimiyle gönderiyor ve cevap bekliyor. Plugin; Vue LS'i ve `@vue/typescript-plugin` yüklü vtsls'yi birlikte başlatıp bu mesajları köprülemeli (`tsserver/response`). Köprü olmadan Vue desteği hiç çalışmıyor.
- **ESLint (Faz 4):** typescript-eslint, TS 7'yi desteklemiyor (peer: `>=4.8.4 <6.1.0`). Vite'ın React şablonu ESLint yerine oxlint getiriyor. oxlint desteği değerlendirilmeli.
- **Formatting:** Server'lar istemcinin gönderdiği girinti ayarını kullanıyor. Ayar `.editorconfig` veya Prettier'dan gelmeli; aksi hâlde formatlama tüm dosyayı değiştiriyor.
- **PHP (Faz 5):** Phpactor rename, `vendor/` altındaki Laravel dosyalarını düzenliyor; plugin `vendor/`'a düşen düzenlemeleri engellemeli. Formatting yok (php-cs-fixer entegrasyonu gerekli). `view()` helper'ı için "Function not found" yanlış alarmı veriyor; Composer `autoload.files` indekslenmiyor olabilir.
- **Angular (Faz 4):** `ngserver`, `@angular/language-service` paketini `--ngProbeLocations` dizinlerinde arar. Bu paket LS'in kendi kurulumunda durur. Parametreye hem LS'in `node_modules`'u hem projenin `node_modules`'u verilmeli. Aksi hâlde server açılışta düşer. Formatting yok; Prettier gerekli.
- **Tailwind (Faz 4):** v4'te config dosyası yok. LS, `@import "tailwindcss"` içeren CSS'i kendisi buluyor. Completion listesi çok büyük (23 bin öğe); istemci listeyi filtreleyip sınırlamalı.

**Boşluk analizi: debug katmanı** (8 Kasım 2026)

Ölçüm aracı: `ReStudio-langs/tools/dap-probe/` (başsız bir DAP istemcisi, stdio ve TCP). Her adapter örnek kodu başlattı, breakpoint'te durdu, değişkeni okudu, evaluate etti, bir step over yaptı ve programı sonuna kadar çalıştırdı.

| Adapter (örnek) | Breakpoint | Değişken | Evaluate | Step over | Bitiş | Not |
| --- | --- | --- | --- | --- | --- | --- |
| Delve `dlv dap` (Go testi) | ✅ | ✅ `name` | ✅ | ✅ 8→9 | ✅ | `mode: test` |
| netcoredbg 3.2.0 (.NET konsol) | ✅ | ✅ `rate` | ✅ | ✅ 11→12 | ✅ | Gerçek `dotnet` host'u gerekli |
| netcoredbg, `async` metot | ✅ | ✅ `rate` | ✅ | ✅ `await` 17→18 | ✅ | Step başka thread'de bitiyor |
| vscode-js-debug 1.140.0 (Node) | ✅ | ✅ `prices` | ✅ | ✅ 3→4 | ✅ | Alt oturum (`startDebugging`) |
| vscode-php-debug 1.40.2 + Xdebug 3.5.3 | ✅ | ✅ `$prices` | ✅ | ✅ 10→11 | ✅ | Xdebug argümanları gerekli |
| Dart `flutter debug-adapter --test` | ✅ | ✅ `tester` | ✅ | ✅ `await` satırında iki durak | ✅ | Önce entry'de duruyor |

Bulgular ve sonraki fazlara etkisi:

- **macOS geliştirici modu (tüm fazlar):** Delve ve netcoredbg `task_for_pid` izni ister. Geliştirici modu kapalıyken macOS bir şifre penceresi açar ve debug sessizce takılır. IDE bu durumu algılamalı ve kullanıcıya `sudo DevToolsSecurity -enable` önermeli.
- **.NET (Faz 2):** Homebrew'un `dotnet`'i bir bash betiği. netcoredbg bu betiği başlatınca `configurationDone` 0x80004005 ile düşüyor. SDK bulucu gerçek host'u (`libexec/dotnet`) ve `DOTNET_ROOT`'u vermeli. Breakpoint'ler önce doğrulanmamış (`verified: false`) gelir ve modül yüklenince doğrulanır. `await` sonrası step başka bir thread'de durur; IDE `stopped` olayındaki thread'i seçmeli.
- **Frontend (Faz 4):** js-debug asıl hedefi bir alt oturumda açar (`startDebugging` isteği, aynı TCP sunucusuna yeni bağlantı). LSP4IJ DAP istemcisinin bu isteği desteklediği doğrulanmalı; yoksa Node debug hiç durmaz.
- **PHP (Faz 5):** php-debug, PHP'yi Xdebug ayarı olmadan başlatıyor. Run configuration `-dxdebug.mode=debug -dxdebug.start_with_request=yes -dxdebug.client_port=<port>` argümanlarını eklemeli.
- **Flutter (Faz 6):** Dart adapter önce `entry` sebebiyle durur ve kendi kendine devam eder. `await` satırında step over aynı satırda ikinci kez durur; bu Dart VM davranışı, hata değil.
- **Test aracı dersi:** Bir `stopped` olayı tek bir bekleyene verilmeli. Aksi hâlde istemci eski olayı tekrar okur ve program çalışırken `stackTrace` ister.

**Boşluk analizi: test runner katmanı** (8 Kasım 2026)

Ölçüm aracı: `ReStudio-langs/tools/test-probe/run-all.sh`. Her runner üç kez çalıştı: tüm testler, isimle tek test ve geçici olarak eklenen bozuk bir test. IDE'nin test ağacı makine okunur çıktıya ihtiyaç duyar.

| Runner (örnek) | Makine okunur çıktı | Tüm testler | Tek test | Hata konumu | Süre |
| --- | --- | --- | --- | --- | --- |
| `go test -json` (`go.work`, 2 modül) | ✅ JSON satırları | ✅ 2 paket | ✅ `-run '^TestX$'` | ⚠️ sadece çıktı metninde (`file.go:6`) | 2 sn |
| `dotnet test` + xUnit (2 test projesi) | ✅ TRX dosyası | ✅ | ✅ `--filter FullyQualifiedName=` | ✅ stack'te `file.cs:line 8` | 4 sn |
| Vitest 5 (Vue) | ✅ JSON dosyası | ✅ | ✅ `-t` (diğerleri `skipped`) | ⚠️ sadece hata mesajında | 2 sn |
| PHPUnit (Laravel) | ✅ TeamCity mesajları | ✅ | ✅ `--filter` | ✅ `locationHint` + `file.php:11` | 1 sn |
| `flutter test --machine` | ✅ JSON olayları | ✅ | ✅ `--plain-name` | ✅ testin `url`/`line`'ı ve stack | 2 sn |

Bulgular ve sonraki fazlara etkisi:

- **PHPUnit (Faz 5):** `--teamcity` çıktısı IntelliJ'nin kendi test ağacının (SM runner) formatı. `php_qn://` konum ipuçları da hazır. En az iş bu runner'da.
- **Diğer runner'lar (Faz 1):** Go, TRX, Vitest ve Flutter çıktısını TeamCity mesajlarına çeviren ortak bir dönüştürücü gerekli. Bu ortak test katmanının ana işi.
- **Go (Faz 3):** `go.work` kökünden her modül ayrı desenle verilmeli (`./lib/... ./api/...`). Tek bir modül dizininden `./...` diğer modülü atlıyor. Hata konumu yapısal değil; `file.go:N:` satırı çıktıdan ayrıştırılmalı.
- **.NET (Faz 2):** TRX canlı değil, test bitince yazılıyor. Canlı test ağacı için bir VSTest logger'ı veya Microsoft.Testing.Platform değerlendirilmeli. CLI çıktısı sistem dilinde (Türkçe) geliyor; `DOTNET_CLI_UI_LANGUAGE=en` verilmeli.
- **Vitest (Faz 4):** JSON'da test konumu yok; `includeTaskLocation` ayarı veya özel bir reporter gerekli. JSON sadece `--outputFile` ile güvenilir bir dosyaya yazılıyor.

**Bitti kriteri:** Fork kendi makinende derlenip installer üretiyor, hangi language server'ın kullanılacağı seçilmiş, boşluk tablosu hazır, sonraki fazların kapsamı bu tabloya göre güncellenmiş.

Roslyn LS'in bilinen tuhaflığı: standart LSP dışında, proje yükleme ve `restore` gerektiğini bildiren özel mesajlar kullanıyor. Generic bir LSP istemcisinde bunlar karşılanmadığı için dış kütüphanelerde hover/diagnostic eksik kalabilir; plugin'in ilk somut işi bu mesajları ele almak olacak.

## Geliştirme fazları

Toplam tahmin akşam/hafta sonu temposunda 7-9 ay. Faz 1-5 plugin reposunda, Faz 6-7 fork reposunda yapılır. Her dil ayrı bir sürüm olarak çıkabilir: ilk public sürüm (v0.1) Faz 1, 2, 6 ve 7 ile Java, Kotlin, Python, Flutter ve .NET'i kapsar; Go, frontend ve PHP sonraki sürümlerde eklenir.

### Faz 1: Ortak dil altyapısı (3 hafta)

- [x] Gradle multi-module plugin reposu: `core` + dil modülleri; LSP4IJ'ye bağımlılık
  - 8 Kasım 2026: `core` ve `go` modülleri derleniyor, 9 test geçiyor. `core` her dil plugin'ine gömülü (embedded) content module olarak giriyor; `plugin.xml` içindeki `<content>` girdisi şart.
- [x] SDK bulucu: `dotnet`, `go`, `php`, `node`, `flutter` yollarını PATH'ten bul, ayar ekranında değiştirilebilsin
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `core/sdk/ToolLocator.kt` PATH'i ve sabit dizinleri arıyor. Ayar ekranı ve Flutter bulucusu yok.
  - Yazıldı (10 Kasım 2026, ReStudio-langs fe516fb), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026, ReStudio-langs 693e683 ile Tools grubuna taşındı): Settings > Tools > ReStudio Tools her aracın yolunu gösterir ve değiştirir. Diller araçlarını `toolProvider` extension point'iyle kaydeder. Flutter SDK bulucusu eklendi.
- [x] Language server yöneticisi: sürümü sabitlenmiş server'ları ilk kullanımda kur (`dotnet tool`, `go install`, `npm`, `.phar`), güncellemeyi bilinçli yap
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): kurulum kodu yok. Araçlar sadece PATH'te ya da `~/.restudio-dev/tools` altında aranıyor.
  - Yazıldı (10 Kasım 2026, ReStudio-langs fe516fb), derlendi, test edilmedi: `ToolInstaller` sabit sürümü ilk kullanımda kurar (npm, `go install`, `dotnet tool`, SHA-256 kontrollü indirme); önce kullanıcıya sorar. Henüz hiçbir dil modülü çağırmıyor.
  - 15 Kasım 2026 (ReStudio-langs 9fc5475): .NET, Go ve PHP server'larını sabit sürümle `Tool` olarak kaydediyor. Sürümler: Roslyn LS 5.13.0-1.26514.10, csharp-ls 0.28.0, gopls v0.24.0, Phpactor 2026.10.07.0 (PHAR, SHA-256 ile). Server factory'leri `ManagedServers.find` çağırıyor. Server eksikse bildirim "Install" önerir; kurulumdan sonra LSP4IJ server'ı yeniden başlar.
  - Kontrol edildi: üç tarifin komutu elle çalıştı (`dotnet tool install`, `go install`, PHAR indirme ve SHA-256). Go, .NET ve PHP testleri geçti (68 test), yeni `GoToolsTest` dahil. Test kopyasında (macOS, build 1020) Phpactor yokken IDE `phpactor` komutunu denedi. Sabit PHAR yerindeyken server `php …/phpactor/2026.10.07.0/phpactor.phar language-server` ile başladı.
  - Yayınlandı (15 Kasım 2026): ReStudio-langs `v0.2.3` ve ReStudio `restudio/v0.2.2` (build 263.7307.1021, `e2cfee34a321`). CI release run yeşil, Linux smoke test dahil. `updates.xml` 1020 → 1021 patch'ini ve tam paket satırlarını içeriyor. İndirilen macOS `.sit` SHA-256, `codesign` ve Gatekeeper kontrolünden geçti (Notarized Developer ID). `smoke-test.sh` bundled plugin'leri hatasız yükledi. Kurulu IDE'de "Update and Restart" 1020 → 1021 patch'ini kurdu ve IDE 1021 ile açıldı; imza geçerli kaldı (15 Kasım 2026).
  - Yayınlandı (16 Kasım 2026): ReStudio-langs `v0.2.4` ve ReStudio `restudio/v0.2.3` (build 263.7307.1022, `67a220251dce`). Mac job'ı macOS arm64 runner kapasitesi yüzünden kuyrukta defalarca iptal oldu; run 20. denemede yeşil bitti. `updates.xml` 1022'yi içeriyor. İndirilen macOS `.sit` SHA-256, Gatekeeper (Notarized Developer ID) ve `stapler validate` kontrolünden geçti. `smoke-test.sh` bundled plugin'leri hatasız yükledi (17 Kasım 2026). Kontrol edilmedi: kurulu IDE'de 1021 → 1022 güncellemesi.
  - Yayınlandı (17 Kasım 2026): ReStudio-langs `v0.2.5` (`9a2c0a5`, PHP static runtime ve Docker) ve ReStudio `restudio/v0.2.4` (build 263.7307.1023). Tüm langs testleri geçti. CI release run ilk denemede yeşil. `updates.xml` 1023'ü içeriyor. İndirilen macOS `.sit` SHA-256, Gatekeeper (Notarized Developer ID) ve `stapler validate` kontrolünden geçti; `smoke-test.sh` bundled plugin'leri hatasız yükledi. Kontrol edilmedi: kurulu IDE'de güncelleme, PHP Docker akışı ve static PHP indirmesi IDE içinde.
  - Yayınlandı (17 Kasım 2026): ReStudio-langs `v0.2.6` (`e11f64b`) ve ReStudio `restudio/v0.2.5` (build 263.7307.1024, `9a6db74cc284`). PHP declaration adına Cmd+click artık dosyanın başına gitmiyor, usages açılıyor. Docker modunda istek URI'leri container yoluna çevriliyor. Vendor rename filtresi artık çalışıyor. Kontrol edildi: 153 langs testi, IDE script testleri (build 1022, call ve declaration tıklaması), `fetch-bundled-plugins.sh` hash doğrulaması. CI release run ilk denemede yeşil, smoke test dahil. `updates.xml` 1024'ü içeriyor. İndirilen `.sit` ve DMG içindeki uygulama SHA-256, Gatekeeper (Notarized Developer ID) ve `stapler validate` kontrolünden geçti; `.sit` içinde `php-0.2.6` var. DMG dosyasının kendisi imzasız; içindeki uygulama imzalı. Kontrol edilmedi: Docker modunda IDE içi tıklama, Cmd+hover vurgusunun kelimeye inmesi, kurulu IDE'de 1023 → 1024 güncellemesi.
  - Yayınlandı (17 Kasım 2026, build 263.7307.1025, run 44083880861): ReStudio-langs `v0.2.7` (`31dabac`) ve ReStudio `restudio/v0.2.6`. PHP dosyalarında sticky lines ve breadcrumbs blokları gösteriyor: closure (örneğin Slim route'ları), `if`, `try`, class ve metot. `PhpScopes` süslü parantezleri string, heredoc, yorum ve `<?php` dışındaki metni atlayarak eşler. Kontrol edildi: 158 langs testi, IDE script'i (build 1022, route dosyasında `$app->group`, `$app->post` ve `try` üstte yapışık). Kontrol edilmedi: büyük dosyalarda performans, `{` ile açılmayan alternatif söz dizimi (`if: ... endif;`). Mac job runner bulana kadar 13 deneme sürdü. `.sit` SHA-256, `spctl` (Notarized Developer ID) ve `stapler validate` geçti. İçinde `php-0.2.7.jar` var, `updates.xml` 1025 gösteriyor. IDE içinden güncelleme denenmedi.
  - Hazırlandı (10 Aralık 2026): ReStudio-langs `v0.2.8` (`80ba1ab`) ve ReStudio `restudio/v0.2.7`. IDE eksik her aracı sormadan kurar: .NET SDK 10.0.405, Go 1.27.5, Node.js 26.15.0, dil server'ları, netcoredbg, js-debug ve web server'ları. Bir tarif başka bir araç istiyorsa o araç önce kurulur. Araç yokken server çıplak komut adıyla başlamaz. Arşivler macOS ve Linux, arm64 ve x64 için ayrıdır. Sebep: M4'te .NET SDK yoktu ve C# server'ları kurulamadı. Kontrol edildi: 168 langs testi, M1'de .NET SDK, Node, csharp-ls, js-debug ve web server'larının gerçek kurulumu; sadece managed node PATH'teyken CSS ve Tailwind server'ları `initialize`'a cevap verdi. Kontrol edilmedi: IDE içinde kurulum, M4, Linux, macOS Intel.
  - Yayınlandı (10 Aralık 2026): `restudio/v0.2.7`, build 263.7307.1026, CI run 48565512298 ilk denemede yeşil. `updates.xml` 1026 gösteriyor ve 1025'ten patch içeriyor. Kontrol edildi: `.sit` SHA-256 `updates.xml` ile aynı; Gatekeeper "Notarized Developer ID" diyor; `stapler validate` geçti; uygulamadaki dil plugin'leri 0.2.8; `fork/smoke-test.sh` macOS'ta geçti. Kontrol edilmedi: IDE'den patch ile güncelleme, Linux'ta smoke test (CI'da Linux smoke test geçti), M4'te C# kurulumu.
  - Hazırlandı (10 Aralık 2026): ReStudio-langs `v0.2.10` (`7a8aa51`) ve ReStudio `restudio/v0.2.8`. İçinde Faz 8 ve Faz 10'dan altı iş var (aşağıdaki maddeler). Düzeltme: bir PC'de PATH'te eski .NET SDK vardı ve Roslyn LS kurulumu "uses unsupported runner ''" ile durdu. Roslyn LS 5.x yeni tool formatında ve .NET 10 SDK ister. Artık IDE sadece SDK'sı 10 ya da üstü olan dotnet'i kullanır, yoksa managed SDK'yı kurar (`Tool.accepts`). Kontrol edildi: 220 langs testi. Kontrol edilmedi: eski SDK'lı makinede gerçek kurulum.
  - Yayınlandı (11 Aralık 2026, build 263.7307.1028, run 48656843302): ReStudio-langs `v0.2.12` ve ReStudio `restudio/v0.2.9`. v0.2.12, v0.2.11'e ek olarak projenin istediği .NET runtime'ını kurar: net9.0 bir uygulama managed SDK 10 ile debug'da "You must install or update .NET" ile duruyordu (gerçek kurulumda bulundu). IDE artık ReStudio sürümünü gösterir (About, güncelleme ekranı, Finder); ayar klasörü `ReStudio2026.3` olarak kalır. Önceki içerik: İçinde Faz 8'in kalan işleri, kalite altyapısı (128 vaka, probe ve IDE seviyesi) ve onun bulduğu düzeltmeler var. SDK tarifleri: PHP 8.5.8, Composer 2.11.4 ve Flutter 3.50.2 de eksikse kurulur. Kontrol edildi: 359 langs testi. Release sonrası: aarch64 .sit SHA-256 updates.xml ile aynı, "Notarized Developer ID", stapler geçti, Info.plist ve product-info 0.2.9, langs plugin'leri 0.2.12, smoke test geçti, 1027 → 1028 patch var. Kontrol edilmedi: değişikliklerin IDE'de elle denenmesi, Linux, macOS Intel.
  - Yayınlandı (11 Aralık 2026, build 263.7307.1029, run 48766411236, 3. deneme): ReStudio-langs `v0.2.13` (`a7da689`) ve ReStudio `restudio/v0.2.10`. 1. denemede runner bağlantısı koptu, 2. denemede Mac job'ı runner bulamadan iptal oldu. Release sonrası: `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist ve product-info 0.2.10, dotnet 0.2.13, updates.xml 1029 ve 1028'den patch, macOS smoke test geçti. C# dosyalarındaki `///` yorumları editörde okunur biçimde gösterilir ("Render documentation comments" ayarı ya da gutter ikonu). Kontrol edildi: dotnet modülünün 93 testi, editörün render item'ları test içinde. Kontrol edilmedi: render'ın IDE'de gözle denenmesi.
  - Yayınlandı (12 Aralık 2026, build 263.7307.1030, run 48810591818, 10. deneme): ReStudio-langs `v0.2.14` (`7d135b7`) ve ReStudio `restudio/v0.2.11` (`58165fd58f76`). İlk kez `dev.restudio.data` plugin'i bundle edildi (Faz 11): PostgreSQL, MySQL/MariaDB, SQLite, Oracle, SQL Server, Redis, MongoDB, Cassandra, Kafka ve Elasticsearch/OpenSearch; TLS, SSH tunnel ve jump host. `fork/smoke-test.sh` artık bu plugin'i de bekler. Mac job'ı 9 kez macOS runner bulamadan iptal oldu. Paralelde Mac'ten lokal release denendi ve bırakıldı: ilk build `-Drestudio.version` olmadan yapıldı (uygulama 2026.3 gösterdi), sonraki build'ler Apple zaman damgası hatalarına takıldı (bkz. `ReStudioMacSigning` retry), son build'in Apple yüklemesi VPN üzerinden saniyede ~50 KB'a düştü; CI önce bitirdi. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist ve product-info 0.2.11, `data-0.2.14.jar` uygulamada, updates.xml 1030 ve 1029'dan patch, macOS smoke test geçti. Kontrol edilmedi: DB aracının IDE'de gözle denenmesi (Onur yayından sonraya bıraktı), IDE içinden güncelleme.
  - Yayınlandı (12 Aralık 2026, build 263.7307.1031, run 48959589260, ilk denemede): ReStudio-langs `v0.2.15` (`de620fd`) ve ReStudio `restudio/v0.2.12` (`17a7af7d03b8`). Data plugin'i connection string ve cluster desteği alır (Faz 11). Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.12, `data-0.2.15.jar` uygulamada, updates.xml 1031 ve 1030'dan patch, CI smoke test geçti. Kontrol edilmedi: URL alanının IDE'de gözle denenmesi, IDE içinden güncelleme, Linux.
  - Yayınlandı (12 Aralık 2026, build 263.7307.1034, run 49024686445, ilk denemede, `main` üzerinden dispatch): ReStudio-langs `v0.2.16` (`eee0c04`, `2a789e4`) ve ReStudio `restudio/v0.2.13` (`2cb728416cad`). Declaration'a Cmd+click tüm dillerde usages gösterir (Go'da gopls semantic token göndermediği için çalışmıyordu); sticky lines ve breadcrumbs Go, C#, TS/JS ve CSS'e de geldi. Süre 52 dk (öncesi 1 sa 36 dk): `distributions` 12 dk (build cache'ten), imza + notarization 30 dk, Linux'ta mac patch'i `.dmg` ile paralel 4 dk. `updates.xml` 1031 → 1034 patch'lerini içerir. Kontrol edilmedi: yeni plugin davranışı IDE'de, notarytool wait'in hata sonrası tekrar denemesi (bu run'da hata olmadı).
  - Yayınlandı (13 Aralık 2026, build 263.7307.1037, run 49143949641, ilk denemede): ReStudio-langs `v0.2.19` (`7c46f72`) ve ReStudio `restudio/v0.2.16` (`72181f69dbdb`). Data plugin'i: kolon tipine göre hücre düzenleme ve kontrol, "Select Opened Object", ağaçta speed search, kapanabilen Environment bölümü, SQL Server bağlantı düzeltmesi, API key istemeyen AI sağlayıcıları, MongoDB 3.x ve Kafka düzeltmeleri. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", updates.xml SHA-256'ları dosyalarla aynı ve 1036'dan patch var, macOS ve CI smoke test geçti, yayınlanan uygulamadaki plugin ile MongoDB 3.6 ve ağaç UI testleri geçti. Kontrol edilmedi: IDE içinden güncelleme, Linux'ta yeni özellikler. `restudio/v0.2.14` ve `v0.2.15` için kayıt bu listeye yazılmadı.
  - Yayınlandı (14 Aralık 2026, build 263.7307.1039, run 49176552291, ilk denemede): ReStudio-langs `v0.2.21` (`0f38029`, `v0.2.20` dahil) ve ReStudio `restudio/v0.2.17` (`cbedd2f294f3`). Data plugin'i: MongoDB, Elasticsearch ve PostgreSQL array alanlarında tipe göre düzenleme, tablo klasörleri, ağaç filtre kutusu, Query Log, DataGrip'e yakın tablo görünümü, Databases paneli varsayılan olarak solda. `v0.2.20` ile ilk deneme (run 49161093780) bir Bazel bağımlılığı indirilemediği için düşmüştü. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.17, `data-0.2.21.jar` ve legacy Mongo bridge uygulamada, updates.xml SHA-256'sı `.sit` ile aynı ve 1037'den patch var, macOS ve CI smoke test geçti. Yayından önce 251 unit/Docker testi ve 22 UI testi geçti. Kontrol edilmedi: IDE içinden güncelleme, yayınlanan uygulamada yeni ekranlar, Linux aarch64.
  - Yayınlandı (14 Aralık 2026, build 263.7307.1040, run 49272359649, 2. denemede): ReStudio-langs `v0.2.22` (`a9f11e5`) ve ReStudio `restudio/v0.2.18` (`6d5726900808`). Data plugin'i: proje dosyalarında ve kodda görülen veritabanı bağlantılarını önerir; eklenen bağlantıyı bir daha önermez. İlk denemede macOS runner'ı bulunamadı, retry workflow'u tekrar çalıştırdı. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.18, `data-0.2.22.jar` uygulamada, `updates.xml`'de 1039'dan patch var, macOS ve CI smoke test geçti. Kontrol edilmedi: kurulu IDE'de güncelleme.
  - Yayınlandı (14 Aralık 2026, build 263.7307.1042, run 49319120012): ReStudio-langs `v0.2.25` (`15da968`; `v0.2.23` ve `v0.2.24` dahil) ve ReStudio `restudio/v0.2.20` (`9d378d57a066`). Çift tıklama kelimeyi seçer. Mute Breakpoints tüm dosyaların breakpoint'lerinde çalışır. PHP, MongoDB eklentisinin 1.x fonksiyonlarını ve include edilen dosyadaki değişkenleri tanır. Databases: ortam ve erişim bilgisi olan içe aktarma listesi, klavye kısayolları, AI için varsayılan "Schema and sample rows". Diff'te doc yorumları render edilir. `restudio/v0.2.19` iptal edildi ve hiç yayınlanmadı. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.20, `core-0.2.25.jar` uygulamada, `updates.xml`'de 1040'tan patch var, macOS ve CI smoke test geçti. Kontrol edilmedi: kurulu IDE'de güncelleme, gerçek .NET adapter'ında mute.
  - Yayınlandı (15 Aralık 2026, build 263.7307.1043, run 49369381303, 6. denemede): ReStudio-langs `v0.2.26` (`d62a89d`) ve ReStudio `restudio/v0.2.21` (`899635d2a533`). Databases ağacında işlemler seçili tüm satırlarda çalışır. Consul bağlantısı ve "Apply Environment" (`ReStudio-langs/docs/data-plan.md` 11.9 ve 11.10). İlk beş denemede GitHub boş macOS makinesi bulamadı. `fork-release-retry.yml` bu durumda kendisi yeniden dener; elle `gh run rerun` onunla çakışır ve onu düşürür. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.21, 7 dil plugin'i 0.2.26, `updates.xml`'de 1042'den patch var, macOS ve CI smoke test geçti. Kontrol edilmedi: kurulu IDE'de güncelleme, ACL açık, HTTPS'li veya SSH tünelli Consul, Linux aarch64.
   - Yayınlandı (15 Aralık 2026, build 263.7307.1044, run 49513155633, 2. denemede): ReStudio-langs `v0.2.27` (`83c6cf5`) ve ReStudio `restudio/v0.2.22` (`58fe337058a3`). Apply Environment'ta her dosyanın hedefi düzenlenir ve her Consul projesi için saklanır. İlk denemede GitHub boş macOS makinesi bulamadı, `fork-release-retry.yml` yeniden başlattı. Release sonrası: 8 dosya, `.sit` SHA-256 doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.22, 7 dil plugin'i 0.2.27, `updates.xml`'de 1043'ten patch var, macOS ve CI smoke test geçti. Kontrol edilmedi: kurulu IDE'de güncelleme, ACL açık, HTTPS'li veya SSH tünelli Consul, Linux aarch64.
   - Yayınlandı (15 Aralık 2026, build 263.7307.1048, run 49572203643): ReStudio-langs `v0.2.28` ve ReStudio `restudio/v0.2.23` (`d8b101597482`). Mac işi ilk kez iki makine tipiyle çalıştı, Intel 9 saniyede başladı. Toplam 1 sa 26,5 dk (v0.2.22: 1 sa 47 dk). İmza ve Apple onayı 48 dk, `.dmg` adımı 13,5 dk sürdü. İlk deneme (run 49552673637) `.dmg` adımında `hdiutil detach` yüzünden düştü. Release sonrası: 8 dosya, dört paketin SHA-256'sı doğru, "Notarized Developer ID", stapler geçti, Info.plist 0.2.23, 8 plugin 0.2.28, `updates.xml`'de 1044'ten patch var, macOS ve CI smoke test geçti. Kontrol edilmedi: kurulu IDE'de güncelleme, Linux aarch64'ün açılması.
   - Yayınlandı (16 Aralık 2026, build 263.7307.1049, run 49622567346): ReStudio-langs `v0.2.29` ve ReStudio `restudio/v0.2.24` (`2bcfc6fef1ae`). UI testleri ilk kez release içinde koştu, 8 bölümün 8'i ilk denemede geçti. Yayın işi `.dmg`'yi beklerken GitHub'ın tek bir 502 hatasıyla düştü. Hazır dosyalar aynı script'le (`fork/publish-release.sh`) tek seferlik bir workflow'dan yayınlandı. Doğrulandı: macOS `.sit` SHA-256, notarized, stapler, sürüm 0.2.24, `core-0.2.29.jar`, 1048 → 1049 patch kaydı. Bu sürümün macOS smoke test'i ve kurulu IDE'de güncellemesi yapılmadı.
   - Yayınlandı (16 Aralık 2026, build 263.7307.1052, run 49680460315 ve tek seferlik run 49691377596): ReStudio-langs `v0.2.30` (`3a2bcb5`) ve ReStudio `restudio/v0.2.30` (`177dc2c086c6`). İki tarafın numarası ilk kez aynı. Build 10 dakika sürdü (Bazel cache'i ile), UI testleri 8/8 geçti, imza ve Apple onayı yaklaşık 41 dakika. Üç sorun çıktı. (1) `linux-patches` Maven Central 429 ile düştü; `fork/make-patches.sh` artık bekleyip dener. (2) İki Mac makinesi de işi aldı, çünkü GitHub aynı adlı iki artifact'i kabul etti; `fork/mac-work.sh` artık en eski kaydı seçer ve `.dmg` hazırsa imza başlatmaz. (3) Release oluşturma 403 verdi: run sürerken `main`'e workflow değişikliği push'lanmıştı, tag varken de 403 geldi, hedef `main` verilince geçti. Doğrulandı: 8 dosya, `.sit` SHA-256, "Notarized Developer ID", stapler, Info.plist 0.2.30, 8 plugin 0.2.30, macOS ve CI smoke test, 1049 → 1052 Mac yaması 0.2.24 kopyasına uygulandı ve yayınlanan dosyayla aynı çıktı. Kontrol edilmedi: kurulu IDE'de "Update and Restart" düğmesi, Linux aarch64'ün açılması, düzeltilen Mac seçimi gerçek bir release'te.
   - Release süresi (16 Aralık 2026): Mac imzası run içinde dört tur dener (`fork-mac-sign.yml`). Build, yayınlanmayan çıktıları atlar (`fork/skipped-build-steps.txt`). UI testleri bu repoya Gradle cache'i yazmaz; 13 GB cache, Bazel cache'ini sildirmişti. Derleme sonrası paketleme 8,7 dakikadan 5,2 dakikaya indi (run 49636379756). Cache'li toplam süre henüz ölçülmedi.
   - `fork-release-retry.yml` kaldırıldı (16 Aralık 2026): Mac denemeleri artık release run'ının içinde. Dört turda (yaklaşık bir saat) makine gelmezse düşen job'lar elle yeniden çalıştırılır. Her tur önce önceki turun işi alıp almadığını artifact listesinden sorar; job output'u, matrix'in bir job'ı makine bulamayınca kayboluyordu (run 49636379756).
   - Güncelleme kontrolü (16 Aralık 2026): IDE her açılışta ve açıkken saatte bir bakar. Derlendi, IDE'de denenmedi.
   - [x] 2026.3.1 (karar 16 Aralık 2026): `restudio/v0.2.30` yayınlandıktan sonra upstream `idea/263.8311.190` (2026.3.1, kararlı) merge edilir. JetBrains'in Preview sürümleri hiçbir zaman kullanılmaz. Temel sürüm `idea/263.7307.200`. Deneme apply'ında iki dosya çakıştı: `IdeaApplicationInfo.xml` (sürüm satırı, her güncellemede çakışır) ve `MacDistributionBuilder.kt` (upstream yanındaki satırı değiştirdi). Yapıldı ve yayınlandı (16 Aralık 2026, `restudio/v0.2.31`, build 263.8311.1057, run 49739300946): iki çakışma çözüldü, `ReStudioPluginsTest` uyarlandı, Python plugin'i 263.8311.190 oldu. Doğrulandı: deneme build'i ve yayın build'inde UI testleri 8/8, smoke test, "Notarized Developer ID"; 0.2.30'un kopyasına yama (Mac 32 MB) uygulandı, sonuç yayınlanan uygulama ile aynı, imzası geçerli ve IDE açıldı. Kontrol edilmedi: kurulu IDE'de "Update and Restart", About ekranı ve örnek projeler elle, Linux aarch64 açılışı.
   - [x] Otomatik yayın (karar ve yapım 16 Aralık 2026): `main`'e push, yayın onayıdır. Plugin reposu: `test.yml`'in `plan` job'ı (`.github/plan-release.sh`) sürümü bulur, bütün testler geçince `release.yml` yayınlar. Bu repo: `fork-release.yml`'in `plan` job'ı (`fork/plan-release.sh`) en yeni plugin'leri `fork/bundled-plugins.tsv`'ye yazıp `main`'e push'lar, sürümü bulur ve tag'i açar; sürüm build job'ının adında görünür. `fork-plugin-check.yml` saatte üç kez yeni plugin sürümü arar ve bulursa bir yayın başlatır. IDE'yi veya plugin'leri değiştirmeyen push (doküman, test, workflow, `fork/*.sh`) yayın çıkarmaz. Plugin sürümü son IDE sürümünden yüksekse IDE o numarayı alır; değilse iki repodaki en yüksek yayınlanmış sürümün bir fazlasını alır. Plandan fark: tag yayın anında değil, başta açılır, çünkü GitHub, workflow dosyaları `main`'den farklı olan bir commit'e tag ve release açtırmaz (deneme run'ı 49692716014). Sürüm, yayınlanmış release'lerden hesaplanır; düşen bir yayın numara tüketmez, sonraki yayın o tag'i taşır. Aynı anda tek yayın çalışır, bekleyen push'lar tek yayında birleşir. Doğrulandı: iki repoda "yayın yok" yolu gerçek push ile; "değişiklik var, plugin eski" yolu GitHub'da dry run ile (`0.2.31` verdi); plugin kontrolü. Baştan sona ilk otomatik yayın `restudio/v0.2.31` oldu: push'tan yayına 1 saat 39 dakika, elle adım yok. Kontrol edilmedi: bot'un `main`'e push'u, tag taşıma. `fork/plan-release.sh` yalnızca GitHub Actions'ta çalışır, çünkü yerel klonun checkout'unu ve geçmişini değiştirir.
   - Yayınlandı (18 Aralık 2026, `restudio/v0.2.36`, build 263.8311.1068, run 50310096554; ReStudio-langs `54cf7ba`): veri araçlarında Graylog ve Kibana / OpenSearch Dashboards log kaynakları, ortak log ekranı (sorgu, histogram, alan listesi, filtreler, özelleştirilebilir tablo, kayıtlı görünümler, logdan koda, mesaj kalıpları), MCP log tool'ları; sunucu bağlantıyı kapatınca yeniden bağlanma. Run'ın sonucu `failure` görünür, çünkü yedek Mac imza job'ı iptal oldu; `release` job'ı geçti. Doğrulandı: UI testleri 9/9; Mac'te `.dmg` SHA-256, "Notarized Developer ID", stapler (uygulama), smoke test; `updates.xml`'de build 1068. Kontrol edilmedi: kurulu IDE'nin güncellemesi, `.sit` ve Linux paketlerinin indirilmiş kopyası; gerçek bir şirket Graylog veya Kibana sunucusu (testler Docker'daki Graylog 6.3/7, Kibana 9.5.7 ve OpenSearch Dashboards 2.19 ile).
   - Yayınlandı (18 Aralık 2026, `restudio/v0.2.37`, build 263.8311.1070, run 50360568642; ReStudio-langs `384d1d1`): eski Graylog sunucularıyla uyum (histogram `timeunit` yoksa views search pivot'una düşer, stream verilmezse "All messages", baştaki wildcard için MCP uyarısı). Run'ın sonucu `failure` görünür; `release` job'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.36'dan update patch'i (sonuç yayındaki uygulamayla birebir aynı, imza geçerli), smoke test; `updates.xml`'de build 1070. Kontrol edilmedi: Linux paketleri, gerçek bir şirket Graylog sunucusu (testler Docker'daki Graylog 5.1 ve 7 ile).
   - Yayınlandı (23 Aralık 2026, `restudio/v0.2.64`, build 263.8311.1115, run 51307920534; ReStudio-langs `v0.2.64`): Databases tool window sağda (eski projelerde açılışta bir kez sağa taşınır); bağlantı penceresinde Host alanı boş genişliği doldurur. Branch CI dört kez UI testlerinde düştü: Databases sağa geçince Project solda açık kalıyor ve editör daralıyor; testler editörü açtıktan sonra Databases'i kapatır, dar pencere testleri Databases'ten önce küçülür. İlk iki denemede GitHub bir saat içinde Mac makinesi vermedi; üçüncü deneme geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.63'ten update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.64, smoke test. Kontrol edilmedi: eski bir projede sağa taşımanın gerçek IDE'de görünüşü (yalnız kural unit testiyle), Linux paketleri.
   - Yayınlandı (23 Aralık 2026, `restudio/v0.2.63`, build 263.8311.1113, run 51170085922; ReStudio-langs `v0.2.63`): AI Agent'a opencode tarzı yan panel: oturum ve model, bağlam çubuğu, bu sohbet / bugün / bu ay / tüm sohbetler harcaması (günlük defter `restudio-agent/usage.json`), değişen dosyalar (+/−, diff), oturum listesi. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.62'den update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.63, smoke test. Kontrol edilmedi: gerçek NanoGPT hesabıyla harcama, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.62`, build 263.8311.1112, run 51169152579; ReStudio-langs `v0.2.62`): AI Agent'ta token ve harcama: input, cache read, cache write, output fiyatlarıyla hesap, yoksa servisin `usage.cost`'u, yoksa `estimated_cost`. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.61'den update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.62, smoke test. Kontrol edilmedi: gerçek NanoGPT hesabıyla harcama, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.61`, build 263.8311.1110, run 51124037040; ReStudio-langs `v0.2.61`): AI Agent sistem prompt'u ayardaki model adını verir (Qwen türevi "Claude" diyordu). Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.60'tan update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.61, smoke test. Kontrol edilmedi: gerçek NanoGPT modeliyle cevap, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.60`, build 263.8311.1109, run 51111162011; ReStudio-langs `v0.2.60`): 0.2.59'un RabbitMQ yönetim ekranları (Overview, Queues, Exchanges, Connections, Channels, kuyruk ve exchange detayı, MCP `rabbitmq_overview/queue/exchanges/connections`) ve Kubernetes bağlantısının port istememesi. `restudio/v0.2.59` IDE yayını yok: Mac imza makinesi bir saat içinde gelmedi, sonraki run yerini aldı. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.58'den update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.60, smoke test. Kontrol edilmedi: ekibin gerçek RabbitMQ'su ve çok node'lu cluster, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.58`, build 263.8311.1107, run 51080015377; ReStudio-langs `v0.2.58`): 0.2.57'nin Grafana alarm hataları, state geçmişi, instant/range PromQL ve panel verisi; Kubernetes kubeconfig yapıştırma. `restudio/v0.2.57` IDE yayını yok: Mac imza job'ı notarization'dan sonra `hdiutil: create failed - Resource busy` ile düştü, tekrarı 0.2.58 run'ı gelince iptal oldu. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.56'dan update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.58, smoke test. Kontrol edilmedi: yapıştırma penceresinin görünüşü, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.56`, build 263.8311.1105, run 51049224255; ReStudio-langs `v0.2.56`): Kubernetes bağlantı tipi (kubeconfig + context, her iş `kubectl` ile): namespace ve kaynak ağacı, kaynak listeleri ve detayları (overview, YAML, describe, events, logs, terminal), port-forward, MCP araçları `k8s_*`. ReStudio plugin güncellemeleri artık Help → Check for Updates'te de çıkar (`ReStudioPluginsComponentSource`). Plugin'ler branch push'tan ~22 dk sonra yayındaydı. Run'ın sonucu `failure` görünür, çünkü yedek Mac imza job'ı iptal edildi; `release` job'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.55'ten update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.56, smoke test. Kontrol edilmedi: gerçek EKS/GKE/AKS cluster'ları (yalnız Docker'daki k3s ile denendi), terminalde etkileşim, Check for Updates yolunun gerçek IDE'de görünüşü, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.55`, build 263.8311.1104, run 51036962780; ReStudio-langs `v0.2.55`): Grafana dashboard'ları (paneller, değişkenler, stat/timeseries/table/logs), alert kuralları, firing instance'lar, silence'lar ve annotation'lar; MCP araçları `grafana_dashboards`, `grafana_dashboard`, `grafana_alerts`, `grafana_annotations`. Plugin'ler branch push'tan ~36 dk sonra yayındaydı. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.54'ten update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.55, smoke test. Kontrol edilmedi: ekibin gerçek Grafana'sı, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.54`, build 263.8311.1102, run 50938939992; ReStudio-langs `v0.2.54`): Grafana bağlantı tipi (URL + service account token, Viewer yeter): metrik data source'ları için sorgu ekranı (PromQL/MetricsQL, grafik, seri tablosu, boşluklar), Loki için log ekranı (LogQL), MCP araçları `grafana_datasources`, `grafana_metrics`, `grafana_query`. Plugin'ler push'tan ~24 dk sonra yayındaydı (branch CI ilk denemede geçti: `DockerGrafanaTest` ve `GrafanaUiTest` dahil). Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.53'ten update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.54, smoke test. Kontrol edilmedi: ekibin gerçek Grafana'sı (yalnız Docker'daki Grafana 13.3 ile denendi), Grafana 9–12, Linux paketleri.
   - Yayınlandı (22 Aralık 2026, `restudio/v0.2.53`, build 263.8311.1100, run 50903939683; ReStudio-langs `v0.2.53`): plugin güncelleme kontrolü saatte bir; otomatik kontrol bir sürümü yalnızca bir kez bildirir, elle kontrol her seferinde gösterir. İlk "sadece plugin" yayını: branch push'tan plugin'lerin `plugins.json` ile yayında olmasına ~22 dk (branch CI 18,5 dk, `main` + yayın 3,3 dk). IDE run'ının ilk denemesinde `mac-patches` ve Intel imza job'ı düştü, tekrarında geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.52'den update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.53, smoke test. Kontrol edilmedi: 0.2.52 kurulu bir IDE'de 0.2.53 plugin bildiriminin gerçekten gelmesi, Linux paketleri.
   - Yayınlandı (21 Aralık 2026, `restudio/v0.2.52`, build 263.8311.1097, run 50882052076; ReStudio-langs `3dcacf2`): plugin güncelleme kontrolü IDE açılışında başlar (proje gerekmez); plugin manager `dev.restudio.` plugin'leri için "Cannot update plugins" uyarısı vermez. Langs `main` testleri atladı (branch'te geçmişti) ve 3,5 dk'da yayınladı. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.51'den update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.52, smoke test. Uçtan uca (yayınlanan uygulamanın geçici kopyası, yerel manifest): açılışta manifest okundu; kurulu 0.2.100 kopyaları yüklendi, uyarı yok; uygulamanın 11.329 dosyası değişmedi, imza geçerli. Kontrol edilmedi: karşılama ekranında bildirimin görünmesi (ekran kilitliydi), Linux paketleri.
   - Yayınlandı (21 Aralık 2026, `restudio/v0.2.51`, build 263.8311.1096, run 50797645041; ReStudio-langs `5dfd535`): ReStudio plugin'leri IDE yayını olmadan güncellenir (core plugin'i `plugins.json`'ı okur, kullanıcının plugin dizinine kurar); langs CI'da `ui / data` üç job'a bölündü (~40 dk → ~15 dk), branch'te geçen commit için `main` testleri tekrar koşmaz (~45 dk → ~3 dk); Graylog'da kayıtlı filtreli stream'in boş tablosu düzeldi (langs 0.2.50 ile geldi). Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", 0.2.49'dan update patch'i (birebir aynı, imza geçerli), 8 plugin 0.2.51, smoke test. Uçtan uca: bildirim → Update → Restart, 8 plugin 0.2.99 yüklendi, uygulama dosyaları değişmedi, imza geçerli; bu test "Cannot update plugins" uyarısını buldu (0.2.52'de düzeldi). `restudio/v0.2.50` IDE yayını yok: run'ı bir UI testinde düştü, tekrarı 0.2.51'in arkasına düştü ve iptal edildi; langs v0.2.50 yayında.
   - Yayınlandı (21 Aralık 2026, `restudio/v0.2.49`, build 263.8311.1093, run 50692042112; ReStudio-langs `d30e94a`): değişiklikleri AI Agent'a review ettirme (Commit ve Changes menüsü), terminal konsolunu (Shell Script run'ları) ve run sekmesinin "⋮" menüsünü AI Agent'a gönderme, Edit Code with AI için Cmd+\ kısayolu, gerçek modelle bulunan AI tamamlama düzeltmesi (baştaki boşluk ve fazla `}`). Branch ve `main` CI'ı geçti; yerel Qwen modeliyle canlı testler geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.48'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.49, smoke test. Kontrol edilmedi: Linux paketleri, gerçek bir npx MCP sunucusu.
   - Yayınlandı (20 Aralık 2026, `restudio/v0.2.48`, build 263.8311.1092, run 50679346280; ReStudio-langs `081309b`): editör sağ tık menüsünde AI Actions (Explain, Find Problems, Refactor, Write Tests, Write Docs), Edit Code with AI (diff önizlemesiyle), konsol çıktısını AI Agent'a gönderme. Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.47'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.48, smoke test. Kontrol edilmedi: Linux paketleri.
   - Yayınlandı (20 Aralık 2026, `restudio/v0.2.47`, build 263.8311.1090, run 50557456584; ReStudio-langs `f957414`): editörde yerel modelle AI satır içi kod tamamlama (llama.cpp `/infill`, yoksa `/v1/completions`; ayarlardan açılır, varsayılan kapalı). Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.46'dan update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.47, smoke test. Kontrol edilmedi: gerçek bir FIM modeliyle tamamlama, tamamlamanın UI testi, Linux paketleri.
   - Yayınlandı (20 Aralık 2026, `restudio/v0.2.46`, build 263.8311.1089, run 50546213265; ReStudio-langs `5930ce9`): AI Agent'a MCP sunucuları, sohbet özeti ve `/compact`, AI commit mesajı ve `get_changes`, IDE run configuration'larını listeleme ve çalıştırma (test sonuçlarıyla). Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.45'ten update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.46, smoke test. Kontrol edilmedi: gerçek bir npx MCP sunucusu, gerçek JUnit/pytest test sonuçları, Linux paketleri.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.45`, build 263.8311.1087, run 50530185386; ReStudio-langs `da8e923`): AI Agent'a `rename_symbol` aracı (IDE rename refactoring'i ile her kullanımı değiştirir) ve sohbete görsel ekleme. Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.44'ten update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.45, smoke test. Kontrol edilmedi: Linux paketleri.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.44`, build 263.8311.1085, run 50518989445; ReStudio-langs `f7ddcdb`): AI Agent'a `find_usages` aracı (IDE index'inden kullanım arama) ve editördeki hata için "Fix with AI Agent" aksiyonu. Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.43'ten update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.44, smoke test. Kontrol edilmedi: Linux paketleri.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.43`, build 263.8311.1082, run 50505889292; ReStudio-langs `68cce50`): AI Agent'a `find_symbol` aracı (IDE index'inden tanım arama) ve servisin döndürdüğü token sayılarıyla bağlam hesabı. Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.42'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.43, smoke test. Kontrol edilmedi: Linux paketleri.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.42`, build 263.8311.1080, run 50494020124; ReStudio-langs `1c5a593`): AI Agent'a `get_problems` aracı (IDE'nin dosya hataları; edit_file ve write_file sonucuna yeni hatalar eklenir), cevaptaki kod bloklarında Copy ve "Insert at Caret" linkleri. Branch ve `main` CI'ı geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.41'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), 8 plugin 0.2.42, smoke test. Kontrol edilmedi: Linux paketleri.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.41`, build 263.8311.1078, run 50484017159; ReStudio-langs `2f370ec`): AI Agent'ta model listesini sunucudan çekme ("Load Models"), her sohbete eklenen kullanıcı talimatları, girişte `@` ile proje dosyası seçip ekleme. Branch CI'ı geçti; `main` CI'ında `ui / tools` aralıklı düştü ve tek yeniden denemede geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.40'tan update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), smoke test. Kontrol edilmedi: Linux paketleri; gerçek IDE'de "Load Models" düğmesi.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.40`, build 263.8311.1076, run 50437450676; ReStudio-langs `058997b`): AI Agent'ta kalıcı sohbetler ve geçmiş, değişen dosyaların listesi ve geri alma, "Send to AI Agent" aksiyonu, proje talimat dosyaları (AGENTS.md vb.), izinli web araması ve sayfa okuma, GitHub kod araması (IDE'deki GitHub hesabının token'ı), Plan modu, canlı komut çıktısı, Retry ve Continue. v0.2.40 ve v0.2.41 için açılan iki branch tek sürümde birleşti. Branch CI'ında her seferinde başka bir test düştü (veri tablosu, Mongo, Redis, PHPStan, golangci-lint, Go debug); her test en az bir denemede geçti, düşen araç testleri lokalde geçti, `main` CI'ı ilk denemede geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.39'dan update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), smoke test; `updates.xml`'de build 1076. Kontrol edilmedi: Linux paketleri; IDE'deki gerçek GitHub hesabı, SearXNG sunucusu, gerçek 35B model.
   - Yayınlandı (19 Aralık 2026, `restudio/v0.2.39`, build 263.8311.1074, run 50417637885; ReStudio-langs `151acc7`): veri araçlarında yerel LLM ile çalışan AI Agent tool window'u (dosya okuma, arama, onaylı düzenleme, komut, SSH ile uzak komut), sohbete dosya ekleme (buton, Cmd+V, sürükle-bırak), onay modu seçici (Ask, Auto-edit, Full auto) ve modelin düşünme metninin ayrı gösterimi. `main` CI'ında `ui / tools` bir kez düştü, yeniden çalıştırınca geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.38'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), smoke test; `updates.xml`'de build 1074. Kontrol edilmedi: Linux paketleri; gerçek bir 35B model ve SSH hedefi ile ajan.
   - Yayınlandı (18 Aralık 2026, `restudio/v0.2.38`, build 263.8311.1072, run 50379905575; ReStudio-langs `99a185c`): MCP'ye Redis, Kafka, Elasticsearch, RabbitMQ, Graylog dashboard, Kubernetes pod log ve GitLab MR/pipeline tool'ları; veri araçlarında RabbitMQ bağlantısı ve Graylog dashboard ekranı; sunucu tarafı sorgu zaman aşımı (JDBC, Mongo `maxTimeMS`); ortam tahmini ve bağlantı bazında "AI reads only". `ui-tests / tools` (TypeScript debug, ilgisiz ve aralıklı) bir kez düştü, yeniden çalıştırınca geçti. Doğrulandı: `.sit` SHA-256, "Notarized Developer ID", stapler, 0.2.37'den update patch'i (sonuç yayındakiyle birebir aynı, imza geçerli), smoke test; `updates.xml`'de build 1072. Kontrol edilmedi: Linux paketleri; GitLab tool'ları gerçek bir GitLab sunucusuyla; RabbitMQ ve dashboard ekranları IDE'de elle.
   - Yayınlandı (17 Aralık 2026, `restudio/v0.2.35`, build 263.8311.1066, run 49963342680; ReStudio-langs `cbc6b33`): gitflow'da feature, bugfix, release ve support branch'leri, test branch'ine gönderme, hotfix'e alma, MR/PR sayfası; veri araçlarında proxy, Kubernetes ve AWS SSM tüneli, secret manager, Kerberos, harita görünümü. Run'ın sonucu `failure` görünür, çünkü yedek Mac imza job'ı iptal oldu; `release` job'ı geçti. Doğrulandı: UI testleri 9/9; Mac'te `.dmg` SHA-256, "Notarized Developer ID", stapler (uygulama), smoke test; `updates.xml`'de build 1066. Kontrol edilmedi: kurulu IDE'nin güncellemesi, `.sit` ve Linux paketlerinin indirilmiş kopyası; gerçek AWS, Azure, GCP ve Entra ID hesapları.
   - Yayınlandı (17 Aralık 2026, `restudio/v0.2.34`, build 263.8311.1064, run 49934753902; ReStudio-langs `a8e7854`): debugger'ın günlük kullanım düzeltmeleri (dört dil, yamalı netcoredbg `restudio.3`). Run'ın sonucu `failure` görünür, çünkü yedek Mac imza job'ı iptal oldu; `release` job'ı geçti. Doğrulandı: UI testleri 9/9; Mac'te `.dmg` SHA-256, "Notarized Developer ID", stapler (uygulama), smoke test; `updates.xml`'de build 1064. Kontrol edilmedi: kurulu IDE'nin güncellemesi, `.sit` ve Linux paketlerinin indirilmiş kopyası.
   - Yayınlandı (16 Aralık 2026, `restudio/v0.2.33`, build 263.8311.1062, run 49882353691; ReStudio-langs `3208efb`): Evaluate atama, statement, `throw` ve lokal fonksiyon çalıştırır; metindeki dosya yoluna Cmd+click dosyayı açar; C#'ta F8 fonksiyondan çıkınca çağıran fonksiyonda durur (yamalı netcoredbg). Run'ın sonucu `failure` görünür, çünkü dört Mac imza job'ı GitHub'da iptal oldu; `macos-15-intel` imzaladı ve `release` job'ı geçti. Doğrulandı: UI testleri 9/9, Linux smoke test; Mac'te `.dmg` SHA-256, "Notarized Developer ID", stapler, `codesign`, smoke test; `updates.xml`'de build 1062. Kontrol edilmedi: kurulu IDE'nin güncellemesi, `.sit` ve Linux paketlerinin indirilmiş kopyası.
   - Yayınlandı (16 Aralık 2026, `restudio/v0.2.32`, build 263.8311.1060, run 49805030603; ReStudio-langs `v0.2.32`, `88aa796`): debug'da Evaluate penceresi bütün dillerde öneri verir ve "View" tam değeri açar, PHP'de Xdebug dinleme (Debug ve Servers ayar sayfaları, aynı anda gelen her istek için bir debug sekmesi), bütün ReStudio ayarları `ReStudio` grubunda, MCP Consul key ve value'larını verir. Build 11 dakika sürdü. Yayın iki nedenle uzadı. (1) GitHub iki turda (30 dakika) Mac makinesi bulamadı, üçüncü turda buldu; Apple onayı dahil imza adımı yaklaşık 40 dakika sürdü. (2) Spring UI testi Maven Central 429 yüzünden başlayamadı: Gradle plugin deposu Maven Central'a yönlendiriyor. Run bitince sadece düşen job'lar yeniden başlatıldı ve test geçti. ReStudio-langs `67e9581` mirror'ı plugin deposunun önüne koydu. Doğrulandı: UI testleri 9/9, Linux smoke test; Mac'te `.dmg` ve `.sit` SHA-256, "Notarized Developer ID", stapler, `codesign`, smoke test; `updates.xml`'de build 1060 ve 1057'den yama (9 MB). Kontrol edilmedi: kurulu IDE'nin güncellemesi, Linux paketlerinin indirilmiş kopyası.
   - [ ] Beklemede, kullanıcı düşünecek (16 Aralık 2026): stable ve beta güncelleme kanalı, çakışma yoksa ve testler geçerse beta yayınlayan workflow. O zamana kadar JetBrains'in kararlı sürümleri `fork/upstream-sync.sh` ile elle alınır. Script Preview ve RC tag'lerini atlar (`IdeaApplicationInfo.xml`, `suffix`).
  - Kurulu IDE'de denendi (15 Kasım 2026, build 1021): Phpactor yokken PHP projesinde "Install" bildirimi çıktı. Onur tıkladı. PHAR SHA-256 ile indi ve server `php …/phpactor.phar language-server` ile yeniden başladı. Bildirimden önce LSP4IJ, `phpactor` komutu bulunamadığı için log'a hata yazıyor.
  - Debugger tarifleri (15 Kasım 2026, ReStudio-langs cfad69e): Delve v1.27.2 (`go install`) ve netcoredbg 3.2.0-1092 (Samsung macOS arm64 zip, SHA-256 ile). Go ve .NET debug launch'ları `ToolInstaller.findOrOffer` çağırıyor. Go launch'unda proje yok, bu yüzden bildirim aktif pencerede çıkar. Kontrol edildi: Go 23 ve .NET 39 test geçti; `dlv` tarifi elle çalıştı; zip SHA-256 upstream release ile aynı. Kontrol edilmedi: IDE'de debugger bildirimi ve kurulumu. Web server'ları henüz tarif almadı (frontend en sonda).
- [x] Ortak debug katmanı: bir run configuration'dan DAP adapter'ı başlatma (LSP4IJ DAP üzerine)
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `core/dap/DapLaunch.kt` ve `FileDebugAdapterFactory.kt`; dört dil de kullanıyor.
- [x] Ortak test adaptörü: dış test çıktısını (TRX, `go test -json`, JUnit XML) IntelliJ test penceresine bağlama
  - Kapatıldı (10 Aralık 2026): Translator'lar kodda: TRX (`TrxReport`), `go test -json` (`GoTestJsonTranslator`), JUnit XML (`JUnitXmlTranslator`, ReStudio-langs fe516fb), Vitest, Jest, PHPUnit ve Pest. Test locator'lar da var (`FileLineLocator`, `DirectoryTestLocator`, `PhpQnLocator`). Flutter testleri bundled Flutter plugin'inin kendi runner'ıyla çalışır. Kontrol edilmedi: bu kapanış için testler yeniden çalıştırılmadı.
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): TRX, Vitest ve PHPUnit translator'ları yazılmış. Eksik: JUnit XML ve Flutter.
  - Ortak katman yazıldı (8 Kasım 2026): `core`'daki `TestEventTranslator` bir runner satırını id tabanlı TeamCity mesajlarına çeviriyor. Her dil sadece kendi translator'ını veriyor.
  - Go bitti: `go test -json` translator'ı alt testleri, skip, panic ve derleme hatasını işliyor. Go Test run configuration'ı LSP4IJ DAP configuration'ından türüyor. Run test penceresini açıyor, Debug Delve'i başlatıyor.
  - Açık: TRX, Vitest, PHPUnit ve Flutter translator'ları. Test penceresinden koda gitme (test locator).
  - Yazıldı (10 Kasım 2026, ReStudio-langs fe516fb), derlendi, test edilmedi: `JUnitXmlTranslator` eklendi. Flutter translator'ı yok.
- [x] Ortak gutter ikonları (▶ Run / Debug): LSP4IJ, LSP dillerinde PSI kurmadığı için bu ikonları koymuyor. `textDocument/documentSymbol` cevabından giriş noktalarını ve testleri bul. `RunLineMarkerContributor` ile ikonu koy, `RunConfigurationProducer` ile run configuration'ı üret. Her dil sadece kuralı verir: Go'da `package main` + `func main` ve `func TestX(t *testing.T)`, C#'ta `Main` ve `[Fact]`, PHP'de `test_` metotları, Dart'ta `main` ve `test()`.
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): dört dilin dedektörü `core/entrypoints/` üzerinde çalışıyor.
  - Fork build'inde denendi (8 Kasım 2026): LSP4IJ ile Go dosyasında ▶ yok. Kullanıcı DAP run configuration'ını elle ekleyip launch JSON'unu yazmak zorunda. Delve şablonunun varsayılanı `"program": "${file}"`; kütüphane dosyasında bu ayar çalışmıyor.
  - Go prototipi yazıldı (8 Kasım 2026). Giriş noktalarını şimdilik regex buluyor, `documentSymbol` değil. Sebep: ikon gopls başlamadan görünmeli.
  - TextMate dosyası tek bir PSI leaf: TextMate parser'ı boş bir lexer kullanıyor. `RunLineMarkerContributor` bu yüzden sadece ilk satıra ikon koyabilir. Çözüm: `core`'daki `EntryPointLineMarkerProvider` her giriş noktası için ayrı bir marker ekliyor. Run aksiyonları giriş noktasını `EntryPointLocation` içinde taşıyor.
  - Platform testlerinde tam highlighting çalıştırılmamalı. LSP4IJ adımları test ortamında gopls cevabını sonsuza kadar bekliyor. Testler provider'ı doğrudan çağırıyor.
  - Fork IDE'sinde elle denendi (8 Kasım 2026): Go'da ▶ ikonu, Run ile test penceresi ve Debug ile breakpoint çalışıyor.
  - Debug için üç LSP4IJ kuralı öğrenildi:
    - Delve, `go test -c` komutunu kendi çalışma klasöründe çalıştırıyor. Her launch `dlvCwd` vermeli.
    - Editör bir breakpoint'e ancak bir debug adapter dosyayı kabul ederse izin veriyor. Delve, `debugAdapterServer` olarak kayıtlı.
    - Oturum bir breakpoint'i ancak run configuration'ın `serverId` değeri doluysa gönderiyor. Boş `serverId` breakpoint'i çizik gösteriyor.
  - Açık: diğer dillerin kuralları.
- [x] Status bar'da server durumu, LSP/DAP trace log ekranı
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): LSP trace'i debug log açıkken dosyaya yazılıyor. Status bar widget'ı, trace ekranı ve DAP trace'i yok.
  - Yazıldı (10 Kasım 2026, ReStudio-langs fe516fb), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): Status bar widget'ı LSP4IJ server'larını gösterir; Help > Diagnostic Tools > Open LSP Trace. DAP trace'i yok. Sunucu yokken widget `LSP 0/0` gösterir (693e683).
- [x] New Project sihirbazı: her dil kendi proje şablonunu versin (istek: Onur, 10 Kasım 2026). Python, Dart ve Flutter kendi kayıtlarını yapıyor. ReStudio-langs'teki dört modülün hiçbiri `moduleBuilder` ya da `newProjectWizard.*` kaydetmiyor; bu yüzden Go, .NET, PHP ve web dilleri sihirbazda yok.
  - Yazıldı (10 Kasım 2026, ReStudio-langs a29be74, 4a23591, 87b9118, 08eb06c), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): Go (`go mod init`), .NET (console, classlib, xunit), web (Vite React/Vue/vanilla, Node.js) ve PHP (Composer, Laravel) generator'ları `newProjectWizard.generator` ile kayıtlı.

- Test (10 Kasım 2026, ReStudio-langs dfa2265): `./gradlew test` 72 testin hepsini geçti (Go 21, .NET 25, web 18, PHP 8). İlk çalıştırmada 32 test düştü: core'un `messages/CoreBundle.properties` dosyası platformun aynı adlı dosyasını gizliyordu; ad `ReStudioCoreBundle` oldu. Fork build'i (263.7307) beş plugin ve LSP4IJ ile Go projesini açtı ve kapattı; log'da `SEVERE` ve plugin uyarısı yok. Elle denenmedi: New Project ekranları, ReStudio Tools ayarları, kurulum bildirimi, status bar widget'ı, NuGet penceresi ve yeni run configuration'lar.

**Bitti kriteri:** Yeni bir dil eklemek = server tanımı + kurulum tarifi + run/debug/test adaptörü; ortak kod tekrar yazılmıyor.

### Faz 2: C# ve .NET (8-10 hafta)

- [x] Roslyn LS entegrasyonu; özel mesajlar (solution/proje yükleme, `restore` isteği)
  - Yazıldı (10 Kasım 2026, ReStudio-langs 4a23591), derlendi, test edilmedi: Probe kaydı: Roslyn LS restore isteği göndermiyor, restore'u kendisi yapıyor. İstemci otomatik restore'u açar ve yükleme hatalarını bildirir; Tools > .NET'te elle restore var.
- [x] `.sln`/`.slnx`/`.csproj` okuma (`dotnet msbuild -getProperty/-getItem`), proje → modül eşleme, solution görünümü
  - Kapatıldı (10 Aralık 2026): Solution görünümü Faz 10'da yapıldı ve test edildi (`SolutionViewTreeTest`, ReStudio-langs bfaf179).
  - Yazıldı (10 Kasım 2026, ReStudio-langs 4a23591), derlendi, test edilmedi: `dotnet msbuild -getProperty/-getItem` cache'li; her proje bir modül, `ProjectReference` modül bağımlılığı. Solution görünümü yok.
- [x] `dotnet build`/`run` run configuration'ı, `launchSettings.json`, tıklanabilir build hataları
  - Yazıldı (10 Kasım 2026, ReStudio-langs 4a23591), derlendi, test edilmedi: `launchSettings.json` profilleri ve tıklanabilir build hataları eklendi.
- [x] netcoredbg ile debug ve attach
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `dotnet/debug/` ve `DotnetAttach*` dosyaları.
  - İlk dilim (8 Kasım 2026): `dotnet` plugin'i. Roslyn LS `solution/open` ile yükleniyor. `Main` ve top-level statements için ▶ var. Run `dotnet run`, Debug ise `dotnet build` ve netcoredbg ile çalışıyor. Debug fork IDE'sinde elle denendi ve breakpoint'te duruyor.
  - Test debug'ı ve attach yazıldı (8 Kasım 2026). Test debug'ı `dotnet test`'i `VSTEST_HOST_DEBUG=1` ile başlatıyor, sonra netcoredbg bekleyen testhost'a bağlanıyor. "Attach to Process" listesi .NET süreçleri için netcoredbg sunuyor. Test debug'ı fork IDE'sinde elle denendi ve breakpoint'te duruyor.
  - LSP4IJ'de "adapter'ı başlat, sonra attach et" modu yok: ATTACH modu süreç başlatmıyor. Descriptor LSP4IJ'ye LAUNCH, DAP istemcisine ATTACH veriyor.
  - Platform, debug state'ini before-run adımlarından önce istiyor (`AsyncProgramRunner.execute`) ve her adıma environment'ın bir kopyasını veriyor. Before-run adımında oluşan bir değer, `executionId` ile ve oturum başlarken alınmalı.
  - Platform `*.cs` dosyalarını kendi yerleşik "C#" custom file type'ına bağlıyor (`defaultFileTypes.xml`, dil `TEXT`). C# için gutter provider'ı `TEXT` dili için de kayıtlı. Faz 7'de fork bu eşlemeyi kaldırıp C#'ı TextMate'e verebilir.
  - Roslyn code lens komutları (`dotnet.test.run`, `roslyn.client.peekReferences`) IDE aksiyonu olarak karşılanıyor. Başlıkları sistem dilinde geliyor.
- [x] `dotnet test` + TRX ile xUnit/NUnit/MSTest test penceresi, test gutter ikonları
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `DotnetTestRunConfiguration`, `DotnetConsoleTranslator`, `TrxReport`.
  - İlk dilim: xUnit, NUnit ve MSTest metotlarında ▶ var. Teste çift tıklayınca koda gidiliyor.
  - Test ağacı konsol logger'ının sonuç satırlarından doluyor (`console;verbosity=normal`). VSTest bu satırları çalışma boyunca toplu yazıyor. TRX yedek: konsolda sonuç satırı yoksa ağacı o dolduruyor.
- [x] NuGet tool window (arama, ekleme, güncelleme)
  - Yazıldı (10 Kasım 2026, ReStudio-langs 4a23591), derlendi, test edilmedi: Arama, ekleme, güncelleme, kaldırma. Güncellemede sürüm seçimi yok.

**Bitti kriteri:** ASP.NET Core solution'ı yazılıyor, çalışıyor, test ediliyor, debug ediliyor; async metotlarda step doğru ilerliyor.

### Faz 3: Go (3 hafta)

- [x] gopls entegrasyonu; `go.mod`/`go.work` → modüller
  - Yazıldı (10 Kasım 2026, ReStudio-langs a29be74), derlendi, test edilmedi: `go.work` `use` dizinleri content root olur; `modules.txt`'li `vendor/` exclude edilir.
- [x] `go build`/`go run` run configuration'ı
  - Yazıldı (10 Kasım 2026, ReStudio-langs a29be74), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): Yeni "Go Application" tipi `go build` ile çalıştırır; `file.go:line` link olur. Debug Delve ile kalır.
- [x] `go test -json` ile test penceresi ve gutter ikonları
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `go/test/` dosyaları ve `GoLineMarkerProvider`.
- [x] Delve (`dlv dap`) ile debug
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `DelveDescriptorFactory.kt`, `GoLaunches.kt`.
- [x] `gofmt`/`goimports` formatlama (gopls üzerinden)
  - Yazıldı (10 Kasım 2026, ReStudio-langs a29be74), derlendi, test edilmedi: Kaydederken gopls `source.organizeImports`; Optimize Imports da çalışır.

**Bitti kriteri:** `go.work` kullanan çok paketli bir Go servisi çalışıyor, test ve debug ediliyor.

### Faz 4: Frontend (4-5 hafta)

- [x] TS/JS için vtsls; TS 7 projelerinde projenin kendi `tsc --lsp` server'ı. HTML, CSS, JSON için vscode-langservers-extracted
  - Yazıldı (10 Kasım 2026, ReStudio-langs 87b9118), derlendi, test edilmedi: HTML, CSS, JSON server'ları; TypeScript 7 projesinde `tsc --lsp` (Vue projesi vtsls'de kalır).
- [x] Vue LS: `tsserver/request` mesajlarını `@vue/typescript-plugin` yüklü vtsls'ye köprüle (Faz 0 bulgusu). Angular LS, Tailwind CSS LS
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `web/lsp/VueBridge.kt`, `AngularServerFactory`, `TailwindServerFactory`. JSX'te Tailwind açık.
- [x] ESLint LS ve Prettier ile formatlama
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `web/lsp/EslintSupport.kt`, `web/ide/PrettierFormattingService.kt`.
- [x] `package.json` script'leri için run configuration (npm, pnpm, yarn, bun); `node_modules/.bin` çözümü
  - Yazıldı (10 Kasım 2026, ReStudio-langs 87b9118), derlendi, test edilmedi: `node_modules/.bin` PATH'te ilk sırada.
- [x] vscode-js-debug ile Node ve Chrome debug
  - Yazıldı (10 Kasım 2026, ReStudio-langs 87b9118), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): "Chrome (js-debug)" run configuration'ı. Gutter'dan üretilmiyor.
- [x] Vitest/Jest sonuçlarını test penceresine bağlama
  - Yazıldı (10 Kasım 2026, ReStudio-langs 87b9118), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): Jest run configuration'ı, gutter ve TeamCity reporter'ı.

- İlk dilim (9 Kasım 2026): `web` plugin'i. vtsls (TS/JS), Angular LS ve Tailwind LS (sadece o projelerde, document matcher ile), `package.json` script'leri için ▶ (Run paket yöneticisiyle, Debug js-debug ile), Vitest için ▶ (Run canlı test ağacı, Debug js-debug ile). Fork IDE'sinde elle denendi: vtsls hover ve completion, `npm run dev`, Vitest Run ve Debug çalışıyor.
  - js-debug her Node sürecini `startDebugging` ile alt oturum olarak açıyor; LSP4IJ bunu destekliyor (probe: js-debug-npm, js-debug-vitest).
  - Vitest 5, `-t` filtresini `" > "` ile birleşmiş adlarla eşliyor; JSON reporter ise adları boşlukla yazıyor.
  - Vitest test ağacı, eklentiyle gelen bir reporter'dan (`restudio-reporter.mjs`) id tabanlı TeamCity mesajlarıyla doluyor.
  - LSP4IJ, plugin'lerin sunucularına bakmadan şablon önerisi gösteriyor ("*.ts files are supported by language servers"). `core`, bu öneriyi ReStudio dillerinin dosyalarında gizleyen bir sağlayıcıyla değiştiriyor.
  - Vue (9 Kasım 2026): `.vue` dosyası vtsls'e (`@vue/typescript-plugin` ile) ve Vue LS'e gidiyor. Vue LS'in `tsserver/request` mesajları vtsls'e köprüleniyor. Renk için plugin, vuejs/language-tools'un TextMate grammar'ını (MIT) taşıyor. Fork IDE'sinde elle denendi: hover, definition ve template completion çalışıyor.
  - Köprü hatası: lsp4j tek parametreli bir bildirimi bir dizi daha sarıyor ve kendi trace'i bunu göstermiyor. Ham bayt kaydı (`stdio-tee.mjs`, debug seviyesinde) bunu buldu.
  - Açık: ESLint/Prettier, Chrome debug, Jest, HTML/CSS/JSON server'ları, JSX'te Tailwind.

**Bitti kriteri:** React (Vite) ve Vue uygulamasında yazma, lint, format, dev server, tarayıcıda breakpoint ve testler çalışıyor.

### Faz 5: PHP (3 hafta)

- [x] Phpactor entegrasyonu; Intelephense kullanıcı isterse opsiyonel
  - Yazıldı (10 Kasım 2026, ReStudio-langs 08eb06c), derlendi, test edilmedi: Ayarla Phpactor ya da Intelephense; server ID `restudio.php`. `vendor/` içine rename düzenlemeleri atılır.
- [x] `composer.json` → autoload ve kaynak kökleri
  - Yazıldı (10 Kasım 2026, ReStudio-langs 08eb06c), derlendi, test edilmedi: psr-4, psr-0 ve classmap kaynak ve test kökü olur; `vendor/` exclude edilir ve library olarak eklenir.
- [x] PHP script, built-in server ve `artisan` run configuration'ları
  - Yazıldı (10 Kasım 2026, ReStudio-langs 08eb06c), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): `php -S` (Xdebug ile Debug) ve `artisan` run configuration'ları. `artisan serve` Debug'ı web isteklerinde durmaz.
- [x] PHPUnit/Pest: JUnit XML çıktısıyla test penceresi
  - Yazıldı (10 Kasım 2026, ReStudio-langs 08eb06c), derlendi. Kullanıcı arayüzde kontrol etti (10 Kasım 2026): Pest run configuration'ı, gutter ve locator. PHPUnit JUnit XML yerine `--teamcity` kullanıyor.
- [x] Xdebug: vscode-php-debug adaptörüyle debug
  - Kodla karşılaştırıldı (10 Kasım 2026, ReStudio-langs edabdd0): `PhpDebugDescriptorFactory.kt`; `PhpLaunches.kt` `-dxdebug.*` argümanlarını veriyor.

- İlk dilim (8 Kasım 2026): `php` plugin'i. Phpactor, PHPUnit testleri ve script'ler için ▶, script Run/Debug, PHPUnit Run (`--teamcity` ile test ağacı, `php_qn` locator) ve Debug (Xdebug). Beşi de fork IDE'sinde elle denendi.
  - `--teamcity` ad tabanlı mesaj yazıyor; test konsolu ad tabanlı modda çalışıyor.
  - Açık: `artisan` ve built-in server configuration'ları, Pest, `vendor/`'a düşen rename düzenlemelerini engelleme, php-cs-fixer ile formatting.

**Bitti kriteri:** Laravel projesinde completion, navigation, testler ve Xdebug breakpoint'leri çalışıyor.

### Faz 6: Flutter, Dart ve Python paketleme (1 hafta)

- [x] Google'ın Flutter plugin'i ve Dart plugin'ini fork build'ine bundled ekle
- [x] intellij-community içindeki açık kaynak Python plugin'ini bundled ekle
  - 9 Kasım 2026: `fork/bundled-plugins.tsv` plugin'leri, Marketplace sürümlerini ve SHA-256 değerlerini tutuyor. `fork/fetch-bundled-plugins.sh` zip'leri indirip `out/restudio-plugins/` altına açıyor. Build bu dizini `build/src/.../ReStudioPlugins.kt` ile okuyor.
  - Python, kaynaktan derlenmiyor. Marketplace'teki `PythonCore` 263.7307.200 kullanılıyor; bu sürüm fork'un build'iyle aynı.
  - Dart, Flutter ve LSP4IJ bundled olarak yüklenemiyor. Platform, uyumluluk bağımlılıklarını sadece bundled olmayan eski stil plugin'lere ekliyor (`ProductPluginInitContext.kt`). Bundled Dart, `XLineBreakpointTypeBase` sınıfını bulamadı.
  - Bu üç plugin `Contents/restudio-plugins/` altında duruyor. Launcher onları `-Dplugin.path` ile yüklüyor, Marketplace kurulumunda olduğu gibi. `ProductLaunchRenderer.kt`'deki `IDE_HOME_PLACEHOLDER`, yolu işletim sisteminin makrosuna çeviriyor. Python bundled kalıyor.
  - Doğrulandı (macOS aarch64 `.dmg`): dört plugin de yükleniyor ve log'da `SEVERE` yok.
  - Linux `tar.gz` ve Windows dağıtımı macOS'ta derlendi. Yerleşim doğru. `idea.sh` ve Linux `product-info.json` `$IDE_HOME`, `idea.bat` `%IDE_HOME%` kullanıyor. Windows `.exe` ve zip adımları macOS'ta atlanıyor.
  - Doğrulandı (CI run 42612172475, 9 Kasım 2026): `fork/smoke-test.sh`, `ubuntu-latest` (Xvfb) ve `windows-latest` (sessiz kurulum) üzerinde IDE'yi bir Python ve Dart projesiyle açtı. Dört plugin de yüklendi; plugin hatası yok. Bu run marka değişikliklerinden önceki kodu kullandı.
  - Doğrulandı (CI run 42620657587, 9 Kasım 2026): markalı kod (commit 72b0ff28fb84) ile aynı smoke test Linux ve Windows üzerinde geçti. Dosya adları `ReStudio-263.7307.1003*`; build numarası `-Dbuild.number` ile geldi. Help menüsü linkleri (8b6b012be9b9) bu run içinde yok.
  - `build/tests/.../ReStudioPluginsTest.kt`: dizin kuralları ve üç işletim sisteminin makrosu için 6 test.
  - Kısıt: `plugin.path` ile gelen bir plugin, aynı ID'li daha yeni bir sürümü de geçersiz kılıyor (`pluginInitContextSelectCandidateSubset.kt`). Kullanıcı bu üç plugin'i Marketplace'ten güncelleyemez; güncelleme yeni bir ReStudio sürümüyle gelir. Faz 7'de Plugins ekranında güncelleme önerisi gizlenmeli.
- [x] Plugin sürümlerinin fork'un IDE sürümüyle uyumunu doğrula; uyumsuzlukta plugin'i kaynaktan derle
  - Kapatıldı (10 Aralık 2026, build 263.7307.1025): Dart 511.0.0 (since 253), io.flutter 98.0.0 (since 252) ve PythonCore 263.7307.200 (263.7307–263.*) uyumlu. Zip SHA-256'ları `fork/bundled-plugins.tsv` ile eşleşiyor. `fork/smoke-test.sh` kurulu uygulamada üçünü hatasız yükledi, `idea.log`'da PluginException yok. Dart ve Flutter'da `until-build` olmadığı için bir API kırılması ancak çalışırken çıkar; upstream merge sonrası smoke test bunu yakalar. Marketplace'te daha yeni sürümler var (Dart 512.0.0, Flutter 99.0.0, PythonCore 263.7307.353), yükseltme ayrı karar. Kontrol edilmedi: Dart/Flutter SDK ile analiz, run ve debug; Linux build'i.
  - Otomatik deneme (9 Kasım 2026, `performanceTesting` plugin'inin `testscript.filename` script'i): Python script'i Run ve Debug ile 0 koduyla bitiyor. Flutter testi (`testdata/flutter`) Run ile 0 koduyla bitiyor.
  - Flutter test Debug'ı bu araçla doğrulanamadı. Dart debugger VM service'e bağlanıyor, ama test `--start-paused` durumunda kalıyor. Faz 0'daki Marketplace kurulumu da aynı davranıyor; sebep aracın `RunConfigurationCommand`'ındaki NPE. Flutter runner `processStarting` olayını göndermiyor.
  - Açık (elle): Flutter Debug'da breakpoint ve hot reload. Python'da kayıtlı bir SDK gerekli; temiz bir kurulumda SDK yoksa run configuration ayar penceresini açıyor.

**Bitti kriteri:** Flutter projesi ek kurulum olmadan açılıyor, hot reload ve debug çalışıyor; Python projesi çalışıyor.

### Faz 7: Fork, marka ve public dağıtım (3-4 hafta)

- [x] Ürün adı, ikonlar, splash, About ekranı ve ürün tanım dosyaları; arayüzde ve installer'da "IntelliJ" ve JetBrains logoları kalmasın
  - 10 Kasım 2026: v0.1.0 installer'larında dil plugin'leri yoktu; New Project'te Go, .NET, web ve PHP görünmüyordu. ReStudio-langs `v*` tag'iyle zip'leri yayınlıyor (`release.yml`, ilk release v0.1.0). `bundled-plugins.tsv` 5 plugin'i URL'den "path" modunda alıyor. `check-bundled-plugins.sh` ve `smoke-test.sh` artık bu 5 plugin'i de istiyor. Yerel build (263.7307.1099, imzasız) ve aarch64 smoke test geçti. Kullanıcı 1099'da New Project'te Go, .NET, web ve PHP'yi gördü. Açık: ReStudio-langs'te LICENSE dosyası yok.
  - 10 Kasım 2026: "Built on the IntelliJ Platform open-source code. Not a JetBrains product." splash'tan About ekranına taşındı (`ReStudioAboutDescription`), altına marka notu eklendi. Derlendi; About ekranı arayüzde kontrol edilmedi.
  - 9 Kasım 2026: Ad "ReStudio", vendor "ReStudio". Değerler `build/src/.../ReStudioBranding.kt` ve `IdeaApplicationInfo.xml`'de. Geçici ikon ve splash'i `fork/branding/make-images.swift` üretiyor; kalıcı logo gelince script tekrar çalıştırılır.
  - Doğrulandı (macOS aarch64 `.dmg`, build 263.7307.1000): `ReStudio.app`, bundle ID `io.github.onuragtas.restudio`, URL scheme `restudio`, artifact adı `ReStudio-<build>`. Smoke test geçti.
  - Vendor JetBrains olmayınca build'in `traverseUI` adımı düştü (boş consents listesi). `AppUIUtil.kt`'de tek satırlık düzeltme var.
  - Launcher adı `restudio` (9 Kasım 2026): `bin/restudio.sh`, `Contents/MacOS/restudio`; ortam değişkenleri `RESTUDIO_PROPERTIES`, `RESTUDIO_VM_OPTIONS`, `RESTUDIO_JDK`. `ReStudioBranding.LAUNCHER_NAME` ve `IdeaApplicationInfo.xml`'deki `script` aynı; `ReStudioBrandingTest` kontrol eder. `bin/idea.properties` dosya adı ve `idea.*` özellikleri platformdan gelir, değişmez.
  - Değiştirilmedi: macOS `Info.plist`'teki telif satırı "Copyright JetBrains s.r.o., (c) 2000-<yıl>". Kodun telif hakkı JetBrains'te, bu yüzden satır doğru. Linux WM class `jetbrains-restudio`: `jetbrains-` öneki build script'te ve IDE'de (`AppUIUtil.kt`) sabit. Kullanıcı bunu görmez; değiştirmek iki JetBrains dosyası ister. Help menüsündeki linkler `ReStudioExternalResourceUrls`'ten geliyor: hata raporu ve indirme GitHub'a gidiyor; JetBrains destek, feedback ve What's New kapalı; yardım konuları IntelliJ IDEA yardım sitesinde kalıyor. Derlendi, kurulu IDE'de denenmedi.
  - Yapıldı (9 Kasım 2026): `ReStudioErrorReportSubmitter` (`idea/customization/base`) `ITNReporter`'ın yerine geçer. Hata penceresindeki düğme "Open a GitHub Issue" oldu. Düğme tarayıcıda yeni bir issue açar: başlık, kullanıcı notu, IDE sürümü, işletim sistemi, Java, plugin ve stack trace. URL 8000 karakteri geçmez; stack trace'in sonu atılır. Heap dump raporu da aynı yolu kullanır. JetBrains'e hiçbir rapor gitmez. Otomatik rapor zaten kapalı, çünkü vendor JetBrains değil.
    - Kontrol edildi: modüller derlendi; URL üreticisi uzun bir stack trace ve özel karakterlerle denendi. `ReStudioBrandingTest` kaydı kontrol eder.
    - CI run 42658743450 (build 1004): Linux ve Windows smoke testleri bu kodla geçti; IDE ve dört plugin hatasız yüklendi.
    - Kontrol edilmedi: kurulu bir IDE'de hata penceresi ve tarayıcı açılışı.
- [x] Kendi config, cache ve log dizinleri; resmi IntelliJ ile yan yana kurulup birbirinin ayarlarını bozmasın
  - Dizinler `<vendor>/<selector>`: `ReStudio/ReStudio2026.3` (macOS'ta `~/Library/Application Support/ReStudio/ReStudio2026.3`). `product-info.json`'da `dataDirectoryName` `ReStudio2026.3`. Resmi IntelliJ ile yan yana kurulum elle denenmedi.
- [x] Bundled plugin listesi: dil plugin'leri, LSP4IJ, Flutter, Dart, Python; ihtiyaç olmayanlar (ör. Android) çıkarılsın
  - 9 Kasım 2026: Android plugin'i IC build'inde zaten yok. 68 bundled plugin kalıyor. Hepsi yükleniyor, log'da hata yok ve smoke test geçiyor. Bu yüzden hiçbiri çıkarılmadı (karar: Onur, 9 Kasım 2026).
  - "IntelliJ IDEA Customization" plugin'i `implementation-detail="true"`. Plugins ekranı onu göstermiyor; adını değiştirmek gerekmiyor.
- [x] Güncelleme kontrolü GitHub Releases'a baksın (veya ilk sürümde kapatılsın)
  - Launcher `-Didea.updates.url` ile `update-metadata` release'indeki `updates.xml`'i okutuyor. Release workflow'u bu dosyayı `fork/make-updates-xml.sh` ile üretip yüklüyor. `latest` linki kullanılmıyor, çünkü GitHub prerelease'i en son release saymıyor.
  - Release build'leri gerçek bir build numarası alıyor: `263.7307.<1000 + run number>`. SNAPSHOT build'de IDE hiçbir güncellemeyi göstermez.
  - Doğrulandı (yerel `file://` dosyası): daha yüksek build numarasında `onUpdateFound: true`, daha düşükte `false`. Bildirim penceresi elle görülmedi.
  - Plugins ekranında Dart, Flutter ve LSP4IJ için güncelleme önerisi yok: `PluginUtils.isUpdateable`, `plugin.path` ile gelen plugin için `false` döner (test: `ReStudioPluginPathUpdateTest`). Bu değişiklik henüz bir installer'da denenmedi.
  - 21 Aralık 2026: ReStudio plugin'leri IDE yayını olmadan güncellenir. ReStudio-langs her yayına `plugins.json` (sürüm, zip, SHA-256) ekler. Core plugin'i bunu açılışta ve 6 saatte bir okur, "Update" ile zip'leri kullanıcının plugin dizinine kurar, yeniden başlatma ister. IDE imzalı dizinine dokunulmaz. Launcher `-Drestudio.plugin.path.updates=true` verir; bu özellik varken daha yeni kurulu kopya `plugin.path` sürümünü yener (test: `ReStudioPluginPathSelectionTest`). Elle: Help → Check for ReStudio Plugin Updates.
- [x] Desteklenen dillerde plugin önerisi bandını kapat. Fork build'inde `.go` dosyası açılınca IDE "*.go files are supported by IntelliJ IDEA" diyor ve kapalı kaynak Go plugin'ini öneriyor.
  - Launcher `-Dpromo.ignore.suggested.ide=true` veriyor; `PluginsAdvertiser.kt` bu özelliği okuyor. IDE önerisi kapanıyor, Marketplace plugin önerileri kalıyor. `.go` dosyasıyla elle denenmedi.
- [x] GitHub Actions ile macOS/Linux installer build'i; standart runner yetmezse self-hosted runner
  - Bitti (10 Kasım 2026): `fork-release.yml` Linux `.tar.gz` ve macOS aarch64 `.dmg`'yi 26 dakikada üretiyor (run 42699952867). Self-hosted runner gerekmedi.
  - Upstream'in `.github/workflows/ide_build_and_upload.yml`'ı bunu zaten yapıyor: `ubuntu-latest` üzerinde Docker ile build, `-aarch64.sit` üretimi, sonra `macos-latest` üzerinde `-aarch64.dmg`. Çıktılar imzasız.
  - Fork'ta değişmeden çalışmaz: `.github/actions/build_ide`, `JetBrains/android`'i `github.ref` ile checkout ediyor; bizim branch ve tag'lerimiz orada yok. Ref, `fork/UPSTREAM_BASE`'deki upstream tag'ine sabitlenmeli.
  - Upstream dosyalarına dokunmamak için ayrı bir `fork-release.yml` yaz: build adımlarını ondan çağır, `.dmg`'yi `gh release create` ile GitHub Releases'a yükle.
  - Yazıldı (8 Kasım 2026): `.github/workflows/fork-release.yml`. `restudio/v*` etiketiyle ya da elle başlıyor. Linux `.tar.gz`, Windows `.exe` ve macOS aarch64 `.dmg` dosyalarını bir prerelease'e yüklüyor.
  - İlk çalıştırma başarılı (8-9 Kasım 2026, yaklaşık 2,5 saat): `restudio/v0.1.0-alpha` prerelease'i yayında. İçerik hâlâ "IntelliJ IDEA OSS" ve dil plugin'leri yok.
  - Upstream `build_ide` action'ı fork'ta çalışmıyor: JetBrains/android reposunu `github.ref` ile çekiyor, ama o repoda `main` dalı yok. Fork'ta her gün çalışan IntelliJ IDEA ve PyCharm build'leri bu yüzden 4 dakikada düşüyor. `fork-release.yml`, android reposunu `fork/UPSTREAM_BASE` etiketiyle çekiyor.
  - Upstream workflow sadece Apple Silicon (aarch64) `.dmg`'yi yüklüyor. Yerel build Intel `.dmg`'yi de üretiyor; Intel Mac gerekiyorsa workflow'a onun yükleme adımı eklenmeli.
  - Upstream'in günlük `schedule` tetikleyicisi fork'ta gereksiz dakika harcar; fork'ta kapalı kalsın.
  - 9 Kasım 2026: `fork-release.yml` build'den önce `fork/fetch-bundled-plugins.sh`'ı çalıştırıyor. Build'den sonra her Linux `tar.gz`'de Dart, Flutter, LSP4IJ ve Python dizinlerini arıyor; biri yoksa release durur. Kontrol yerel arşivlerde geçti. CI'da henüz çalışmadı.
- [x] Mac'te yerel release (istek: Onur, 10 Kasım 2026). Skill: `.claude/skills/restudio-release/SKILL.md`. Mac, Linux `.tar.gz`, macOS `.sit` ve `.dmg`'yi tek build'de üretir ve `fork/publish-release.sh` ile yayınlar.
  - CI ve yerel release aynı script'leri kullanır: `fork/next-build-number.sh`, `fork/check-bundled-plugins.sh`, `fork/publish-release.sh`.
  - Build numarası yayındaki `updates.xml`'den yüksek olur. CI'da en az 1000 + run numarası olur.
  - Yerel release tag'i oluşturunca `fork-release.yml` başlar. Yeni `guard` job'ı release'i bulur ve build'i atlar.
  - Mac, Linux smoke testini çalıştıramaz. Yerel release'te sadece macOS smoke testi çalışır.
- [x] IDE içinden otomatik güncelleme ("Update and Restart"), yama dosyalarıyla. Sıra (karar: Onur, 9 Kasım 2026): `v0.1.0` yamasız çıkar; yama ikinci release'te eklenir ve denenir.
  - Kapatıldı (10 Aralık 2026): Yamalı güncelleme kurulu IDE'de 1020 → 1021 çalıştı (15 Kasım 2026). Kontrol edilmedi: sonraki build'ler (1022–1025) arasında IDE içi güncelleme.
  - Yazıldı (10 Kasım 2026), denenmedi: `fork/make-patches.sh` önceki release'in `.tar.gz` ve `.sit` dosyalarını indirir ve `updater` (`./gradlew fatJar`) ile `--strict` yama üretir. macOS'ta kök `Contents`. `fork/publish-release.sh` yamaları `update-metadata`'ya yükler; `make-updates-xml.sh` `<patch from size exclusions>` satırını ekler. `basePatchDownloadUrl` artık `releases/download/update-metadata/`.
  - Denendi (10 Kasım 2026): CI Linux build 1009'dan 1010'a yama 15 sn'de üretildi (2,3 MB). Yama 1009'a uygulandı; sonuç 1010 ile bayt bayt aynı. Updater Gradle 8.5 kullanıyor, Java 25'te çalışmıyor; Java 21 gerekli. Script'in kendisi yayında bir release olmadığı için uçtan uca denenmedi.
  - `ReStudioExternalResourceUrls.basePatchDownloadUrl` → `releases/download/update-metadata/`. IDE yamayı `IC-<eski>-<yeni>-patch[-aarch64]-<os>.jar` adıyla bu adreste arar (`computePatchUrl`).
  - Release job'ı önceki release'in Linux ve macOS dağıtımlarını indirir, açar ve `updater` (`updater/src/com/intellij/updater/Runner.java`, `create` komutu) ile her OS ve mimari için yama üretir. Yamalar `update-metadata` release'ine yüklenir.
  - `fork/make-updates-xml.sh` `<patch from="<eski build>" size="..."/>` satırlarını ekler.
  - Yama sadece önceki sürümden geçerli; daha eski sürümler "Download" ile tam installer alır.
  - Denenecek: macOS imzası eklendikten sonra yamanın imzalı dosyaları taşıması.
- [x] CI build süresini kısalt. Ölçüm (run 42620657587, `distributions` job'ı 57 dakika):
  - Bitti (10 Kasım 2026): Windows kalktı ve disk cache eklendi. Toplam run 57 dk'dan 26 dk'ya indi.
  - Bazel analiz 3 dk, Bazel derleme 24 dk (6535 action, cache yok).
  - Paketleme 22 dk. Bunun 16-18 dakikası Windows NSIS `.exe` sıkıştırması (`SetCompressor lzma`); x64 ve aarch64 aynı anda çalışır. Linux 3 dk, macOS 2 dk, traverseUI 1 dk.
  - Yapıldı (9 Kasım 2026): Seçenek 1'in disk cache kısmı. `fork-release.yml` container'ın `~/.cache` dizinini `$RUNNER_TEMP/ide-cache`'e bağlar ve `JetBrains/monorepo-bazel-cache`'i `actions/cache` ile saklar. Repository cache (indirmeler, yerelde 7,4 GB) sınıra sığmadığı için dışarıda. İlk run (42690626069) cache'i doldurdu: CI'daki disk cache 3,1 GB, kayıt 16 sn sürdü. İkinci run (42699952867) cache'i 19 sn'de geri yükledi. Build adımı 40,5 dk'dan 11,3 dk'ya, `distributions` job'ı 46 dk'dan yaklaşık 20 dk'ya indi.
  - Bulundu (12 Aralık 2026): en az v0.2.7'den beri cache tutmadı. Tag push'la başlayan run cache'ini kendi tag'ine yazar; GitHub bir run'a sadece kendi ref'inin ve `main`'in cache'ini okutur. `main`'in son kaydı 7 günde silinince her release sıfırdan derledi (build adımı 33 dk). v0.2.12 toplam 1 sa 36 dk sürdü: build 33 dk, imza ve notarization 41 dk (37'si Apple'ı bekleme), `.dmg` 5 dk, ardından mac patch'i 10 dk.
  - Yapıldı (12 Aralık 2026, CI'da denenmedi): release `main` üzerinde `workflow_dispatch` ve `tag` girdisiyle başlar; cache'i sadece `main` run'ı yazar (`actions/cache/restore` + `save`). `fork-cache-keepalive.yml` 5 günde bir `main` kaydını okur. Mac patch'i ayrı Linux job'ında (`mac-patches`) yapılır: imzalı `.sit` artifact'ını bekler, `.dmg` ile paralel çalışır. Release job'ı patch'in kaynak `.sit`'inin yayınlanan `.sit` ile aynı olduğunu SHA-256 ile kontrol eder. `fork-release-retry.yml`, runner'sız mac job'ının yol açtığı `mac-patches` hatasını gerçek hata saymaz. Beklenen kazanç: ~23 dk (cache) + ~10 dk (patch), yani ~1 sa 36 dk'dan ~1 sa 5 dk'ya. Kontrol edildi: Linux'ta (Docker, 4 CPU) üretilen 1030 → 1031 mac patch'i macOS'ta v0.2.11'i bayt bayt, izin ve symlink'leriyle v0.2.12'ye çevirir, imza geçerli kalır; 4 CPU'da 5 GB heap OutOfMemoryError verdi, 10 GB yetti. Kontrol edilmedi: değişen workflow'un CI'da koşması. Notarization süresi Apple'a bağlı, kısaltılmadı.
  - Isıtma run'ı (12 Aralık 2026, run 48984459327, `42f3f82984bb`, tag'siz): `main` cache kaydı yazıldı (1 GB); `distributions` cache'siz 37 dk sürdü. Mac job'ı 19 dk sonra `notarytool submit --wait` içinde ağ timeout'u ile düştü; Apple submission'ı 1 sa 20 dk sonra hâlâ "In Progress" gösterdi. Fix: `fork/sign-mac.sh` bir kez submit eder, `notarytool wait`'i hata sonrası 6 kereye kadar tekrar dener ve durumu `notarytool info` ile okur. Kontrol edilmedi: yeni script CI'da koşmadı; `.dmg` ve yeni upload sırası da henüz koşmadı.
  - Seçenek 1: Bazel disk ve repository cache'ini `actions/cache` ile run'lar arasında sakla. Fork commit'lerinde derleme büyük ölçüde atlanır; upstream merge sonrası tam derleme olur. Önce cache boyutu ölçülmeli (GitHub cache sınırı repo başına 10 GB; yereldeki repository cache 7,4 GB).
  - Seçenek 2: Tag'siz test run'larında NSIS `zlib` kullansın, release'te `lzma` kalsın (`idea.nsi`'de `$%RESTUDIO_NSIS_COMPRESSOR%` ile; JetBrains dosyasında 3-4 satır). Tahmini kazanç 10 dk; test installer'ı daha büyük olur.
  - Seçenek 3: Daha büyük GitHub runner (ücretli, dakika başına).
  - `intellij.build.target.arch` tek bir değer alır; sadece Windows aarch64'ü atlamak mümkün değil.
  - Yapıldı (9 Kasım 2026, karar: Onur): ReStudio Windows dağıtımı yapmaz. Build `-Dintellij.build.skip.build.steps=windows_artifacts` ile Windows `.exe` ve zip adımını atlar; Windows smoke testi kalktı. Beklenen kazanç 16-18 dk. Seçenek 2 (NSIS `zlib`) artık gereksiz.
  - Ölçüldü (run 42690626069, cache yok): `distributions` job'ı 46 dk (önce 57 dk); Build adımı 40,5 dk. Log `stepsToSkip=windows_artifacts` gösterir. Linux smoke testi `bin/restudio.sh` ve `RESTUDIO_PROPERTIES` ile geçti.
- [x] (En sona bırakıldı, 9 Kasım 2026) macOS imzalama ve notarization (yapılmazsa README'de Gatekeeper notu: `xattr -dr com.apple.quarantine`). İmza için Apple Developer ID sertifikası ve notarization bilgileri GitHub secret olarak eklenmeli.
  - Yazıldı (10 Kasım 2026): `build/src/.../ReStudioMacSigning.kt` yerel `codesign` ile imzalıyor (`SignNativeFileMode.PREPARE`). `RESTUDIO_MAC_SIGN_IDENTITY` yoksa build imzasız kalır. Notarization build'in kendi notary istemcisiyle yapılıyor (`APPLE_ISSUER_ID`, `APPLE_KEY_ID`, `APPLE_PRIVATE_KEY`). Ayarlar `~/.restudio-dev/signing.env`'de, repoda değil. JetBrains dosyalarında iki satır: `IdeaCommunityProperties.kt`, `OpenSourceCommunityInstallersBuildTarget.kt`.
  - Doğrulandı (10 Kasım 2026, macOS aarch64 `.dmg`, build 263.7307.1001): Apple notarization "Accepted", staple geçti. Quarantine bayraklı uygulamada `spctl`: `accepted, source=Notarized Developer ID`. Smoke test geçti, log'da `SEVERE` yok, IDE başladıktan sonra `codesign --verify --deep --strict` geçiyor.
  - Karar (10 Kasım 2026): ilk karar imzayı sadece yerel release'te tutuyordu. İlk release'te Mac'ten upload 28 dakika sürdü, toplam 99 dakika; CI toplamı 51-62 dakika. Kullanıcı sertifikayı GitHub secret'larına koyup CI'ye dönmeye karar verdi.
  - Yazıldı, test edilmedi (CI'de): `fork-release.yml`'de `mac` job'ı (x64 ve aarch64) Linux build'inin imzasız `.sit` dosyasını `fork/sign-mac.sh` ile imzalar, notarize ve staple eder, sonra `.dmg` yapar. Secret yoksa `.dmg` imzasız kalır. `fork/sign-mac-app.py` JAR içi kütüphaneleri, Mach-O dosyalarını, iç bundle'ları ve uygulamayı imzalar; değişen JAR'ı `__index__`'siz yazar, class loader onu `HashMapZipFile` ile okur. Release artık 6 paket yayınlıyor (önce 3).
  - Yerelde denendi (10 Kasım 2026, aarch64): `sign-mac-app.py` ile yeniden imzalanan uygulamada `--version`, smoke test ve başlangıç sonrası `codesign --verify` geçti. `sign-mac.sh` uçtan uca geçti: notarization "Accepted", staple, `spctl` "Notarized Developer ID"; yeniden paketlenen `.sit` içinde ticket var. Apple zaman damgası sunucusu bir kez "timestamps differ" hatası verdi; script her `codesign` çağrısını üç kez dener. CI'de henüz çalışmadı.
  - Bulunan ve düzeltilen dört sorun: (1) JAR içindeki native kütüphaneler imzasızdı ya da başka bir takımın imzasıyla geliyordu (lz4, sqlite, grpc-netty, Gradle); build `lib`'deki JAR'ları sadece JetBrains sunucusuyla imzalıyor. İmza aracı bunları imzalayıp JAR'ı `__index__`'iyle yeniden yazıyor (`copyZipReplacing` gibi); yerinde `zip` güncellemesi index'i bozuyordu. (2) `ditto --sequesterRsrc` `__MACOSX` ekliyordu; `staple.sh` tek giriş bekliyor. (3) LSP4IJ ilk açılışta uygulama içine TextMate dosyası yazıyordu; `fetch-bundled-plugins.sh` bunu build sırasında koyuyor. (4) Notarization yaklaşık 30-40 dakika sürüyor.
  - CI doğrulandı (10 Kasım 2026, run 42827094629, build 263.7307.1013, tag'siz): x64 ve aarch64 imzalandı, notarize ve staple edildi, `.dmg` ve Gatekeeper kontrolü geçti. Süre 80 dk: Linux build 17 dk, aarch64 notarization 39 dk, x64 notarization 50 dk.
  - CI ile ilk release (10 Kasım 2026, `restudio/v0.1.1`, build 263.7307.1017, run 42888126832): 8 dosya, `updates.xml` 0.1.1'i ve 263.7307.1001'den patch'i gösteriyor. Patch'ler: unix 60 MB, aarch64-unix 60 MB, aarch64-mac 4 MB. Toplam 83 dk (macOS job'ı 65 dk). İlk denemede macOS patch'i `-Xmx2g` ile OutOfMemoryError verdi; heap 5 GB yapıldı. Patch'in IDE'de uygulanması denenmedi.
  - gopls ve `didCreateFiles` (10-11 Kasım 2026, ReStudio-langs 21215ad): IDE dışında oluşan dosyayı gopls `didCreateFiles` sonrası pakete eklemiyordu ("undefined", restart'a kadar). Go plugin'i bu bildirimi kapatıyor. Test IDE'sinde denendi: iki yeni dosya, `didCreateFiles` yok, `didChangeWatchedFiles` Created, diagnostics boş. Diğer sunucular `didCreate` istemiyor; csharp-ls ve Intelephense denenmedi. gopls hata raporu hazır, açılmadı. Düzeltme langs v0.1.1 ile ReStudio v0.1.2'de. gopls hata raporu açılmayacak (kullanıcı kararı).
  - `restudio/v0.1.2` (10 Kasım 2026, build 263.7307.1018, run 42903247460): ilk denemede bütün job'lar runner buldu. 8 dosya, `updates.xml` 0.1.2'yi ve 263.7307.1017'den patch'i gösteriyor. Patch'ler: unix 3,2 MB, aarch64-unix 3,2 MB, aarch64-mac 3,4 MB. Toplam 59 dk (macOS job'ı 41 dk). Patch'in IDE'de uygulanması denenmedi.
  - 10 Kasım 2026: GitHub dört kez macOS arm64 runner bulamadı; job 15 dakika sonra iptal oluyor. `fork-release-retry.yml` runner'sız iptal edilen job'ları 5 dakika arayla en fazla altı kez yeniden çalıştırır; gerçek hatada çalıştırmaz. `macos-15-intel`'de `hdiutil detach` üç kez zaman aşımına uğradı, job Apple silicon'a geri alındı. Retry workflow'u henüz bir olayla denenmedi.
  - 15 Aralık 2026: Mac job'ı `macos-latest` (arm64) ve `macos-15-intel`'i aynı anda ister. İlk gelen işi alır, ikinci gelen hemen biter; release gelmeyen makineyi beklemez. Gelmeyen taraf 15 dakikada iptal olur, bu yüzden run başarılı release'ten sonra da "cancelled" görünebilir. Arm64 uygulamayı zaten Linux job'ı derliyor; Mac job'ı sadece imzalıyor, onaylatıyor ve `.dmg` yapıyor. Ölçüm aynı saatte: Intel 3-5 saniyede başladı (4/4), `macos-latest` üç kez, `macos-15` ve `macos-26` birer kez 15 dakikada iptal oldu. Gerçek `.sit` ile `.dmg` adımı Intel'de 4/4 geçti; `detach` hatasını Spotlight'ı kapatan adım çözdü. Düzeltme (15 Aralık 2026): çözmedi, v0.2.23'ün ilk denemesinde `detach` yine zaman aşımına uğradı. `fork/mac-bin/hdiutil` artık 30 saniyede ayrılmayan imajı `-force` ile ayırır. Zorla ayırma v0.2.23'te CI'da çalıştı; 30 saniye sınırı sadece yerelde denendi. Retry artık 5 dakika beklemeden, 5,5 saate kadar tekrar eder. Kontrol edilmedi: imzalama ve notarization'ın Intel'de çalışması (ilk release'te görülecek). Intel launcher'ı çalıştıramaz, iş Intel'e düşerse `--version` kontrolü yapılmaz; macOS `smoke-test.sh` release sonrası Mac'te çalışır.
  - Karar (10 Kasım 2026): Intel (x64) macOS paketi yayınlanmıyor. En uzun notarization onundu. Linux x64 ve aarch64 kalıyor.
  - Yazıldı, CI'de test edilmedi: Linux patch'leri ayrı `linux-patches` job'ında notarization sırasında, macOS patch'i `mac` job'ında imzadan sonra yapılıyor; `fork/merge-patches.sh` birleştiriyor, `publish-release.sh` `PATCHES_DIR` ile sadece yüklüyor. Disk temizliği paralel. İlk tag'li release'te ölçülecek. v0.1.0'ın Intel Mac kullanıcıları için patch yok.
  - İlk gerçek release (10 Kasım 2026, `restudio/v0.1.0`, build 263.7307.1001) yerel skill ile yayınlandı: 12 dosya, `updates.xml` güncel, CI `guard` build'i atladı. x64 uygulamasında `spctl` ve `codesign` geçti, x64 smoke test yapılmadı (Apple Silicon Mac). Yerel build'in `.sit` dosyasında staple ticket'ı yok; `.dmg` içindekinde var.
- [x] `LICENSE` (Apache 2.0), `NOTICE` ve üçüncü taraf lisans listesi
  - Kökteki `LICENSE.txt` Apache 2.0 değil: JetBrains, Haziran 2026'da onu kendi build'lerinin kullanım koşullarıyla değiştirdi. IDE'ye `fork/legal/LICENSE.txt` (Apache 2.0) ve `fork/legal/NOTICE.txt` giriyor. Üçüncü taraf kütüphane listesi build'in `license/third-party-libraries.json` dosyası.
  - Açık: Flutter plugin'i JxBrowser (TeamDev, ticari lisans) içeriyor. Plugin değişmeden dağıtılıyor ve NOTICE'te yazıyor; dağıtım hakkı ayrıca kontrol edilmeli.
- [x] Upstream senkron süreci: her JetBrains sürüm tag'ine bir merge; adımlar `docs/upstream-sync.md`'de
  - Kapatıldı (10 Aralık 2026): Süreç var (`fork/upstream-sync.sh`, `docs/upstream-sync.md`) ve 263 serisinde prova ile denendi. Her yeni JetBrains tag'inde tekrar edilir. Bu madde süreci kurmak içindi.
  - Deneme (9 Kasım 2026): `263` serisinde taban tag'den (`idea/263.7307.200`) yeni bir tag yok. Bu yüzden JetBrains'in `upstream/263` branch'i (534 yeni commit) geçici bir branch'te denendi, sonra silindi.
  - Düz `git merge` 114 çakışma verdi; fork dosyalarından sadece `IdeaApplicationInfo.xml` çakıştı. Çakışmaları dosya dosya çözmek birbirine uymayan dosyalar bıraktı (`EditorsSplitters.kt` derlenmedi).
  - `fork/upstream-sync.sh` artık upstream ağacını alıp fork farkını `git apply --3way` ile uyguluyor. Sonuç: 0 çakışma; ağaç upstream'den sadece fork'un 50 dosyasında ayrılıyor. Fork modülleri derlendi.
  - Bulunan iki elle iş: `android/` klonu aynı tag'e alınmalı; `ReStudioPluginsTest` upstream'in `renderAdditionalJvmArguments` imza değişikliğine uyarlanmalıydı. Uyarlamadan sonra 10 ReStudio testi geçti. İkisi de `docs/upstream-sync.md`'de.
  - Gerçek bir tag ile denendi (16 Aralık 2026): `idea/263.8311.190` merge edildi ve `restudio/v0.2.31` olarak yayınlandı.
  - Prova (15 Kasım 2026): `263` serisinde hâlâ yeni tag yok. Fork farkı JetBrains `master`'ına (7.360 yeni commit, sonraki seri) geçici bir branch'te uygulandı, sonra branch silindi.
  - Bulgu: upstream `HeapDumpAnalysisSupport.kt`'yi yeni `platform/platform-impl/hprof/` modülüne taşımış. `git apply` taşımayı takip etmiyor; bu tek dosya yüzünden hiçbir değişiklik uygulanmadı ve script boş bir çakışma listesi gösterdi.
  - Düzeltme: script, upstream'de olmayan fork dosyalarını apply'dan çıkarır ve elle taşınmak üzere listeler. `check_markers` bu dosyalar için toplam `ReStudio:` sayısına bakar.
  - Prova sonucu: 2 çakışma (`IdeaApplicationInfo.xml` sürüm satırı, üretilen `BUILD.bazel`) ve 1 taşınmış dosya. Taşıma yapılmadan `check_markers` durdu (22 → 21), yapılınca geçti.
  - Kontrol edilmedi: fork kodunun `master` ile derlenmesi. `master` bir sürüm değil ve `android/` klonu ona uymuyor.
- [x] README: ne olduğu, JetBrains ile bağlantısı olmadığı, desteklenen diller, kurulum
  - `.github/README.md`. GitHub bu dosyayı kökteki README'den önce gösteriyor; böylece upstream README'si değişmiyor ve merge çakışması olmuyor.
- [x] Fork'un kökündeki `AGENTS.md`'yi fork'a göre sadeleştir: silinen `.agents/skills/` dosyalarına referanslar kalmasın, fork kuralları (JetBrains koduna dokunma, sadece marka/paketleme) eklensin
  - 9 Kasım 2026: `.agents/skills/` silinmemiş; `AGENTS.md`'nin başvurduğu dosyaların hepsi var. `AGENTS.md` değişmedi.
  - Fork kuralları `.ai/local.md`'de. `AGENTS.md` bu dosyayı `@./.ai/local.md` ile içe alıyor; upstream'de bu dosya yok, bu yüzden merge çakışması olmaz.
- [x] IDE içinden güncelleme: eski bir build'den de "Update and Restart" çıksın, GitHub sayfası açılmasın
  - 13 Kasım 2026: IDE patch zincirini destekliyor (`UpdateStrategy.patches`). `make-updates-xml.sh` artık yayındaki `updates.xml`'in eski build'lerini ve patch'lerini koruyor (`KEEP_BUILDS`, varsayılan 20); `publish-release.sh` yayındaki dosyayı indirip verir. Her release yine tek patch üretir.
  - Kontrol edildi: `ReStudioUpdateChainTest` (1001 → 1017 → 1018 zinciri, tek patch, zincir dışı build). Script çıktısı `xmllint` ile geçerli. Kontrol edilmedi: kurulu eski bir build'de gerçek güncelleme.
- [x] Patch zinciri olmayan çok eski build için yedek yol: IDE installer'ı kendisi indirir, checksum doğrular, uygulamayı değiştirir ve yeniden başlar (fork kodu). Riskler: macOS imzası ve quarantine, Linux'ta yazma izni olmayan kurulum dizini.
  - 14 Kasım 2026, `df09b7bff07a` ve `01579512a51b`: `ReStudioFullUpdate`. `updates.xml`'deki `<restudio-package>` öğesi installer'ın URL'sini ve SHA-256'sını verir; URL sadece `onuragtas/ReStudio` release indirmelerinden olabilir. Patch zinciri her zaman önce gelir. macOS'ta `codesign --verify --deep --strict`, `spctl --assess` ve çalışan uygulamayla aynı Developer ID ekibi şarttır; Linux'ta kurulum dizini yazılabilir olmalı. Takas bir `sh` script'iyle yapılır, eski kurulum yeni build açılana kadar saklanır.
  - Kontrol edildi: `ReStudioFullUpdateTest` (9) ve `ReStudioUpdateChainTest` (3); XML geçerli; takas script'i test dizinlerinde çalıştı; `codesign` ve `spctl` çıktısı parser'a uyuyor.
  - Kontrol edilmedi: kurulu bir build'de gerçek güncelleme, takasın geri alma yolu, Linux'ta Linux path'i. `<restudio-package>` öğesi olan ilk release bir sonraki imzalı release olacak. Not: Developer ID ekip kontrolü, aynı ekibin sızmış bir sertifikasına karşı korumaz; `spctl` iptal edilmiş sertifikayı yakalar, bu yüzden sızan sertifika iptal edilmeli.
- [x] İlk açılış sihirbazı JetBrains IDE'lerinin (IntelliJ, Rider vb.) ayarlarını da import etsin
  - Yazıldı (13 Kasım 2026), derlendi, IDE'de denenmedi: sihirbaz sadece `ReStudio` vendor dizinini tarıyordu. Artık `JetBrains` dizinini de tarıyor ve plugin dizinini oradan alıyor.
  - Denendi (14 Kasım 2026, kurulu 1020 build, boş config dizini): sihirbaz "IntelliJ IDEA Community 2026.3"ı listeledi; import UI, keymap ve code style ayarlarını aldı, IDE yeniden başladı.
  - Bulunan hata: yeniden başlamadaki `ConfigImportHelper` eski plugin dizinini `ReStudio` vendor'ıyla hesaplıyordu. macOS'ta plugin'ler config dizininde olduğu için etkisi yok; Linux'ta JetBrains IDE'sinin plugin'leri taşınmıyordu. Düzeltildi: `ReStudioOldPluginsDir` (3 test). Kontrol edilmedi: Linux'ta gerçek import; Rider gibi plugin'i olan bir IDE'den import (makinede yok).
  - Not: import sonrası yeniden başlamada upstream'in "Write-unsafe context" SEVERE log'u çıkıyor (`JbImportServiceImpl.scheduleRestart`). JetBrains kodu; kullanıcıya etkisi görülmedi.

**Bitti kriteri:** GitHub Releases'ta indirilebilir installer var; kurulunca kendi adıyla açılıyor, desteklenen diller hazır geliyor, resmi IntelliJ ile yan yana çalışıyor ve bir upstream merge'ü baştan sona yapılmış.

### Faz 8: Temel dil özelliklerinin kalitesi (süre ölçümden sonra belirlenecek)

Konu: definition, hover, completion, references, rename, formatting ve diagnostics. Dil zekâsını language server'lar veriyor; bu faz motoru değil, ReStudio'nun motoru nasıl kullandığını iyileştirir: ayarlar, ek araçlar, istemci davranışı ve test. Kapsam dışı kalan şey değişmedi: Rider, GoLand, PhpStorm seviyesinde bir inspection ve refactoring kataloğu yazılmaz. Flutter/Dart bu fazın dışında: LSP değil, Dart ekibinin IntelliJ plugin'i kullanılıyor.

Bugünkü bilgi Faz 0 tablosundaki tek dosyalık probe ölçümü. Özelliklerin IDE içinde, gerçek projelerde nasıl çalıştığı ölçülmedi. Bu yüzden ilk iş ölçüm.

**Ölçüm (önce bu)**

- [x] Her dil için gerçek bir açık kaynak proje seç (örnek: Go için bir CLI, .NET için çok projeli bir solution, PHP için bir Laravel uygulaması). `testdata/` bu iş için çok küçük.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 1b94e1b): fzf (Go CLI), CleanArchitecture (.NET, 13 proje), laravel.io (Laravel 13), bulletproof-react (TS). `tools/quality/fetch.sh` sabit commit'leri `testdata/real/`'e indirir; git'e girmez.
- [x] Her proje ve her özellik için beklenen sonucu yazılı 20-50 vaka hazırla: "bu konumda definition şu dosyaya gider", "bu rename şu dosyaları değiştirir", "bu dosyada şu hata var".
  - Yapıldı (10 Aralık 2026): 128 vaka; beklenen sonuçlar proje kaynağından yazıldı, sunucu cevabından değil (ReStudio-langs `docs/quality.md`).
- [x] Vakaları iki seviyede otomatik çalıştır: `lsp-probe` ile sunucuya doğrudan, ve sandbox IDE'de LSP4IJ üzerinden. İki sonuç farklıysa hata istemcide veya bizim kodumuzdadır (örnek: `didCreateFiles` ve gopls, 10 Kasım 2026).
  - Yapıldı (10 Aralık 2026, ReStudio-langs 9892d10, a131cfb): dört suite IDE seviyesinde de çalışıyor (`-Prestudio.quality=true`) ve probe ile aynı sonucu veriyor: Go 30/31, .NET 27/27, PHP 25/31, web 29/29. Engelin sebebi core'daki trace wrapper'ıydı, düzeltildi. IDE seviyesi gerçek bir C# bug'ı da buldu ve düzeltildi. Formatting ve workspaceSymbol vakaları IDE seviyesinde çalışmıyor.
- [x] Süreleri ölç: ilk açılış, completion p50/p95, büyük dosyada diagnostics.
  - Yapıldı (10 Aralık 2026): ilk açılış, completion p50/p95 (n=30) ve büyük dosyada diagnostics; tablo ReStudio-langs `docs/quality.md`'de. Örnek: completion p50 Go 39 ms, .NET 10 ms, PHP 135 ms, TS 33 ms. Tek makinede, yük altında ölçüldü.
- [x] Sonuçları özellik × dil tablosu olarak bu dosyaya yaz. Her langs release'inde vakaları CI'de çalıştır, gerilemeyi yakala.
  - Yapıldı (10 Aralık 2026): tablo bu dosyada değil, ReStudio-langs `docs/quality.md`'de (Go 33/34, .NET 30/30, PHP 25/32, TS 32/32). `.github/workflows/quality.yml` her `v*` tag'inde çalışır ve sadece baseline'da olmayan bir hatada kırılır. Kontrol edilmedi: workflow GitHub'da henüz çalışmadı.

**Ortak (bütün LSP dilleri)**

- [x] Definition / references: kütüphane kaynağına gitmenin her dilde çalıştığını doğrula (Go module cache, NuGet, `vendor/`). Kütüphane dosyalarını salt okunur aç.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 9be9508): dört sunucu da kütüphaneye gidiyor (GOROOT, module cache, NuGet metadata-as-source, `vendor/`, `node_modules`). Kütüphane dizinleri düzenlemeye karşı korunur. csharp-ls için `csharp:` URI'leri `csharp/metadata` ile salt okunur açılır. Kontrol edilmedi: IDE'de elle.
- [x] References: sonuçların IntelliJ'in Find Usages penceresinde gruplu çıktığını doğrula; okuma/yazma ayrımı yoksa ekle (`documentHighlight` türlerinden).
  - Yapıldı (10 Aralık 2026, ReStudio-langs 1d9fbc6): `ReadWriteUsageTypeProvider` `documentHighlight` türleriyle "Value read" ve "Value write" grupları verir. Kontrol edilmedi: IDE'de elle.
- [x] Hover: Markdown'ın, kod bloklarının ve linklerin Quick Documentation penceresinde doğru göründüğünü doğrula; signature help'in parametre geçişinde açıldığını doğrula.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 9be9508, 1d9fbc6): kayıtlı hover'lar render testinden geçiyor. gopls link'leri `#line,column` kullanıyordu; LSP4IJ dosyayı ilk satırda açıyordu, düzeltildi. Signature help `(` ve `,`'de kayıtlı. Kontrol edilmedi: IDE'de elle.
- [x] Completion: büyük listeleri istemcide sınırla (Tailwind 23.632 öğe); `completionItem/resolve` ile ayrıntıyı geç yükle; import edilmemiş sembollerin önerisini her dilde aç (gopls `completeUnimported`, Roslyn "unimported namespaces", vtsls `includeCompletionsForModuleExports`).
  - Yapıldı (10 Aralık 2026, ReStudio-langs b8b7f84 ve 538c795, v0.2.10): client unimported ayarlarını açıkça gönderir (gopls `completeUnimported`, Roslyn `dotnet_show_completion_items_from_unimported_namespaces`, vtsls `suggest.autoImports`). Tailwind listesi prefix'e uyan en çok 1000 öğe gösterir: boş prefix 33 ms, önceden 377–1194 ms (kayıtlı listeyle ölçüldü). Probe artık completion öğesini resolve ediyor. Kontrol edilmedi: LSP4IJ'nin `completionItem/resolve` kullanımı bu iş için incelenmedi; IDE'de popup süresi ölçülmedi.
- [x] Completion: her dil için IntelliJ live template'leri ekle (Go `iferr`, `for`; C# `prop`, `ctor`; PHP `fore`). Az iş, görünür kazanç.
  - Yapıldı (10 Aralık 2026, ReStudio-langs ade3ae9, v0.2.10): Go `iferr`, `for`, `fori`, `forr`, `main`; C# `prop`, `ctor`, `foreach`, `cw`; PHP `fore`, `forek`, `fn`, `fnc`. Context dosya uzantısıyla seçilir, çünkü dosya türü TextMate. Platform testi her template'i açıyor. Kontrol edilmedi: IDE'de elle deneme.
- [x] Rename: uygulamadan önce `WorkspaceEdit` önizlemesi göster (dosya listesi ve değişiklikler). Kütüphane, `vendor/` ve module cache altındaki düzenlemeleri her dilde engelle; bugün sadece PHP'de var.
  - Yapıldı (10 Aralık 2026, ReStudio-langs e14445c): birden fazla dosya değişirse platform usage view'da önizleme; kütüphane düzenlemeleri tüm dillerde engellenir (`ServerEdits`). Kalite ölçümü bir açık buldu: kütüphane düzenlemesi silinince proje çağrıları değişiyor, bildirim değişmiyor. Düzeltme (ReStudio-langs 9f7e47f): kütüphane dosyasına dokunan rename tümüyle reddedilir; PHP rename'inde Blade şablonlarındaki çağrılar önizlemede uyarı olarak görünür.
- [x] Rename: sunucu `prepareRename` ile reddederse sebebini kullanıcıya göster.
  - Yapıldı (10 Aralık 2026, ReStudio-langs ed636de, v0.2.10): gopls, Phpactor ve Roslyn reddi `null` ile verir, vtsls detaysız hata verir. `PrepareRenameReasons` aynı pozisyon için `rename` ister ve sunucunun sebebini editör hint'inde gösterir. Test kayıtlı cevapları oynatır. Kontrol edilmedi: IDE'de elle deneme.
- [x] Formatting: `.editorconfig` ve IntelliJ Code Style'dan girintiyi `FormattingOptions`'a geçir (Faz 0 bulgusu: aksi hâlde dosyanın tamamı değişiyor). Format on save, sadece değişen satırları formatlama seçeneği.
  - Kısmen yapıldı (10 Aralık 2026, ReStudio-langs 14991f8, v0.2.10): LSP4IJ girintiyi sadece açık editörden okuyordu; editör yokken `tabSize 0` gidiyordu. `CodeStyleFormattingFeature` girintiyi Code Style'dan (`.editorconfig` dahil) alır; Go, C#, PHP ve TS için test var. Tüm dosya için format on save zaten çalışıyor. "Sadece değişen satırlar" sonra yapıldı (ReStudio-langs 36b83bd): LSP4IJ sadece ilk aralığı gönderiyordu; `ChangedRangesFormattingService` her aralığı ayrı gönderir. gopls ve Phpactor range formatting desteklemiyor.
- [x] Diagnostics: kapalı dosyaların hatalarını da Problems penceresinde göster (Roslyn `workspace/diagnostic`, gopls push). Sunucunun önerdiği "bu uyarıyı kapat" quick fix'lerinin çıktığını doğrula.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 81b6334): `DiagnosticsBridge` push edilenleri tutar ve `workspace/diagnostic`'i kendisi gönderir (LSP4IJ 0.21 göndermiyor); Problems > Project Errors'ta görünür. Roslyn'in "Suppress or configure issues" alt seçenekleri çalışır. Kontrol edilmedi: IDE'de hata sayısı dışında.
- [x] Diagnostics: sunucu ayarlarını (açık analizler, seviye) her dilin ayar sayfasında göster; `workspace/configuration` ile gönder.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 81b6334, 8f1ea7b): .NET compiler ve analyzer kapsamı, vtsls proje diagnostics'i, Phpactor yok sayılan kodlar, gopls analizleri.

**Dil başına**

- [x] Go: gopls `staticcheck` analizlerini ve seçili `analyses` ayarlarını aç; golangci-lint'i isteğe bağlı ek diagnostics kaynağı olarak bağla (`.golangci.yml` varsa).
  - Yapıldı (10 Aralık 2026, ReStudio-langs 8f1ea7b, v0.2.10): gopls'e `staticcheck` ve `unusedparams`, `shadow`, `nilness`, `unusedwrite` gider; Go ayar sayfasında her biri için toggle var. Probe SA4017 ve diğer diagnostics'i kaydetti. golangci-lint 2.15.0 platforma göre sabit indirme ile kayıtlı, save'de arka planda çalışır; varsayılan kapalı. golangci-lint sonra gerçekten çalıştırıldı (ReStudio-langs 7e91d37): checksum'lar release ile aynı, iki bug düzeldi (UTF-8 byte kolonu, `typecheck` sorunları). Varsayılan kapalı kalır.
- [x] .NET: derlenmiş kütüphaneler için decompile edilmiş kaynağa gitme (Roslyn'in bu özelliği LSP üzerinden çalışıyor mu, ölç). Tip adı değişince dosya adını da değiştir (C# kuralı; Roslyn dosyayı yeniden adlandırmıyor). Diagnostic mesajlarını IDE'nin dilinde iste (Faz 0 bulgusu: mesajlar sistem dilinde geliyor). Projedeki NuGet analyzer'larının ve `.editorconfig` seviyelerinin uygulandığını doğrula.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 1c5d81f): definition `$TMPDIR/MetadataAsSource`'a gider, dosya salt okunur ve banner'lı açılır. Tip adı dosya adıyla aynıysa rename dosyayı da değiştirir. `initialize`'daki `locale` IDE dilini gönderir. NuGet analyzer'ları ve `.editorconfig` seviyeleri ek ayarsız çalışıyor. Kontrol edilmedi: IDE'de elle.
- [x] PHP (en büyük açık): PHPStan veya Psalm'ı ek diagnostics kaynağı olarak bağla; Phpactor'un tip hatası yakalaması zayıf. Laravel için `barryvdh/laravel-ide-helper` stub'larını öner ve kullan (`view()` yanlış alarmı, facade'lar). Intelephense kullanıcısı için lisans anahtarı ayarı ekle; ücretli özellikler (rename, code action) lisansla açılır.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 66f2cdf): PHPStan 2.3.7 save'de ve Tools > Run PHPStan ile (Docker'da da), Laravel ide-helper bildirimi, Intelephense lisans anahtarı (PasswordSafe). Psalm eklenmedi. Kalite düzeltmeleri (ReStudio-langs f899344, PHP suite 25/32 → 28/32): Laravel projesinde `worse.missing_member` varsayılan olarak yok sayılır (ide-helper dosyaları bu yanlış alarmları gidermedi); aynı anda açılan dosyalarda Phpactor diagnostics vermiyordu, `PhpactorRelint` bunları tek tek `didSave` ile yeniden lint ettirir; ide-helper `meta` komutu bellek limitine takılıyordu, `-d memory_limit=-1` ile çalışır.
- [x] PHP: Phpactor'un definition ve completion kalitesini Laravel projesinde ölç; Intelephense ile karşılaştır, varsayılan sunucu kararını ölçüme göre ver.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 0a098ca): laravel.io'da 60 kontrol; ikisi de 44/60. Intelephense daha hızlı ve facade'larda daha iyi, ama ücretsiz modda rename ve code action yok. Karar: varsayılan Phpactor kalır (ReStudio-langs `docs/php-servers.md`).

**Bitti kriteri:** Her LSP dili için ölçüm tablosu var, vakalar CI'de çalışıyor, ve her özellik ölçülen projede beklenen sonucu en az %90 veriyor. %90'ın altındaki her özellik için sebep (sunucu sınırı mı, bizim hatamız mı) yazılı.

- [x] Doküman yorumlarının render'ı diff ekranında ve her dilde (istek: Onur, 14 Aralık 2026). Ayar ilk açılışta bir kez açılır. Değişen yorum metin kalır, böylece fark görünür.
  - Yazıldı: diff (yan yana, tek taraf, unified, üç taraf) için `ReStudioDiffDocRender` ve `ReStudioDiffFolding`; PHP, JS/TS ve Go yorumları için ReStudio-langs `core/doc/`.
  - Kontrol edildi (14 Aralık 2026): `ReStudioDiffDocRenderTest` 6/6, upstream doc render testleri 19/19, `platform/diff-impl` testleri 200/200, langs `core`, `go`, `php`, `web`, `dotnet` testleri. Gerçek IDE'de editör ve yan yana diff resmine bakıldı (PHP ve Go).
  - Kontrol edilmedi: gerçek IDE'de unified ve üç taraflı diff, JS/TS diff'i. Merge ekranı kapsam dışı.

### Faz 9: Java, Lombok ve Spring (IDEA seviyesi hedefi)

Karar (13 Kasım 2026): Spring desteği IntelliJ IDEA Ultimate seviyesini hedefler. Bu, Faz 8'deki "inspection kataloğu yazılmaz" kuralına bir istisnadır. Ultimate'ın Spring plugin'i kapalı kaynak; kodu alınmaz. Kendi plugin'imiz community'deki Java PSI ve UAST üzerine yazılır. Yeni modül: ReStudio-langs `spring/`. Language server değil, IntelliJ plugin'i.

**Lombok**

- [x] Lombok plugin'ini (`plugins/lombok`, IDEA'dakiyle aynı kod) ReStudio'ya paketle
  - Yazıldı (13 Kasım 2026): `ReStudioPlugins.SOURCE_PLUGIN_MODULES`. Lokal unsigned installer (263.7307.1019, macOS aarch64) build edildi; `fork/smoke-test.sh` geçti ve `idea.log` Lombok'u hatasız yüklenmiş gösteriyor. Lombok kullanan gerçek bir projede denenmedi. Linux installer'larında smoke test yok.
  - Kurulu IDE'de denendi (14 Kasım 2026, 1020 build, `testdata/spring`): `@RequiredArgsConstructor` sınıflarında "final field" hatası yok, Lombok hatasız yüklü. `v0.2.0` ile yayında.

**Spring 1: bean modeli ve autowire inspection**

- [x] Bean modeli: `@ComponentScan` ve `@SpringBootApplication` paketleri, stereotype'lar (`@Component`, `@Service`, `@Repository`, `@Controller`, meta-annotation'lar), `@Configuration` + `@Bean`, `@Import`, `@Profile`, `@Primary`, `@Qualifier`, generic tipler. Model dosya değişince cache'ten güncellenir.
  - Yazıldı (13 Kasım 2026): ReStudio-langs `spring/` (`dev.restudio.spring`), commit `2774fdf`. Ayrıca Spring Data repository'leri, `@EnableConfigurationProperties` / `@ConfigurationPropertiesScan`, `FactoryBean`. Cache: `PsiModificationTracker` + root değişikliği. Fixture testleri var; `fork/smoke-test.sh` ve fork içinde elle deneme yapılmadı.
- [x] Inject noktası ile bean arasında gutter ikonu ve iki yönlü navigasyon (field, constructor, setter, `@Autowired`, `@Inject`, `@Resource`, constructor injection annotation'sız da).
  - Yazıldı (13 Kasım 2026): implicit, record ve Lombok `@RequiredArgsConstructor` constructor'ları dahil; `@Bean` parametreleri de. Fixture testleri var; IDE'de elle tıklanmadı.
  - Kurulu IDE'de (14 Kasım 2026, 1020 build): gutter ikonları göründü. İkona tıklayıp gitme denenmedi; arka plan tıklaması ikona değil editör tab'ına düşüyor.
- [x] Inspection'lar: "Could not autowire. No beans found", "More than one bean", bulunamayan `@Qualifier`. Quick fix: `@Qualifier` ekle, `@Primary` öner.
  - Yazıldı (13 Kasım 2026): testdata/spring ile gerçek Spring Boot 3.5.0 jar'larında entegrasyon testi: petclinic'te sıfır uyarı, `cases` paketinde 4 beklenen uyarı. IDEA Ultimate ile karşılaştırma yapılmadı (beklenen sonuçlar elle yazıldı).
  - Sandbox IDE (13 Kasım 2026, dev build + Lombok): `testdata/spring` Gradle sync'ten sonra editörde 4 hata ve gutter ikonları göründü. Headless `idea inspect` sadece Spring profiliyle aynı 4 sonucu verdi; petclinic ve properties/YAML'da sonuç yok. Lombok olmadan `@RequiredArgsConstructor` sınıflarında Java "final field" hatası çıkar; Spring plugin'i Lombok'un paketlenmesine dayanır. Gutter navigasyonuna tıklanmadı.
  - Kurulu IDE'de denendi (14 Kasım 2026, 1020 build): `cases` paketinde 4 beklenen hata doğru satırlarda. IDEA Ultimate ile karşılaştırma hâlâ yok (Faz bitti kriteri).
- [x] Spring Boot auto-configuration: `META-INF/spring/...AutoConfiguration.imports` ve `@ConditionalOnClass` / `@ConditionalOnMissingBean` / `@ConditionalOnProperty`. Çözülemeyen koşulda yanlış alarm vermemek için uyarıyı bastır.
  - Yazıldı (13 Kasım 2026): `AutoConfiguration.imports` + eski `spring.factories`; `@ConditionalOnClass`/`@ConditionalOnMissingClass` değerlendirilir, diğer koşullu bean'ler 'olabilir' sayılır ("no beans" bastırılır, belirsizlikte sayılmaz). Kütüphane interface tipleri için "no beans" hiç raporlanmaz.
- [x] `application.yml` / `.properties`: `spring-configuration-metadata.json` ile completion, doküman, bilinmeyen anahtar uyarısı; `@Value` ve `@ConfigurationProperties` navigasyonu.
  - Yazıldı (13 Kasım 2026): YAML completion iç içe değil noktalı anahtar ekler (`jpa.show-sql:`). Bilinmeyen anahtar uyarısı sadece metadata kök'lerinde (`spring`, `server`, ...) ve `@Value` kullanılmayan anahtarlarda. Fixture testleri var.
- [x] Spring Boot run configuration'ı (main sınıf, aktif profile'lar).
  - Yazıldı (13 Kasım 2026): `ApplicationConfiguration` alt sınıfı, profiller `-Dspring.profiles.active` olarak; editörde "Active profiles" fragment'ı. Producer testi var; IDE'de çalıştırılmadı.

**Bitti kriteri:** Seçilen 2-3 açık kaynak Spring Boot projesinde (biri `spring-petclinic`) autowire uyarıları ve navigasyon sonuçları IDEA Ultimate ile vaka listesine göre aynı. Yanlış alarm sıfır, fark listesi yazılı.

**Spring 2: bean graph (ayrı faz)**

- [x] Bean modelinden bağımlılık grafiği. Ultimate'ın Diagrams altyapısı kapalı kaynak; çizim JCEF ve bir JS graph kütüphanesiyle. Zoom, filtre (paket, profile), bean'e tıklayınca koda gitme.
  - 14 Kasım 2026, ReStudio-langs `e588899` (release `v0.2.1`): `spring/.../graph/`. Veri mevcut bean modelinden ve `InjectionResolver`'dan gelir. Çizim JCEF tool window'da, plugin içindeki kendi SVG renderer'ıyla; ağ erişimi yok. Zoom/pan, paket/profile/library filtresi, isimle arama, dependency/dependent highlight, tıklayınca koda gitme. Unresolved ve ambiguous injection point'ler inspection ile aynı sonuçlarla ayrı edge stilinde. "Show Bean Graph": gutter menüsü, Project view ve editör context menüsü.
  - Paketleme (14 Kasım 2026, `0045236081b5`): `fork/bundled-plugins.tsv` dil plugin'lerini 0.2.1'e aldı ve Spring'i ekledi. Lokal unsigned installer (263.7307.1020) build edildi; `check-bundled-plugins.sh` iki Linux arşivinde Spring ve Lombok'u buldu; macOS aarch64 `smoke-test.sh` geçti ve log'da altı ReStudio plugin'i 0.2.1 ile, Lombok hatasız yüklü. Linux installer'larında smoke test yok.
  - Kontrol edildi: `BeanGraphTest` (9 test), gerçek Boot jar'larıyla `PetclinicIntegrationTest`; 300 bean yaklaşık 0.4 sn. Renderer Chromium'da 321 node ile denendi. Sandbox IDE'de plugin hatasız yüklendi.
  - Kontrol edilmedi: tool window, gutter menüsü ve Project view action'ı IDE'de tıklanmadı; JCEF ile Kotlin arasındaki mesajlar ve tema değişimi denenmedi. Tool window Spring olmayan projelerde de görünüyor. Bean modeli `@SpringBootApplication` bean'ine tam sınıf adını veriyor; Spring kısa adı kullanır.
  - Kurulu IDE'de denendi (14 Kasım 2026, 1020 build): tool window `NoClassDefFoundError` ile açılmadı. Spring plugin'i JCEF modülüne bağımlı değildi, bu yüzden classloader `JBCefBrowser`'ı görmüyordu. Düzeltildi: ReStudio-langs `ed061e7` (`v0.2.2`). Düzeltmeden sonra tool window filtre ve lejantla açıldı. Release `restudio/v0.2.0` hatalı 0.2.1'i içeriyor.
  - Release'teki `spring-0.2.2.jar` ile denendi (14 Kasım 2026, 1020 build): `testdata/spring`'de `CasesApplication` için graf 7 bean ve 5 bağımlılık gösterdi. Ambiguous ve unresolved edge'ler inspection ile aynı. Eski `.idea` ile Gradle modülü yüklenmemişti ve graf boştu; temiz import sonrası düzeldi. Kontrol edilmedi: düğüme tıklayıp koda gitme, tema değişimi.

### Faz 10: .NET Solution görünümü (Rider seviyesi hedefi)

ReStudio-langs `dotnet/` içinde, Project tool window'a "Solution" adlı bir pane. Kaynak: Faz 2'deki `.sln`/`.slnx`/`.csproj` modeli.

- [x] Ağaç: solution → solution folder'lar → projeler → Dependencies (framework, NuGet paketleri, proje referansları) → dosya ve klasörler. Nested dosyalar (`.razor.cs`, `.Designer.cs`, `appsettings.*.json`) ana dosyanın altında.
  - 13 Kasım 2026, ReStudio-langs `bfaf179`: `dotnet/.../solution/` (`SolutionViewPane`, `SolutionNodes`, `SolutionModel`, `SolutionFile`, `ProjectContent`). Solution yapısı `.sln`/`.slnx` dosyasından okunur (`dotnet sln list` solution folder ve solution item vermiyor); dosyalar `dotnet msbuild -getItem` ile gelir (Compile, Content, None, EmbeddedResource, Folder ve diğerleri; `DependentUpon`, `Link`, `Visible`). Nesting: önce `DependentUpon`, sonra isim kuralları. Solution varsa pane varsayılan pane.
  - Kontrol edildi: `SolutionViewTreeTest` gerçek MSBuild ile `Shop.sln`'in tam ağacını (8 proje, Dependencies, nested appsettings) ve geçici bir projede `.razor.cs`/`.razor.css` nesting'ini, `Link`'i, `Compile Remove`'u karşılaştırır. `SolutionModelTest` parser ve nesting kurallarını test eder. MSBuild çıktısında xunit paketinin `Visible=False` `.dll` item'ları görüldü; bunlar gizlenir.
  - Kontrol edildi (13 Kasım 2026): sandbox IDE'de `Shop.sln` ağacı ekran görüntüsüyle görüldü. Solution varsayılan pane; src/tests solution folder'ları, 8 proje ve hedef framework, Dependencies ve Properties düğümleri, startup proje (`Shop.Worker`) kalın. Log'da hata yok.
  - Kontrol edilmedi: Rider ile yan yana karşılaştırılmadı. Gerçek büyük bir solution denenmedi. Düğümler açılıp tıklanmadı.
- [x] Proje dışı dosyalar gizli; "Show All Files" ile görünür. `Compile Remove` / `None Include` kurallarına uyar.
  - Kontrol edildi: Show All Files açıkken `bin`, `Web.csproj` ve `Compile Remove` dosyası gri ("not in project") görünür; kapalıyken gizli (`SolutionViewTreeTest`). Toolbar butonu arayüzde denenmedi.
- [x] Dosya ekleme, silme, taşıma ve rename `.csproj`'u gerektiğinde günceller (SDK-style projede çoğu zaman gerekmez).
  - `CsprojFileListener` + `CsprojEditor`: default item'ı olmayan (eski tip veya `EnableDefault*Items=false`) projede yeni dosyaya `Compile`/`None` item ekler; silmede `Include`/`Update` item'larını kaldırır; rename/taşımada `Include`/`Update`/`Remove` yollarını ve `DependentUpon`'u günceller. Refresh'ten gelen (IDE dışı, örn. `git checkout`) değişiklikler yok sayılır.
  - Kontrol edildi: gerçek VFS event'leriyle platform testi (SDK projede yeni dosya → değişiklik yok, rename → `None Update` yolu güncellendi; eski tip projede add/delete). Kontrol edilmedi: değişiklikten sonra `dotnet build` çalıştırılmadı; projeler arası taşıma test edilmedi.
- [x] Bağlam menüsü: proje referansı ekle, NuGet paketi ekle (mevcut NuGet penceresi), Build / Rebuild / Clean proje bazında, startup project seç.
  - Yapıldı (10 Aralık 2026, ReStudio-langs 240824e, v0.2.10): Add Project Reference, NuGet, proje bazında Build / Rebuild / Clean, Set as Startup Project (solution başına saklanır, kalın gösterilir; yeni .NET run configuration onu çalıştırır). `dotnet` ToolInstaller'dan gelir, EDT dışında çalışır. Test komutları scratch projelerde çalıştırdı. Kontrol edilmedi: menü IDE'de.
  - Yazıldı, derlendi, test yok ve arayüzde denenmedi: Build / Rebuild (`--no-incremental`) / Clean (Run penceresinde, hata satırı linkli), Set as Startup Project (run configuration seçer veya oluşturur; startup proje kalın), Add Project Reference (checkbox listesi, döngü yapan projeler hariç; `dotnet add/remove reference`), Manage NuGet Packages (NuGet penceresini projeyle açar), Edit Project File.

**Bitti kriteri:** `testdata/dotnet/Shop.sln` ve gerçek bir çok projeli solution, Rider'daki ağaçla aynı yapıda görünüyor; dosya işlemleri `dotnet build`'i bozmuyor.

### Faz 11: Veri araçları (DataGrip benzeri, süre tasarımdan sonra belirlenecek)

ReStudio-langs içinde yeni bir `data` plugin'i. SQL ve NoSQL veritabanları, Kafka ve Elasticsearch tek bir arayüzden yönetilir.

Karar (11 Aralık 2026): hazır plugin bundle edilmeyecek, her şey kendi plugin'imizde yazılacak. Gerekçeler:
- Mongo, Redis, Kafka ve Elasticsearch için 263 ile uyumlu, açık kaynak ve bakımı süren bir plugin yok. MongoQuery 2020'den beri güncellenmiyor. Redis Helper (MIT) 261.*'de kalıyor. Diğerleri ücretli ya da freemium.
- Database Navigator (Oracle, Apache 2.0) sadece SQL'i kapsar. Ayrı ve eski bir arayüzü var. Onu bundle edip sonra çıkarmak gereksiz bir ara adım olur.
- Acil kullanım ihtiyacı yok. Hedef, ilk yayında aracın kullanışlı olması.

Mimari: ortak bir çatı ve her veri kaynağı için bir adapter. Çatı şunları verir:
- Bağlantı listesi ve bağlantı ayarları. Şifreler IDE'nin şifre deposunda (`PasswordSafe`) durur.
- SSH tunnel ve TLS.
- Bir tool window içinde kaynak ağacı.
- Sorgu ve komut konsolu, geçmiş.
- Sayfalı, düzenlenebilir sonuç tablosu ve export (CSV, JSON).

Driver'lar resmi ve açık kaynak Java kütüphaneleri olur: JDBC (PostgreSQL, MySQL, SQLite), `mongodb-driver-sync`, Lettuce ya da Jedis, `kafka-clients`, Elasticsearch Java client. Lisansları bundle etmeden önce kontrol edilecek.

- [x] Çatı tasarımı: adapter arayüzü, bağlantı modeli, tool window ve sonuç tablosu.
  - Yapıldı (11 Aralık 2026, ReStudio-langs `data/`, `faafe9a`): `DataAdapter` ve `DataSession` (ağaç, `execute`, önizleme sorgusu), `DataConnections` (uygulama seviyesinde, `restudio-data.xml`), şifreler `PasswordSafe`'te. `DataSessions` her bağlantı için bir oturum tutar ve çağrıları sırayla, EDT dışında çalıştırır. "Databases" tool window'u: bağlantı ekleme, düzenleme, silme, refresh, disconnect, satırlar açılınca yüklenir. Konsol bir editör sekmesidir: üstte metin, altta sonuç tablosu; Cmd+Enter seçimi ya da imlecin olduğu ifadeyi çalıştırır. Tabloya çift tıklama ilk 100 satırı açar.
  - Eklendi (11 Aralık 2026): konsol metni bağlantı başına IDE config klasöründe saklanır (`restudio-data/consoles/<id>.<uzantı>`). Açık konsol tekrar kullanılır; tablo önizlemesi konsolun sonuna eklenip çalışır. Sonuç CSV olarak kopyalanır ya da CSV/JSON olarak kaydedilir. Kontrol edildi: export ve konsol saklama testleri. Kontrol edilmedi: kaydetme dialog'u IDE'de.
  - SSH tunnel (11 Aralık 2026, JSch fork 2.28.9, BSD-3): bağlantı dialog'unda "SSH Tunnel" bölümü; şifre ya da key dosyası (passphrase ile). Host ve port, SSH sunucusunun gördüğü DB adresidir; IDE `127.0.0.1:<boş port>`'tan forward eder. Host key ilk bağlantıda saklanır (`restudio-data/known_hosts`, OpenSSH `accept-new` gibi), değişmiş key bağlantıyı durdurur. Şifreler `PasswordSafe`'te, ayrı kayıtla. Kontrol edildi: Docker'da sadece SSH sunucusunun eriştiği PostgreSQL'e şifre ve ed25519 key (passphrase'li) ile bağlantı, yanlış şifrede "Auth fail", aynı adreste yeni host key'de red. Kontrol edilmedi: dialog IDE'de, jump host.
  - Jump host (11 Aralık 2026): `[user@]host[:port]`; önce jump host'a bağlanır, SSH sunucusuna onun üzerinden gider, aynı şifre ya da key kullanılır. SSH sunucusunun host key'i kendi adıyla saklanır (`HostKeyAlias`). Kontrol edildi: Docker'da DB ve SSH sunucusu sadece Docker ağındayken, makinede portu olan tek jump host üzerinden PostgreSQL bağlantısı.
  - TLS (11 Aralık 2026): her bağlantıda üç mod: kapalı, açık ama sertifika kontrolsüz, sertifika ve host adı kontrollü; isteğe bağlı CA dosyası (PEM). PostgreSQL `sslmode` (CA yoksa sistem CA'ları için `DefaultJavaSSLFactory`), MariaDB `sslMode`/`serverSslCert`, Redis `SslOptions` (PEM geçici PKCS12 store'a yazılır), MongoDB `SslSettings`, Kafka `SSL`/`SASL_SSL` (PEM truststore; kontrolsüz mod için kendi `SslEngineFactory`'si), Elasticsearch `HttpsURLConnection`. Kontrol edildi: Docker'da kendi CA'mızla PostgreSQL ve Redis: kontrolsüz mod, CA dosyasıyla tam kontrol, CA'sız kontrolde ret, Redis'te TLS'siz bağlantıda ret. Kontrol edilmedi: MongoDB, MySQL, Kafka ve Elasticsearch'te TLS; SSH tunnel ile tam kontrol (host adı 127.0.0.1 olur, eşleşmez).
- [x] SQL: PostgreSQL ve MySQL, sonra SQLite. Şema ağacı, sorgu konsolu, düzenlenebilir sonuç tablosu.
  - Yapıldı (11 Aralık 2026): JDBC adapter'ı PostgreSQL, MySQL/MariaDB ve SQLite için. Driver'lar plugin'in içinde: PostgreSQL 42.7.15 (BSD-2), MariaDB Connector/J 3.5.11 (LGPL-2.1, MySQL'e de bağlanır), sqlite-jdbc 3.55.0.0 (Apache 2.0). MySQL'in kendi driver'ı GPL olduğu için alınmadı. Ağaç: PostgreSQL'de şemalar, MySQL'de veritabanları, altında tables ve views, kolonlarda tip ve primary key. Sonuç en fazla 500 satır. Kontrol edildi: SQLite ile adapter, konsol ve ağaç testleri; Docker'da PostgreSQL 17 ve MySQL 8.4 ile ağaç, önizleme ve sorgu testleri (`-Prestudio.data.docker=true`); ifade ayırıcı testleri (string, yorum, `$$` gövdesi). Kontrol edilmedi: IDE'de gözle deneme, bağlantı dialog'u (test yok), büyük şemalarda hız.
  - Sonuç tablosunda düzenleme (11 Aralık 2026): `SELECT ... FROM <tek tablo>` sonucu, tablonun primary key'i sonuçta varsa düzenlenebilir. Join, `GROUP BY`, `DISTINCT` ve `UNION` düzenlenemez. Hücreye çift tıklayıp değiştirme, satır silme, Submit ve Revert. `<null>` yazmak NULL yapar. Değişiklikler tek transaction'da `UPDATE/DELETE ... WHERE <pk> = ?` ile yazılır; her biri tam 1 satır değiştirmezse hepsi geri alınır. PostgreSQL'de değerler tipsiz parametre gider, sunucu kolon tipine çevirir. Kontrol edildi: SQLite'ta konsol üzerinden değişiklik, NULL ve silme; Docker'da PostgreSQL ve MySQL'de integer key ile update/delete ve başarısız düzenlemede rollback.
- [x] SQL editörü: dialect'e göre highlighting ve şemaya göre autocomplete. Community sürümünde SQL dil desteği yok, DataGrip'teki kısım kapalı kaynak. Açık kaynak bir parser (örneğin JSqlParser) değerlendirilecek. Fazın en büyük riski bu.
  - Yapıldı (11 Aralık 2026): parser yerine metin tabanlı completion (`ConsoleCompletion`); highlighting TextMate'in SQL gramerinden gelir. Şema modeli bağlantı başına bir kez iki metadata çağrısıyla yüklenir (en fazla 5000 tablo, 100.000 kolon) ve konsol açılınca arka planda başlar; `CREATE/ALTER/DROP`, refresh ve disconnect modeli yeniler. `FROM/JOIN/INTO/UPDATE` sonrası tablolar ve şemalar, `alias.` sonrası o tablonun kolonları, `schema.` sonrası şemanın tabloları, diğer yerlerde ifadedeki tabloların kolonları, tablolar ve keyword'ler gelir. `.` ve kelime başında popup kendiliğinden açılır. Redis'te komut adları (satırın ilk kelimesi), MongoDB'de `db.` sonrası collection'lar, `db.c.` sonrası metotlar, argümanda örnek dökümanların alanları ve `$` operatörleri gelir. Kontrol edildi: completion kuralları için birim testleri, editörde SQLite ile gerçek completion, Docker'da PostgreSQL, MySQL ve MongoDB modelleri. Kontrol edilmedi: popup'ın IDE'de gözle görülmesi, büyük şemada yükleme süresi.
  - Sınır: alt sorgu ve CTE içindeki alias'lar çözülmez; parser yok.
- [x] Redis: key ağacı (`:` ile gruplanır, `SCAN` ile okunur), tipe göre değer görüntüleme ve düzenleme, TTL, komut konsolu.
  - Yapıldı (11 Aralık 2026, Jedis 8.1.0, MIT; SLF4J IDE'den gelir): key ağacı `:` ile gruplanır, `SCAN` ile en fazla 5000 key okunur, key'in tipi pipeline ile alınır. Key'e çift tıklama tipe göre komut açar (GET, HGETALL, LRANGE, SMEMBERS, ZRANGE WITHSCORES, XRANGE). Konsol her satırı bir komut olarak `redis-cli` gibi çalıştırır; HGETALL ve WITHSCORES iki kolonlu tablo verir. Bağlantı dialog'unda "Database" alanı DB numarasıdır. Kontrol edildi: Docker'da Redis 8 ile ağaç, önizleme, komut ve hata testi; komut satırı ayırıcı testleri.
  - TTL ve düzenleme (11 Aralık 2026): ağaçta key'in tipi ve TTL'i (`string, TTL 500 s`), tip ve TTL tek pipeline'da. GET, HGETALL, LRANGE (başlangıcı 0 ya da pozitifse), SMEMBERS ve ZRANGE WITHSCORES sonucu düzenlenebilir: string `SET ... KEEPTTL` (TTL korunur), hash `HSET/HDEL`, list `LSET` ve silmede `MULTI` içinde işaret + `LREM`, set `SREM`, zset `ZADD XX/ZREM`. GET artık tek hücreli tablo verir. Kontrol edildi: Docker'da Redis 8 ile her tip için düzenleme ve TTL'in korunması.
  - Sınır: stream düzenlenemez; NULL değer yok.
- [x] MongoDB: database ve collection ağacı, döküman görüntüleme ve düzenleme, sorgu konsolu (find, aggregate), index listesi.
  - Yapıldı (11 Aralık 2026, mongodb-driver-sync 5.17.0, Apache 2.0): ağaç database → collection ve view → index. Konsol mongosh gibi çağrıları alır: `db.c.find(...)` (`.sort/.skip/.limit` ile), `findOne`, `aggregate`, `countDocuments`, `distinct`, `insertOne/Many`, `updateOne/Many`, `replaceOne`, `deleteOne/Many`, `createIndex`, `drop`, `db.runCommand`, `use <db>`. Argümanlar relaxed JSON (tırnaksız key ve tek tırnak geçerli). Sonuç tablosunda her üst seviye alan bir kolon, iç içe değer JSON. Host alanı `mongodb://` ile başlarsa connection string olarak kullanılır. Kontrol edildi: Docker'da MongoDB 8 (kullanıcı ve şifreyle) ile ağaç, find, projection, aggregate, count, update ve delete testleri; parser testleri.
  - Döküman düzenleme (11 Aralık 2026): `find` ve `findOne` sonucu `_id` ile düzenlenebilir; hücre `$set` ile, satır `deleteOne` ile yazılır. Hücre metni JSON değeri olarak okunur (`12` sayı, `true` boolean), olmazsa string. Standalone sunucuda transaction yok. Kontrol edildi: Docker'da MongoDB 8 ile update. Sınır: tarih hücresi düzenlenince string olur.
  - Eksik: JavaScript (değişken, döngü) desteği yok.
- [x] Kafka: topic listesi ve ayarları, mesaj okuma (offset ya da zamandan) ve gönderme, consumer group lag.
  - Yapıldı (11 Aralık 2026, kafka-clients 4.4.0, Apache 2.0; sıkıştırma kütüphaneleri dahil, SLF4J hariç): ağaçta topic'ler (partition sayısı) → partition'lar (leader, offset aralığı) ve consumer group'lar (durum) → partition başına lag. Konsol her satırı bir komut olarak çalıştırır: `topics`, `describe`, `consume <topic> [--last N | --from-beginning | --offset N | --since <ISO zaman>] [--partition N] [--limit N]`, `produce <topic> [--key] [--header k=v] <değer>`, `groups`, `lag <group>`, `create-topic`, `delete-topic`. Mesaj UTF-8 değilse `0x…` hex gösterilir. Host alanı virgüllü broker listesi alabilir; kullanıcı varsa SASL (Database alanı mekanizma: PLAIN, SCRAM-SHA-256/512). Completion: komutlar, topic'ler, `--` seçenekleri. Kontrol edildi: Docker'da Kafka 4.4.0 (KRaft) ile topic oluşturma, header'lı produce, baştan ve son N okuma, ağaç, consumer group lag, describe, silme. Kontrol edilmedi: SASL, büyük topic'lerde hız.
  - Sınır: broker kendi advertised adresini verir; SSH tunnel ancak o adres tunnel adresiyse çalışır.
- [x] Elasticsearch: index listesi, mapping, sorgu konsolu (Query DSL).
  - Yapıldı (11 Aralık 2026): REST API ile, ek client kütüphanesi yok (JSON için Gson). OpenSearch de aynı API ile çalışmalı (denenmedi). Ağaçta index'ler (doküman sayısı, boyut, sağlık; `.` ile başlayanlar sonda) → mapping alanları (`address.city` gibi nokta yolu ve tipi). Konsol Kibana Dev Tools biçimini alır: metot satırı ve altındaki JSON gövde bir istektir. `_search` sonucu hit başına satır (`_index`, `_id`, `_score`, `_source` alanları); dizi yanıtı (`_cat?format=json`) tablo; diğer nesneler anahtar/değer. Hit'ler düzenlenebilir: `_update` ile kısmi doküman, silmede `_doc` DELETE, `refresh=true` ile. Hata yanıtında `type: reason` gösterilir. Host alanı tam URL de alabilir. Kontrol edildi: Docker'da Elasticsearch 9.5.7 ile mapping, ağaç, arama, düzenleme, silme, `_cat`, hata mesajı ve completion modeli.
- [x] Oracle, SQL Server ve Cassandra (11 Aralık 2026, Onur istedi).
  - Oracle (ojdbc11 23.26.4, Oracle Free Use Terms: değiştirilmemiş driver dağıtılabilir): Database alanı servis adı (varsayılan `FREEPDB1`); ağaç sadece kullanıcı şemaları (`oracle_maintained = 'N'`), kendi şeması önce. Önizleme `FETCH FIRST 100 ROWS ONLY`; SQL ifadesinin sonundaki `;` driver için atılır, PL/SQL bloğu korunur; tırnaksız ad büyük harfe çevrilir. Oturum `NLS_NUMERIC_CHARACTERS = '.,'` ile açılır: driver sayı biçimini JVM dilinden alıyor, Türkçe IDE'de `99.5` ORA-01722 veriyordu (testte bulundu). TLS `tcps` ile.
  - SQL Server (mssql-jdbc 13.6.3, MIT): ağaç mevcut veritabanının kullanıcı şemaları (`sys`, `INFORMATION_SCHEMA`, `guest`, `db_*` hariç). Önizleme `SELECT TOP 100`. Driver varsayılan olarak şifreler; TLS kapalıyken `encrypt=false`. Tuzak: driver `getSchemas(catalog, null)` için satır vermiyor, `getSchemas()` veriyor.
  - Cassandra (Apache Cassandra Java driver 4.19.4, shaded, Apache 2.0): Database alanı varsayılan keyspace; local datacenter contact point'ten bulunur. Ağaç keyspace → tablo → kolon (partition key ve clustering işaretli). Konsol CQL; `IF` ile yazma "applied / not applied" mesajı verir. Tam primary key'li tek tablolu `SELECT` düzenlenebilir: prepared `UPDATE/DELETE`, hücre metni kolon tipinin codec'iyle çevrilir. Driver `reference.conf`'u context class loader'dan okur; bağlanırken plugin class loader'ı verilir.
  - Kontrol edildi: Docker'da Oracle Free 23 (slim), SQL Server 2022 (Apple silicon'da x64 emülasyonu) ve Cassandra 5 ile ağaç, önizleme, düzenleme, silme ve completion modeli. Kontrol edilmedi: bu üçünde TLS, Oracle Wallet, Kerberos/Windows kimlik doğrulaması, ScyllaDB.
- [x] Connection string ve cluster (12 Aralık 2026, Onur istedi; ReStudio-langs `de620fd`, v0.2.15).
  - Bağlantıda opsiyonel URL alanı: SQL kaynaklarında `jdbc:...` (PostgreSQL multi-host dahil, `jdbc:mysql:` MariaDB driver'ına çevrilir), Redis'te `redis://`, `rediss://`, `redis-sentinel://host:26379#master`, MongoDB'de `mongodb(+srv)://`. URL varken host, port ve database alanları kullanılmaz; TLS "kapalı" ise TLS'i URL belirler.
  - Redis, Kafka, Cassandra ve Elasticsearch host alanında virgüllü node listesi alır. Elasticsearch ve Cassandra cevap vermeyen node'dan sonrakine geçer.
  - Redis modu sorulmaz: ilk cevap veren node'un `INFO server` → `redis_mode` değerine göre standalone, Cluster ya da Sentinel. Cluster'da ağaç her node'u tarar, konsol komutu ilk argümanın slot'una gider, liste silme Lua script'iyle yapılır. Client RESP2 konuşur (RESP3 map'leri tabloyu bozuyordu).
  - SSH tunnel tek adres taşır; URL ya da node listesiyle reddedilir.
  - Kontrol edildi: 52 test; Docker'da ilk node'u ölü Redis Cluster, şifreli master ve şifresiz Sentinel, Mongo replica set URL'si, ölü host'lu PostgreSQL multi-host URL'si, `jdbc:mysql:` URL'si, ölü node'dan sonra Elasticsearch ve Cassandra. Kontrol edilmedi: dialog IDE'de, Oracle TNS, SQL Server availability group, `mongodb+srv`, TLS'li cluster.

**Yayın kriteri:** ilk yayın çatı, SQL (PostgreSQL ve MySQL), Redis ve MongoDB bitince olur. Kafka ve Elasticsearch sonraki sürümlere girer. Durum (11 Aralık 2026): hepsi kod ve Docker testleriyle bitti (42 test, 12'si Docker'da). Onur IDE'de gözle denemeden yayın istedi: plugin ReStudio-langs v0.2.14 ve `restudio/v0.2.11` ile bundle edilir. IDE'de gözle deneme yayından sonraya kaldı.

**Bitti kriteri:** Docker'daki PostgreSQL, MySQL, Redis, MongoDB, Kafka ve Elasticsearch'e bağlanan, okuyan ve yazan platform testleri geçiyor. SSH tunnel üzerinden bağlantı en az bir kaynakta deneniyor.

## Repo yapısı ve Claude ile çalışma

İki public GitHub reposu: ince bir fork ve asıl işin yapıldığı plugin reposu. Claude Code günlük olarak plugin reposunda, Faz 6-7 ve upstream merge'lerinde fork reposunda çalışır.

```
<isim>-langs/                  # plugin reposu (Faz 1-5)
  settings.gradle.kts         # multi-module
  CLAUDE.md                   # mimari kurallar, komutlar, aktif faz; plana link
  core/                       # SDK bulucu, server yöneticisi, ortak DAP ve test adaptörleri
  dotnet/                     # Roslyn LS, solution modeli, netcoredbg, NuGet
  go/                         # gopls, go.mod modeli, Delve, go test
  web/                        # TS/JS, Vue, Angular, CSS, ESLint, js-debug, Vitest/Jest
  php/                        # Phpactor, composer modeli, Xdebug, PHPUnit/Pest
  testdata/                   # her dil için Faz 0'da seçilen örnek proje

<isim>-ide/                    # intellij-community fork'u = bu repo (ReStudio) (Faz 6-7)
  CLAUDE.md                   # fork kuralları: JetBrains kodu değiştirilmez, sadece marka/paketleme
  docs/plan.md                # bu plan; tek kopya burada, tik atılan görevler
  docs/upstream-sync.md       # upstream merge adımları
  .github/workflows/          # installer build'leri, release
  ... (intellij-community'nin kendisi; değişiklikler ürün tanımı, marka dosyaları ve bundled plugin listesiyle sınırlı)
```

Her dil modülü ayrı bir plugin `.zip`'i üretir ve `core`'a bağımlıdır; böylece resmi IntelliJ kullananlar da sadece istedikleri dili kurabilir.

**Teknoloji yığını**

| Parça | Seçim |
| --- | --- |
| Dil | Kotlin 2.4, JDK 25 (platform 263 en az Java 25 ister: `product-info.json`, `minRequiredJavaVersion`) |
| Build | Gradle 9.8 + IntelliJ Platform Gradle Plugin 2.19 |
| Hedef IDE | Plugin: platform 263 (2026.3) ve üstü · Fork: `idea/263.7307.200` (= `idea/2026.3`) tag'inden başlayan `main` |
| LSP/DAP istemcisi | LSP4IJ (bundled plugin) |
| Language server'lar | Roslyn LS, gopls, vtsls, vscode-langservers-extracted, Vue LS, Angular LS, Tailwind LS, ESLint LS, Phpactor |
| Debug adapter'lar | netcoredbg, Delve (`dlv dap`), vscode-js-debug, vscode-php-debug |
| Test | IntelliJ platform test framework + `testdata/` üzerinde dil başına entegrasyon testleri |

**Claude ile çalışma kuralları**

- `CLAUDE.md`'de: platform API kuralları (EDT'de ağır iş yok, read/write action kullanımı), paket yapısı, build/test komutları, aktif faz.
- Her görev = tek oturum, tek PR. Önce test (fixture veya testdata solution), sonra implementasyon.
- Platform API'lerinde Claude'un bildiği eski API'leri kullanma riski var: deprecated uyarılarını build'de hata say, `runIde` ile her görevin sonunda elle dene.
- Language server ve debug adapter davranışını tahmin ettirme; LSP/DAP trafiğini loglayıp (LSP4IJ trace: verbose) gerçek mesajları Claude'a ver.
- Faz sonunda fork reposundaki `docs/plan.md`'de görevleri işaretle, bitti kriterini elle doğrula. Plugin reposunda planın kopyası tutulmaz.

Fork reposunda Claude'a verilecek ana kural: JetBrains'in kaynak dosyalarına dokunma, değişiklikleri marka ve paketleme dosyalarında tut. Her dokunulan upstream dosyası bir sonraki merge'de çakışma demek.

## Riskler ve açık sorular

En büyük risk kapsam: dört dil paketi ve bir fork'un sürekli bakımı tek kişi için ağır; bu yüzden dil dil sürüm çıkarmak şart. Rider ticari olmayan kullanımda ücretsiz olduğundan, projenin değeri açık kaynak bir alternatif sunmak ve öğrenmek.

| Risk | Etki | Önlem |
| --- | --- | --- |
| Kapsam: 4 dil paketi + fork, tek kişi için büyük | Yüksek | Dil dil sürüm çıkar (v0.1 = .NET); her fazın bitti kriteri sağlanmadan sonrakine geçme |
| Upstream merge maliyeti: JetBrains her sürümde binlerce dosya değiştiriyor | Yüksek | Sadece sürüm tag'lerine merge; JetBrains dosyalarına dokunma |
| Çok sayıda harici language server ve debug adapter'ın sürüm değişiklikleri | Yüksek | Hepsini sürüm sabitleyerek kur; güncellemeyi dil başına test ederek yap |
| Roslyn LS ve Vue LS gibi server'lar VS Code'a göre tasarlanmış, özel mesajlar kullanıyor | Orta | Faz 0'da LSP trace ile gerçek mesajları kaydet; yedek server'ları (csharp-ls, typescript-language-server) hazır tut |
| Frontend desteği JetBrains'in kapalı kaynak JS/TS desteğinin gerisinde kalır | Orta | README'de beklentiyi net yaz; LSP'nin verdiğiyle yetin |
| Fork build'i ağır; GitHub Actions standart runner'ları yetmeyebilir | Orta | Faz 0'da ölç; gerekirse self-hosted runner |
| Marka ihlali: "IntelliJ", JetBrains logoları veya benzer isim | Yüksek | Ayırt edici bir isim; arayüz, installer ve README'de JetBrains ile bağlantı olmadığını belirt |
| Paketlenen bileşenlerin lisans yükümlülükleri | Orta | Faz 7'de NOTICE ve lisans listesi; sorunlu olanları ilk açılışta indir |
| Public projeye gelen issue/PR yükü | Orta | Desteklenen diller ve platformları README'de net yaz; issue şablonu |

**Açık sorular**

- [x] IDE'nin adı ne olacak? (JetBrains markalarına benzemeyen, GitHub'da ve domain olarak boş bir isim)
  - Cevap (9 Kasım 2026): ReStudio.
- [x] Hangi işletim sistemleri için installer çıkacak? İlk sürüm tek platformla sınırlanabilir.
  - Karar (Onur, 15 Kasım 2026): Şimdilik sadece macOS (Apple silicon). Linux ve Windows işleri bekler.
- [x] Dil sırası doğru mu? (Öneri: .NET → Go → frontend → PHP)
  - Karar (Onur, 15 Kasım 2026): Frontend (JS/TS, HTML/CSS, React, Vue, Angular) en sona. Sıra: .NET, Go, PHP, Java ve Spring, sonra frontend. Faz 8'deki frontend vakaları da en sona kalır.
- [x] Roslyn LS mi csharp-ls mi; vtsls mi typescript-language-server mı? Faz 0 ölçümüne göre öneri:
  - Karar (15 Kasım 2026): Onur seçimi bana bıraktı. Aşağıdaki öneri geçerli: C# için Roslyn LS, TypeScript için vtsls.
  - **C#:** Varsayılan Roslyn LS (Microsoft'un resmi server'ı, `solution/open` ile 12 sn'de tam çalışıyor). csharp-ls yedek kalsın: aynı özellikleri özel mesaj gerektirmeden veriyor, ama tek kişilik bir proje.
  - **TypeScript:** vtsls. typescript-language-server TS 7 projelerinde başlamıyor; plandan çıkar. TS 7 projelerinde projenin kendi `tsc --lsp` server'ı kullanılsın.
- [x] Language server'lar installer'a gömülecek mi, ilk kullanımda mı indirilecek? (lisans, installer boyutu, Node.js bağımlılığı)
  - Karar (15 Kasım 2026, Onur "ideal olan" dedi): İlk kullanımda, sabit sürümle ve SHA-256 kontrolüyle indirilir. Gerekçe: server'lar zaten dilin kendi aracını ister (`dotnet`, `go`, `node`, `php`); gömülü server bu bağımlılığı kaldırmaz. Gömmek installer'ı büyütür, server güncellemesini IDE sürümüne bağlar ve her server'ın lisansını installer'a taşır.
  - Uygulandı: .NET, Go ve PHP server'ları `ToolInstaller` ile kurulur (Faz 1, ReStudio-langs 9fc5475).
- [x] Dart plugin'inin ve intellij-community'deki Python plugin'inin fork'a bundled eklenmesinin lisans ve build açısından doğrulanması
  - 15 Kasım 2026: Build tarafı Faz 6'da doğrulandı. Lisanslar `fork/bundled-plugins.tsv`'de: Dart ve Python Apache 2.0, LSP4IJ EPL 2.0, Flutter BSD 3. Üçü de değiştirmeden dağıtmaya izin veriyor; NOTICE ve lisans listesi Faz 7'de eklendi.
  - Açık: Flutter plugin'indeki JxBrowser ticari lisanslı (Faz 7 notu). Hukuki kontrol yapılmadı.
- [x] Fork'tan JetBrains Marketplace'e erişim açık kalacak mı? Kullanım koşulları kontrol edilmeli.
  - Cevap (9 Kasım 2026): Açık kalıyor. README, Marketplace kullanım koşullarına link veriyor. Koşulların hukuki kontrolü yapılmadı.
- [x] Bir plugin `.zip`'ini fork'un installer build'ine bundled eklemenin doğru yolu; Faz 6 başında intellij-community build script'lerinden doğrulanacak.
  - Cevap (9 Kasım 2026): JetBrains vendor'lı plugin'ler `getAdditionalPluginPaths` ile `plugins/`'e, diğerleri `-Dplugin.path` ile `restudio-plugins/`'e gider (Faz 6).
- [x] Fork reposunda `.agents/skills/` silindi. Bu silme kasıtlı mı? Upstream merge'lerinde bu dosyalar tekrar gelir; her merge'de silmek mi, yoksa tutmak mı daha az çakışma yaratır?
  - Cevap (9 Kasım 2026): Silinmemiş. `main`'de `.agents/skills/` upstream ile aynı; bir şey yapmak gerekmiyor.

## Kaynaklar

- [LSP4IJ](https://github.com/redhat-developer/lsp4ij) ve [geliştirici rehberi](https://www.github.com/redhat-developer/lsp4ij/blob/main/docs/DeveloperGuide.md)
- [roslyn-language-server (NuGet)](https://www.nuget.org/packages/roslyn-language-server.linux-x64)
- [csharp-language-server](https://github.com/razzmatazz/csharp-language-server)
- [netcoredbg](https://github.com/samsung/netcoredbg)
- [The Rough History of .NET Core Debuggers](https://docs.lextudio.com/blog/the-rough-history-of-net-core-debuggers-b9fb206dc4aa)

* [intellij-community: kaynaktan build talimatları](https://github.com/JetBrains/intellij-community)
* [JetBrains: Core JavaScript and TypeScript Features Become Free in IntelliJ IDEA](https://blog.jetbrains.com/idea/2026/03/js-ts-free-support/)
* [Neowin: IntelliJ IDEA goes unified (açık kaynak build'lerin kapsamı)](https://www.neowin.net/news/intellij-idea-goes-unified-what-it-means-for-free-users-and-ultimate-subscribers/)
* [LSP4IJ: user-defined language server ve hazır şablonlar](https://www.github.com/redhat-developer/lsp4ij/blob/main/docs/UserDefinedLanguageServer.md)
* [Flutter plugin for IntelliJ](https://github.com/flutter/flutter-intellij)
