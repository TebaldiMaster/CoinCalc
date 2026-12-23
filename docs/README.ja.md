<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | **日本語**

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Linux、Android、Windows、macOS、iOS向けの通貨計算・為替チャートアプリ。**

[![バージョン](https://img.shields.io/badge/version-0.5.3-blue.svg)](CHANGELOG.ja.md)
[![ライセンス: MIT](https://img.shields.io/badge/License-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

---

## 目的

**CoinCalc** は Zorin OS / GNOME 環境に自然に調和する高速・高精度な通貨換算アプリです。リアルタイム為替レート、**Wise** の手数料・税金シミュレーション、過去30年までの為替チャートを1つの軽量アプリで利用できます。

## ご注意 (Warnings)

> OS の仕様により実装不可能な制限事項は [`WARNINGS.md`](../WARNINGS.md) に記録しています:
- **Android (`.apk`):** Google Play 以外ではシステムの確認画面なしでのサイレント APK 更新が制限されます。初回更新時は不明なアプリのインストール許可画面へ案内し、`.apk` インストーラを直接起動します。
- **iOS (`.ipa` Sideload):** iOS サンドボックス制限により直接インストールできないため、`AltStore` / `SideStore` / `Sideloadly` のガイド（無料アカウントは7日ごとに再署名）を表示します。
- **macOS (`.dmg`)・Windows ポータブル (`.zip`):** サイレント置換の代わりに GitHub Releases を開きます。macOS での初回起動時は、**システム設定 → プライバシーとセキュリティ → このまま開く** でアプリを許可します。

## 配布チャンネル

普段の利用には安定版を推奨します。実験版にはGitHubで「Pre-release」と表示され、不具合が含まれることがあります。チャンネルはプラットフォームごとに設定されます。

| プラットフォーム | 安定版 | 実験版 |
| --- | --- | --- |
| Linux | [linux-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.4.4) | [linux-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/linux-v0.5.2.1-r1) |
| Android | [android-v0.4.4.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.4.4.1) | [android-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/android-v0.5.2.1-r1) |
| Windows | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [windows-v0.5.2.1-r1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/windows-v0.5.2.1-r1) |
| macOS | [v0.4.3.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.4.3.2) | [macos-v0.5.2.1](https://github.com/TebaldiMaster/CoinCalc/releases/tag/macos-v0.5.2.1) |
| iOS | [ios-v0.4.4](https://github.com/TebaldiMaster/CoinCalc/releases/tag/ios-v0.4.4) | [v0.5.2](https://github.com/TebaldiMaster/CoinCalc/releases/tag/v0.5.2) |

表には過去のパッケージも含まれています。macOSとiOS向けのパッケージは、有料のApple開発者署名なしの `.dmg` と `.ipa` で配布しています。インストール手順とSHA-256チェックサムは、各リリースページをご覧ください。

共有Rustコアはバージョン管理されたC ABI 1.2を提供します。LinuxはGTKとPython、AndroidはJetpack ComposeとKotlin、Windows、macOS、iOSはFlutterとDartを使用します。v0.5.3では、両替モードと支払いモード、カード手数料カタログが加わりました。[プライバシーポリシー](privacy.ja.md)。 [開発ブランチとリポジトリ構成](../docs/repository-layout.md).

## 主な機能

- **マルチ通貨比較 (2〜4列):** 最大4通貨を同時表示 (`+` / `×`)、双方向入力、隣接通貨の入れ替え (`⇄`)、前回通貨の自動記憶。
- **同時取得元 (法定通貨 + 暗号資産):** **CoinGecko**・**Binance**・**Kraken**・**Yahoo Finance (Crypto)**（主要12銘柄 + **Pearl (`PEARL`)**、単位スケール、自動切替）、**Bank of Canada**、**ズーム (`Ctrl + Scroll` / `Ctrl+0`)** 対応。
- **複数のレート取得元:** **Wise**（手数料・税込み切替対応）、**Yahoo Finance**、**AwesomeAPI**、**Frankfurter (ECB)**、**Banco Central do Brasil (PTAX)**、**Open ExchangeRate-API**。
- **電卓機能＆3種コピーボタン:** 入力欄での数式計算 (`150 + 45`, `200 * 1.15`, `%`)、デスクトップ入力欄内アイコン（**手動** / **自動**切替）、下部 **「閉じる ↑」** ボタン、**結果**・**`𝑓𝑥` 数式**・**概要＋取得元** の3種コピー（モバイルトースト付き）。
- **シンプル / チャートモード (`Ctrl+G`)・モーダルヘルプ (`?` / `Ctrl+H`):** **Cairo** 推移グラフ（**1h**〜**30年**・**カスタム**）、**自動カスケード＆取得元同期切替**、**カード内 10 色カラー選択**、最安・最高・変動率 (`%`)、ホバー表示。
- **カスタマイズ (`Ctrl+,` / `Ctrl+S`):** 小数点2〜10桁、**Glass**標準/システム/ライト/ダーク、全機種対応 **自由 RGB/HSV ピッカー**・**自動コントラスト維持 (`WCAG >= 4.2:1`)**、**デスクトップショートカット作成**、言語連動 **日付・時刻形式**、**`通貨コード — 名称`**、6言語履歴・更新ガイド対応。
- **診断とフィードバック:** 統一エラーカタログ [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md) (`CC-*`)、次回起動時クラッシュ確認、7日経過ログ自動削除、**Formspree** 直接送信＋**GitHub Issues** 対応。

## 使用技術

- **Python 3・GTK 4 & Libadwaita + Pango (`PyGObject`)・Cairo (`pycairo`)・CSS・SVG:** Linux ネイティブ版・デスクトップショートカット・Windows GTK 4 版 (`PyInstaller`)
- **Dart & Flutter (`flutter/`):** **Windows**・**iOS**・**macOS** 向け **Material You (Material 3)** ビルド（`fl_chart`・`http`・`shared_preferences`・`url_launcher`）
- **Kotlin & Jetpack Compose (`platforms/android/`):** **Glassmorphism**・`Canvas` グラフ・物理ショートカット・`FileProvider`・R8/ProGuard 対応 Android ネイティブ版 (`Gradle`)
- **HTML5・CSS3・JavaScript (`site/`):** **Formspree REST API** 搭載 GitHub Pages 公式サイト
- **パッケージング & CI/CD:** `.deb`・`.flatpak`・**Inno Setup** (`.exe`)・`.ipa`・`.dmg` (`/Applications` シンボリックリンク)・SVG/PNG/ICO・**GitHub Actions**

## 互換性とシステム要件

| プラットフォーム | 対応 OS・バージョン | アーキテクチャ | 配布形式・実装・UI | 依存関係・セキュリティ | 必要容量・オフライン対応 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+ / Ubuntu / Debian / Fedora / Arch (X11 / Wayland) | `x86_64` | `.deb`・`.flatpak`・`.tar.gz`・ソース (`platforms/linux/coincalc/` — **GTK 4 + Libadwaita**・Cairo・統一アイコン) | `.flatpak`: GNOME Platform 50 同梱；`.deb`/ソース: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo`・OWASP (`0o600`, AST/`#RRGGBB`) | 約25 MB・完全オフラインキャッシュ (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64ビット) | `x86_64` | インストーラー (`-setup.exe`)・ポータブル (`.zip`)（`flutter/`・統一アイコン） | 不要（Flutter 同梱・管理者権限不要・OWASP HTTPS 保護） | 約30 MB・オフライン対応 |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | 署名済み `.apk`（`platforms/android/` — **Kotlin + Jetpack Compose Glassmorphism**・`Canvas` チャート・統一アイコン） | 不要（テレメトリー・Google Play サービス不要；最小権限；R8、`allowBackup=false`） | 約10 MB・ローカルオフラインキャッシュ |
| **iOS** | iOS 15+ (iPhone & iPad) | 64ビット (`arm64`) | 未署名 `.ipa` **サイドロード**（`flutter/` — **Flutter Material 3**・統一アイコン） | **AltStore**・**SideStore**・**Sideloadly**（無料 Apple ID は7日ごと再署名；`ITSAppUsesNonExemptEncryption = false`） | 約20 MB・ローカルオフラインキャッシュ |
| **macOS** | macOS 12+ (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | アドホック署名 `.dmg`（`flutter/` — **Flutter Material 3**・統一アイコン） | 不要（Flutter 同梱・初回起動時は「プライバシーとセキュリティ」での許可が必要） | 約45 MB・ローカルオフラインキャッシュ |

## 各プラットフォームのインストール方法

> バイナリ・インストーラーは [**公式サイト**](https://tebaldimaster.github.io/CoinCalc/#downloads) または [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases) からダウンロードできます。

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / ソースコード)
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./CoinCalc-linux-0.5.3-amd64.deb`
- **Flatpak:** `CoinCalc-linux-0.5.3-x86_64.flatpak` を入手して `flatpak install ./CoinCalc-linux-0.5.3-x86_64.flatpak` を実行（**Flathub** 公式公開は `v0.6` で申請予定）。
- **ポータブル (`.tar.gz`):** `tar -xzf CoinCalc-linux-0.5.3-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **ソースコードから実行:**
  1. **依存パッケージのインストール:**
     - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-gi-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **Rust**（[rustup.rs](https://rustup.rs)）と C コンパイラー（`gcc`）をインストールします。共有コアのビルドに使います。
  3. **クローンし、コアをビルドして起動:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc
     cargo build --release --locked --manifest-path core/Cargo.toml
     python3 main.py
     ```

### 2. Windows (`-setup.exe` / ポータブル `.zip`)
1. **`CoinCalc-Windows-0.5.3-x64-setup.exe`** またはポータブル版の **`CoinCalc-Windows-0.5.3-x64.zip`** をダウンロードします。
2. インストーラーは管理者権限不要で実行でき、`.zip` 版は展開して `CoinCalc.exe` を起動します。SmartScreen が表示された場合は **詳細情報 → 実行** を選択してください。

### 3. Android (`.apk`)
1. **`CoinCalc-android-0.5.3.apk`** を端末にダウンロードし、タップしてインストールします。
2. 初回のみ **設定** から「不明なアプリのインストール」を許可してください。

### 4. iOS (`CoinCalc-iOS-0.5.3.ipa` サイドロード)
1. パソコン、ケーブル、Apple アカウント（無料で可）、iOS 15 以降が必要です。パソコンに **`CoinCalc-iOS-0.5.3.ipa`** をダウンロードします。
2. Windows または Mac に Sideloadly をインストールします。Windows では、Microsoft Store 版ではなく Apple のサイトから iTunes と iCloud もインストールします。iPhone または iPad を接続し、**`CoinCalc-iOS-0.5.3.ipa`** を Sideloadly にドラッグして Apple アカウントを入力し、開始します。
3. iOS 16 以降では、「設定 → プライバシーとセキュリティ」の一番下にある「デベロッパモード」をオンにし、デバイスを再起動します。
4. 「設定 → 一般 → VPNとデバイス管理」で自分の Apple アカウントをタップし、「信頼」を選びます。その後、CoinCalc を開きます。
5. 無料アカウントでは、7 日後にアプリが開けなくなります。この方法で入れられるアプリは 3 個までです。更新するには、アプリを削除せずに同じアカウントで手順 2 を繰り返します。AltStore Classic と SideStore は、バックグラウンドでアプリを更新できる代替手段です。

公式ヘルプ：[Sideloadly](https://sideloadly.io/) · [AltStore Classic](https://faq.altstore.io/) · [SideStore](https://docs.sidestore.io/)

### 5. macOS (`.dmg`)
1. macOS 12 以降が必要です。**`CoinCalc-macOS-0.5.3.dmg`** をダウンロードして開き、CoinCalc を「アプリケーション」フォルダへドラッグします。
2. CoinCalc を開きます。有料の Apple 証明書がないため、macOS が警告を表示します。アプリをゴミ箱に入れずに警告を閉じます。
3. 「システム設定 → プライバシーとセキュリティ」の「セキュリティ」までスクロールし、「このまま開く」をクリックします。ボタンは約 1 時間表示されます。パスワードを入力して確認します。この操作は、各バージョンを初めて開くときだけ必要です。
4. アプリが壊れていると表示される場合やボタンが表示されない場合は、リリースページからファイルをもう一度ダウンロードします。それでも解決しない場合は、ターミナルで次を実行します。
   ```bash
   xattr -dr com.apple.quarantine /Applications/coincalc.app
   ```

公式ヘルプ：[Apple](https://support.apple.com/102445)

## キーボードショートカット

| ショートカット | 動作 |
| :--- | :--- |
| `Ctrl+R` | レートを更新 |
| `Ctrl+G` | シンプル / チャートを切り替え |
| `Ctrl+H` | モーダルヘルプ（ショートカット）を開く / 閉じる |
| `Ctrl + Scroll` / `Ctrl+0` | ズーム (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | 設定を開く |

## フィードバック・不具合報告

ご意見やバグ報告は [GitHub Issues を作成](https://github.com/TebaldiMaster/CoinCalc/issues/new)（[一覧を見る](https://github.com/TebaldiMaster/CoinCalc/issues)）、[tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) の **Formspree** フォーム、またはアプリ内の **設定 → ヘルプ → フィードバックを送信** / **レポートを送信**（[`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md)）からお送りください。

## プライバシーについて

**CoinCalc** はバックグラウンドでの自動テレメトリーや個人データの収集を一切行いません。
送信される**唯一**のデータは明示的な **フィードバック・エラー/クラッシュ報告**（`Formspree` POST または任意で **GitHub Issue**）のみであり、バックグラウンドでの自動送信は行いません。返信先や状況説明は任意で、ローカルログは既定で **7日後** に自動削除されます。

## Missing Features (プラットフォーム間の差異)

> [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) で管理（OS 上の制約は [`WARNINGS.md`](../WARNINGS.md) を参照）：

不足している機能はありません。

## 今後の実装予定 (Roadmap)

> 以下は**計画中の機能**です（未実装）：
- **v0.6:** まず同時比較の上限を**最大10通貨**まで拡張し、続いて**グラフ左上の3モード切替スイッチ**（**複数ソースモード**〔2通貨固定・余分な列を自動で閉じ、同一/別時間帯の色分け重ね合わせ〕・**複数通貨モード**〔第1通貨基準で2〜10通貨を解放し、国旗の主要色から重複なしのデフォルト色を自動設定〕・**ヒゲ足 / Candlestick (OHLC) モード**〔同様に2通貨固定〕）、**iPad/タブレット**（左側に通貨・右側にグラフの50/50自動分割表示＋左右入替・無効化設定）および**折りたたみ端末展開時 (Android Fold・折りたたみ iPhone)** の自動分割グラフ表示、**Windows デザインプリセット**（**Windows 11**・**Windows 7 / Vista Frutiger Aero**）、さらに **Flathub への公式公開申請**（`com.tebaldi.CoinCalc`）を追加。
- **v0.7:** メインバー下中央に**為替モード ↔ ウルトラ計算機モード**切替スイッチを追加（初期3枠の通貨・暗号資産入力と演算子ボックスによる計算結果表示、さらに `BTC(1) + USD(20)` のような公式通貨コード関数を直接入力できる**「自由入力」**サブスイッチを搭載）し、あわせて既存の **`?` ヘルプ** 領域内に換算・チャート・取得元・電卓・カスタマイズを案内する**インタラクティブチュートリアル**を追加。
